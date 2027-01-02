/*
 * MIT License
 *
 * Copyright (c) 2025 - 2026 KeksGauner, CyberEnte
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */
package de.datenente.cyberente.space.town.cable;

import com.destroystokyo.paper.event.entity.EntityRemoveFromWorldEvent;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.moon.station.BlockPos;
import de.datenente.cyberente.space.town.TownFixtures;
import de.datenente.cyberente.space.town.TownPlace;
import io.papermc.paper.event.player.PrePlayerAttackEntityEvent;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Predicate;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Pig;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDismountEvent;
import org.bukkit.event.entity.EntityMountEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerInteractAtEntityEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.world.WorldUnloadEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.plugin.java.JavaPlugin;

/** The cable cars of all towns: a click on the gondola lets somebody in, a click on a sign or a bell calls it. */
public final class CableCars implements Listener {

    private static final long KEEP_TICKS = 20;

    /**
     * What they need.
     *
     * @param bedrock whether somebody plays on Bedrock
     * @param hidden whether somebody is invisible: nothing may give them away
     * @param enabled whether they are there at the moment; asked again and again
     */
    public record Services(
            boolean folia,
            JavaPlugin plugin,
            TaskScheduler scheduler,
            Messages messages,
            TownFixtures fixtures,
            Predicate<Player> bedrock,
            Predicate<Player> hidden,
            BooleanSupplier enabled) {}

    private final Services services;
    private final RiderExits exits;

    /** By their world. */
    private final Map<UUID, Gondola> gondolas = new ConcurrentHashMap<>();

    /** Players who are being put on a seat right now: nobody else may get onto it. */
    private final Set<UUID> boarding = ConcurrentHashMap.newKeySet();

    public CableCars(Services services) {
        this.services = services;
        this.exits = new RiderExits(services.scheduler(), services.folia());
    }

    Services services() {
        return this.services;
    }

    RiderExits exits() {
        return this.exits;
    }

    // region Presence
    /** Once. */
    public void start() {
        this.services.plugin().getServer().getPluginManager().registerEvents(this, this.services.plugin());
        this.services.plugin().getServer().getPluginManager().registerEvents(this.exits, this.services.plugin());
        this.services.scheduler().runGlobalTimer(task -> keep(), KEEP_TICKS, KEEP_TICKS);
    }

    /** A town whose cable car is ready for it; again each time the town is switched on. On the global region. */
    public void open(TownPlace town) {
        Gondola before = this.gondolas.get(town.world());
        // People may still be in it
        if (before != null && before.town().equals(town)) return;
        this.gondolas.put(town.world(), new Gondola(this, town));
        if (before != null) before.remove();
    }

    private void keep() {
        boolean isOn = this.services.enabled().getAsBoolean();
        this.gondolas.values().forEach(isOn ? Gondola::keep : Gondola::remove);
    }

    /** Whether there may be this one right now. */
    boolean isOpen(Gondola gondola) {
        return this.services.enabled().getAsBoolean() && this.gondolas.containsValue(gondola);
    }

    GondolaBody build(Location place) {
        return new GondolaBody(this.services.fixtures(), this.services.scheduler(), this.services.plugin(), place);
    }

    /** The server stops: everybody gets onto a platform. On Folia, where this thread may touch nobody, when they come back. */
    public void close() {
        if (!this.services.folia()) this.gondolas.values().forEach(Gondola::removeNow);
    }

    @EventHandler
    public void onWorldUnload(WorldUnloadEvent event) {
        Gondola gone = this.gondolas.remove(event.getWorld().getUID());
        if (gone != null) gone.remove();
    }

    /** Folia does not end the tasks of an entity whose chunk is unloaded. */
    @EventHandler
    public void onRemove(EntityRemoveFromWorldEvent event) {
        if (event.getEntity() instanceof Pig pig) with(pig, gondola -> gondola.lose(pig));
    }

    private void with(Entity part, Consumer<Gondola> action) {
        if (!part.getPersistentDataContainer().has(TownFixtures.MARK)) return;
        this.gondolas.values().stream().filter(gondola -> gondola.has(part)).forEach(action);
    }
    // endregion

