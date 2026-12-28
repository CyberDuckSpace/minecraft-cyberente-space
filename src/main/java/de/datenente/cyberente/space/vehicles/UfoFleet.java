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
package de.datenente.cyberente.space.vehicles;

import de.datenente.cyberente.menu.MenuDialogs;
import de.datenente.cyberente.space.SpaceKeys;
import de.datenente.cyberente.space.vehicles.UfoDestinations.Destination;
import de.datenente.cyberente.space.worlds.SafeFall;
import io.papermc.paper.registry.data.dialog.ActionButton;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Marker;
import org.bukkit.entity.Pig;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.jspecify.annotations.Nullable;

/**
 * All UFOs in the world ({@link Fleet}) and their trips to other worlds.
 *
 * <p>The root of a UFO is always in exactly one world. On a trip the pilot goes first and the root follows
 * ({@link #depart}): whatever goes wrong on the way, the UFO still stands somewhere.
 */
public final class UfoFleet extends Fleet<Ufo> {

    private static final Texts TEXTS = new Texts(
            "ufo.disabled", "ufo.occupied", "ufo.full", "ufo.boarded", "ufo.place.no-space", "ufo.place.chunk-full");
    /** Higher above the ground than this, getting out would hurt. */
    static final double SAFE_GAP = 3;

    /** After a trip only riders this close to the UFO get in again. */
    private static final double MAX_BOARDING_DISTANCE = 32;

    private static final int MAX_PER_CHUNK = 4;

    private final UfoServices services;
    private final UfoItem item;
    private final UfoDestinations destinations;
    private final MenuDialogs dialogs;

    /** Roots between two worlds: they get no body until they have arrived. */
    private final Set<UUID> travelling = ConcurrentHashMap.newKeySet();

    /** Up to 0.2.3 a UFO was gone while its pilot was offline, and they were owed the item. */
    private final NamespacedKey owedKey = SpaceKeys.of("ufo_owed");

    public UfoFleet(UfoServices services, UfoItem item, UfoDestinations destinations) {
        super(services.platform(), services.scheduler(), services.messages(), services.enabled(), TEXTS);
        this.services = services;
        this.item = item;
        this.destinations = destinations;
        this.dialogs = new MenuDialogs(services.scheduler(), services.messages());
    }

    // region Kind of vehicle
    @Override
    boolean isRoot(Marker marker) {
        return this.item.isMarked(marker.getPersistentDataContainer());
    }

    @Override
    @Nullable Ufo build(Marker root) {
        return this.travelling.contains(root.getUniqueId()) ? null : Ufo.build(root, this.services, this);
    }

    @Override
    Optional<Consumer<PersistentDataContainer>> readItem(@Nullable ItemStack used, Player player) {
        return this.item.isUfo(used) ? Optional.of(this.item::mark) : Optional.empty();
    }

    @Override
    ItemStack createItem(Ufo ufo) {
        return this.item.create();
    }

    @Override
    List<Location> home(World world) {
        return this.destinations.home(world);
    }

    @Override
    int height() {
        return (int) Math.ceil(Ufo.HEIGHT);
    }

    @Override
    int maxPerChunk() {
        return MAX_PER_CHUNK;
    }

    @Override
    void started(Player pilot, Ufo ufo) {
        ufo.start(pilot);
        boolean bedrock = isBedrock(pilot);
        if (bedrock) pilot.getInventory().setHeldItemSlot(UfoSlot.REST);
        this.messages.send(pilot, bedrock ? "ufo.controls.bedrock-slots" : "ufo.controls.java");
    }

    boolean isBedrock(Player player) {
        return this.services.viewers().isBedrock(player);
    }
    // endregion

    // region Getting out
    /** The UFO stays; high in the air its rider is caught before the ground, like the UFO itself. */
    @Override
    void left(Player player, Ufo ufo, Entity seat) {
        if (ufo.isRemoved()) return;
        ufo.save();
        if (ufo.gap() > SAFE_GAP) SafeFall.dive(this.scheduler, player);
        else super.left(player, ufo, seat);
    }

    @Override
    void dissolve(Ufo ufo) {
        List<Player> riders = ufo.isRemoved() ? List.of() : ufo.riders();
        boolean high = !riders.isEmpty() && ufo.gap() > SAFE_GAP;
        super.dissolve(ufo);
        if (high) riders.forEach(rider -> SafeFall.dive(this.scheduler, rider));
    }

    /** Also on the moon: its own slow falling is missing where the world change is not noticed (Folia). */
    void fallSafely(Player player) {
        SafeFall.start(this.scheduler, player);
    }

    /** A player joins who lost their UFO before UFOs stayed in the world: they get the item. On their thread. */
    void giveBackOwed(Player player) {
        if (!player.getPersistentDataContainer().has(this.owedKey)) return;
        player.getPersistentDataContainer().remove(this.owedKey);
        fallSafely(player);
        Location location = player.getLocation();
        player.getInventory()
                .addItem(this.item.create())
                .values()
                .forEach(rest -> location.getWorld().dropItemNaturally(location, rest));
    }
    // endregion

    // region Choosing where to go
    /** Shows the pilot where they can fly. */
    void choose(Ufo ufo, Player pilot) {
        World from = pilot.getWorld();
        // Worlds and the marks of the landing pads belong to the global region
        this.scheduler.runGlobal(() -> {
            List<Destination> reachable = this.destinations.from(from);
            this.scheduler.runOn(pilot, () -> showChoice(ufo, pilot, reachable), null);
        });
    }

