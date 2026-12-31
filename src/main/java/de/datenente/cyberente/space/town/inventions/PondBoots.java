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
package de.datenente.cyberente.space.town.inventions;

import com.destroystokyo.paper.event.player.PlayerPostRespawnEvent;
import de.datenente.cyberente.scheduler.TaskHandle;
import de.datenente.cyberente.scheduler.TaskScheduler;
import io.papermc.paper.event.entity.EntityEquipmentChangedEvent;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;

/**
 * Whoever wears the boots is faster in the water, see {@link WaterSpeed}, and wears them out there. There is only a task for
 * those who have some on.
 */
final class PondBoots implements Listener {

    /** How soon a switch is noticed; everything else is an event. */
    static final int PERIOD_TICKS = 10;

    private static final int WEAR_TICKS = 200;

    /** Who moves less in that time only stands in the water (blocks). */
    static final double MOVED = 5;

    private final TaskScheduler scheduler;
    private final InventionRules rules;
    private final Predicate<Player> bedrock;
    private final Map<UUID, Round> wearers = new ConcurrentHashMap<>();

    /** Where somebody was the last time, and for how long he wears them since then. */
    private static final class Round {
        private Location start;
        private int ticks;

        Round(Location start) {
            this.start = start;
        }
    }

    PondBoots(TaskScheduler scheduler, InventionRules rules, Predicate<Player> bedrock) {
        this.scheduler = scheduler;
        this.rules = rules;
        this.bedrock = bedrock;
    }

    // region Events
    @EventHandler
    public void onEquipment(EntityEquipmentChangedEvent event) {
        if (event.getEntity() instanceof Player player
                && event.getEquipmentChanges().containsKey(EquipmentSlot.FEET)) {
            look(player);
        }
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        look(event.getPlayer());
    }

    @EventHandler
    public void onRespawn(PlayerPostRespawnEvent event) {
        look(event.getPlayer());
    }

    /** Into a race and out of it. */
    @EventHandler
    public void onWorld(PlayerChangedWorldEvent event) {
        look(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onDeath(PlayerDeathEvent event) {
        WaterSpeed.end(event.getEntity());
        event.getDrops().forEach(WaterSpeed::clean);
    }

    /** Before he is saved. */
    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        WaterSpeed.end(event.getPlayer());
    }
    // endregion

    private static boolean wears(Player player) {
        return InventionItems.is(player.getInventory().getBoots(), Invention.POND_BOOTS);
    }

    /** On the player's thread. */
    private void look(Player player) {
        if (!wears(player) || !this.rules.work(player)) WaterSpeed.end(player);
        else WaterSpeed.start(player, this.bedrock.test(player));
        UUID id = player.getUniqueId();
        if (!wears(player) || this.wearers.putIfAbsent(id, new Round(player.getLocation())) != null) return;
        TaskHandle task = this.scheduler.runOnTimer(
                player, round -> go(round, player), () -> this.wearers.remove(id), PERIOD_TICKS, PERIOD_TICKS);
        if (task == null) this.wearers.remove(id);
    }

    private void go(TaskHandle task, Player player) {
        look(player);
        Round round = this.wearers.get(player.getUniqueId());
        if (round == null || !wears(player)) {
            task.cancel();
            this.wearers.remove(player.getUniqueId());
            return;
        }
        round.ticks += PERIOD_TICKS;
        if (round.ticks < WEAR_TICKS) return;
        Location here = player.getLocation();
        boolean swims = player.isInWater() && !player.isInsideVehicle() && !player.isFlying();
        if (swims && isFar(round.start, here) && this.rules.work(player)) {
            player.damageItemStack(EquipmentSlot.FEET, 1);
        }
        round.start = here;
        round.ticks = 0;
    }

    static boolean isFar(Location before, Location here) {
        return before.getWorld() == here.getWorld() && before.distanceSquared(here) >= MOVED * MOVED;
    }
}