    // region Clicks
    /** Not only if nobody has cancelled it: {@link #onInteractAt} comes first and does. */
    @EventHandler(priority = EventPriority.LOW)
    public void onInteract(PlayerInteractEntityEvent event) {
        click(event, event.getHand() == EquipmentSlot.HAND, event.getPlayer(), event.getRightClicked());
    }

    /** The same click again, with the position. */
    @EventHandler(priority = EventPriority.LOW)
    public void onInteractAt(PlayerInteractAtEntityEvent event) {
        click(event, false, event.getPlayer(), event.getRightClicked());
    }

    /** Tapping on a phone is an attack. */
    @EventHandler(priority = EventPriority.LOW)
    public void onAttack(PrePlayerAttackEntityEvent event) {
        click(event, true, event.getPlayer(), event.getAttacked());
    }

    private void click(Cancellable event, boolean counts, Player player, Entity clicked) {
        with(clicked, gondola -> {
            event.setCancelled(true);
            if (counts && !refuses(player)) gondola.enter(player);
        });
    }

    /** The moving gondola, a taken seat and the bell would give an invisible player away. */
    private boolean refuses(Player player) {
        if (!this.services.hidden().test(player)) return false;
        player.sendActionBar(this.services.messages().text("town.cable.hidden"));
        return true;
    }

    /** A sign at the bottom or a bell on the platform. */
    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onUse(PlayerInteractEvent event) {
        Block block = event.getClickedBlock();
        if (block == null || event.getAction() != Action.RIGHT_CLICK_BLOCK || event.getHand() != EquipmentSlot.HAND) {
            return;
        }
        boolean isSign = Tag.WALL_SIGNS.isTagged(block.getType());
        Gondola gondola = this.gondolas.get(block.getWorld().getUID());
        if (gondola == null || !isSign && block.getType() != Material.BELL || !isOpen(gondola)) return;
        BlockPos middle = gondola.town().middle();
        Optional<CableStation> station = CableStation.withCallAt(
                new BlockPos(block.getX() - middle.x(), block.getY() - middle.y(), block.getZ() - middle.z()));
        station.ifPresent(from -> {
            boolean isRefused = refuses(event.getPlayer());
            // The bell rings
            if (isSign || isRefused) event.setCancelled(true);
            if (!isRefused) gondola.call(event.getPlayer(), from);
        });
    }
    // endregion

    // region In and out
    /** @return whether the player sits there now */
    boolean seat(Player player, Pig seat) {
        this.boarding.add(player.getUniqueId());
        try {
            return seat.addPassenger(player);
        } finally {
            this.boarding.remove(player.getUniqueId());
        }
    }

    /**
     * Each seat has a place for a duck or a pet of whoever sits there, and it moves with the gondola.
     *
     * @return empty while the owner does not ride. On their thread
     */
    public Optional<Location> companionPlace(Player owner) {
        Entity seat = owner.getVehicle();
        if (seat == null || !isFixture(seat)) return Optional.empty();
        return this.gondolas.values().stream()
                .flatMap(gondola -> gondola.companionPlace(seat).stream())
                .findFirst();
    }

    @EventHandler(ignoreCancelled = true)
    public void onMount(EntityMountEvent event) {
        Entity rider = event.getEntity();
        if (this.boarding.contains(rider.getUniqueId()) || isFixture(rider)) return;
        with(event.getMount(), gondola -> event.setCancelled(true));
    }

    private static boolean isFixture(Entity entity) {
        return entity.getPersistentDataContainer().has(TownFixtures.MARK);
    }

    /** Out of it while it hangs, on its way, by a command, by death ... */
    @EventHandler
    public void onDismount(EntityDismountEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        with(event.getDismounted(), gondola -> gondola.left(player, event.getDismounted()));
    }

    /** The dead would stay on their seat until they respawn. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDeath(PlayerDeathEvent event) {
        getOut(event.getPlayer());
    }

    /** Before the player is saved. They remember their exit until they are back. */
    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        getOut(event.getPlayer());
    }

    private void getOut(Player player) {
        Entity seat = player.getVehicle();
        if (seat != null && isFixture(seat)) player.leaveVehicle();
    }
    // endregion
}
