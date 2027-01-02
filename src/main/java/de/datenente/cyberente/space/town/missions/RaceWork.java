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
package de.datenente.cyberente.space.town.missions;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.missions.Assignment;
import de.datenente.cyberente.space.missions.FieldWork;
import de.datenente.cyberente.space.missions.Missions;
import de.datenente.cyberente.space.town.times.PondTimes;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Boat;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.boat.OakBoat;
import org.bukkit.event.Cancellable;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDismountEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.vehicle.VehicleDamageEvent;
import org.bukkit.event.vehicle.VehicleDestroyEvent;
import org.bukkit.event.vehicle.VehicleEnterEvent;

/**
 * Lends a boat to everybody who comes to the jetty for a race. It is an ordinary one, so Bedrock players see and steer it as usual, and
 * it is not saved. {@link RaceBoat} counts the laps.
 */
final class RaceWork implements FieldWork, Listener {

    /** This close to the jetty a boat appears (blocks). */
    private static final double APPEARING = 12;

    /** From the bottom of the highest water block to its surface. Any lower, and the boat counts as sunk and goes down. */
    private static final double SURFACE = 0.9;

    private final TaskScheduler scheduler;
    private final Messages messages;
    private final Missions missions;
    private final PondTimes times;

    /** By the player, at most one for each. */
    private final Map<UUID, RaceBoat> boats = new ConcurrentHashMap<>();

    RaceWork(TaskScheduler scheduler, Messages messages, Missions missions, PondTimes times) {
        this.scheduler = scheduler;
        this.messages = messages;
        this.missions = missions;
        this.times = times;
    }

    // region Boats
    @Override
    public void look(Player player, Assignment assignment) {
        UUID uuid = player.getUniqueId();
        if (!(assignment.mission().task() instanceof RaceTask task)
                || this.boats.containsKey(uuid)
                || player.isInsideVehicle()) return;
        task.start(player.getWorld())
                .filter(start -> FieldWork.isNear(player, start.jetty(), APPEARING))
                .ifPresent(start -> this.scheduler.runAt(start.water(), () -> appear(uuid, start)));
    }

    /** On the region of the water. */
    private void appear(UUID owner, RaceTask.Start start) {
        Location water = start.water();
        if (!water.isChunkLoaded() || this.boats.containsKey(owner)) return;
        Location berth = water.clone().add(0, SURFACE, 0);
        berth.setYaw(start.course().yawFrom(start.point(water)));
        Boat boat = water.getWorld().spawn(berth, OakBoat.class, made -> made.setPersistent(false));
        RaceBoat raced = new RaceBoat(this.messages, this.missions, this.times, owner, boat, start);
        this.boats.put(owner, raced);
        Player player = Bukkit.getPlayer(owner);
        if (player != null) this.messages.send(player, "town.mission.race.boat");
        this.scheduler.runOnTimer(
                boat,
                task -> {
                    if (raced.tick()) return;
                    task.cancel();
                    this.boats.remove(owner, raced);
                    boat.eject();
                    boat.remove();
                },
                () -> this.boats.remove(owner, raced),
                1L,
                1L);
    }

    private boolean isOurs(Entity entity) {
        return this.boats.values().stream().anyMatch(boat -> boat.is(entity));
    }
    // endregion

    // region Only for its owner
    @EventHandler(ignoreCancelled = true)
    public void onEnter(VehicleEnterEvent event) {
        RaceBoat own = this.boats.get(event.getEntered().getUniqueId());
        if (isOurs(event.getVehicle()) && (own == null || !own.is(event.getVehicle()))) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onDamage(VehicleDamageEvent event) {
        protect(event.getVehicle(), event);
    }

    /** It would drop a boat that nobody has paid for. */
    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onDestroy(VehicleDestroyEvent event) {
        protect(event.getVehicle(), event);
    }

    private void protect(Entity vehicle, Cancellable event) {
        if (isOurs(vehicle)) event.setCancelled(true);
    }

    @EventHandler
    public void onDismount(EntityDismountEvent event) {
        RaceBoat boat = this.boats.get(event.getEntity().getUniqueId());
        if (boat != null && boat.is(event.getDismounted())) boat.left();
    }

    /** Minecraft would take the boat along. */
    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        RaceBoat boat = this.boats.get(event.getPlayer().getUniqueId());
        if (boat != null && boat.is(event.getPlayer().getVehicle()))
            event.getPlayer().leaveVehicle();
    }
    // endregion
}