    private void showChoice(Ufo ufo, Player pilot, List<Destination> reachable) {
        if (drivenBy(pilot) != ufo) return;
        if (reachable.isEmpty()) {
            this.messages.send(pilot, "ufo.trip.no-destination");
            return;
        }
        List<ActionButton> buttons = new ArrayList<>();
        for (Destination destination : reachable) {
            buttons.add(this.dialogs.button(
                    destination.name(this.messages),
                    Material.ENDER_PEARL,
                    (clicker, view) -> fly(ufo, clicker, destination)));
        }
        // Among the destinations, not as the exit: there Java players did not find it
        buttons.add(this.dialogs.button(this.messages.text("ufo.trip.stay"), Material.BARRIER, (clicker, view) -> {}));
        this.dialogs.show(pilot, this.messages.text("ufo.trip.choice"), List.of(), List.of(), buttons, 1, null);
    }

    /** The pilot has chosen. On their thread, which is the region of the UFO as long as they sit in it. */
    private void fly(Ufo ufo, Player pilot, Destination destination) {
        if (drivenBy(pilot) != ufo || !ufo.startTrip()) return;
        this.messages.send(pilot, "ufo.trip.course", this.messages.raw(destination.nameKey()));
        this.landing.find(destination.spots(), spot -> {
            spot.setY(spot.getWorld().getMaxHeight() - UfoTrip.ARRIVE_BELOW_TOP);
            this.scheduler.runOn(ufo.seat(), () -> ufo.cleared(spot), null);
        });
    }
    // endregion

    // region Trip
    /**
     * The UFO is above the sky. Entities with riders cannot change the world: the body disappears, the pilot goes to
     * the other world (which loads the chunks there), the root follows and gets a new body, and everybody gets in
     * again. If the pilot does not arrive, the root stays here. On the region of the UFO.
     */
    void depart(Ufo ufo, Location destination) {
        Player pilot = ufo.driver();
        if (pilot == null) return;
        List<Player> passengers = ufo.passengers();
        Marker root = ufo.root();
        Location from = ufo.seat().getLocation();
        World world = from.getWorld();
        Location target = destination.clone();
        target.setYaw(from.getYaw());
        world.spawnParticle(Particle.END_ROD, from, 120, 1.5, 1.5, 1.5, 0.3);
        world.playSound(from, Sound.ENTITY_ILLUSIONER_MIRROR_MOVE, 2f, 0.6f);

        Location rootPlace = root.getLocation();
        int chunkX = rootPlace.getBlockX() >> 4;
        int chunkZ = rootPlace.getBlockZ() >> 4;
        // Without the pilot the chunk would unload, and the root with it
        world.addPluginChunkTicket(chunkX, chunkZ, this.services.plugin());
        this.travelling.add(root.getUniqueId());
        dissolve(ufo);

        Runnable release = () -> {
            this.travelling.remove(root.getUniqueId());
            this.scheduler.runAt(
                    rootPlace, () -> world.removePluginChunkTicket(chunkX, chunkZ, this.services.plugin()));
        };
        Runnable arrive = () -> {
            release.run();
            arrive(root, pilot, passengers);
        };
        pilot.teleportAsync(target).whenComplete((arrived, problem) -> {
            Runnable follow =
                    () -> root.teleportAsync(target).whenComplete((moved, trouble) -> runOn(root, arrive, release));
            runOn(root, Boolean.TRUE.equals(arrived) ? follow : arrive, release);
        });
    }

    private void runOn(Entity entity, Runnable task, Runnable otherwise) {
        if (this.scheduler.runOn(entity, task, otherwise) == null) otherwise.run();
    }

    /** The root is where it stays, in the other world if everything went well. On its region. */
    private void arrive(Marker root, Player pilot, List<Player> passengers) {
        Ufo ufo = load(root);
        // Switched off on the way: the riders sink on their own
        if (ufo == null) return;
        ufo.land();
        Location place = root.getLocation();
        place.getWorld().playSound(place, Sound.ENTITY_ILLUSIONER_MIRROR_MOVE, 2f, 0.9f);
        board(pilot, ufo, place, true);
        for (Player passenger : passengers) {
            passenger.teleportAsync(place).whenComplete((followed, problem) -> board(passenger, ufo, place, false));
        }
    }

    /** The beam has brought a player up to the UFO. On the region of the UFO. */
    void pullAboard(Player player, Ufo ufo) {
        Pig seat = ufo.freeSeat();
        if (seat == null || !seat(player, seat)) return;
        this.messages.send(player, "ufo.beamed-up");
        Player pilot = ufo.driver();
        if (pilot != null) this.messages.send(pilot, "ufo.beamed-up-pilot", player.getName());
        player.getWorld().playSound(player.getLocation(), Sound.ENTITY_ENDERMAN_TELEPORT, 0.7f, 1.6f);
    }

    /** Puts a rider back on their seat. */
    private void board(Player rider, Ufo ufo, Location place, boolean asPilot) {
        this.scheduler.runOn(
                rider,
                () -> {
                    fallSafely(rider);
                    Location now = rider.getLocation();
                    boolean near = now.getWorld().equals(place.getWorld())
                            && now.distanceSquared(place) < MAX_BOARDING_DISTANCE * MAX_BOARDING_DISTANCE;
                    if (!near || rider.isInsideVehicle() || rider.isDead() || ufo.isRemoved()) return;
                    Pig seat = asPilot && ufo.driver() == null ? ufo.seat() : ufo.freeSeat();
                    if (seat != null && seat(rider, seat) && seat == ufo.seat()) ufo.start(rider);
                },
                null);
    }
    // endregion
}
