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
import de.datenente.cyberente.space.town.pond.DuckBoat;
import de.datenente.cyberente.space.town.pond.PondViews;
import de.datenente.cyberente.space.town.times.PondTimes;
import de.datenente.cyberente.space.vehicles.car.LentCar;
import de.datenente.cyberente.space.vehicles.car.LentCars;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.Listener;

/** Lends a duck boat to everybody who comes to the jetty for a race. {@link RaceBoat} counts the laps. */
public final class RaceWork implements FieldWork, Listener {

    /**
     * What it takes from the races on the pond.
     *
     * @param isRacing who has a boat already, in a race without a mission
     */
    public record Boats(LentCars lender, PondViews views, PondTimes times, Predicate<UUID> isRacing) {}

    /** This close to the jetty a boat appears (blocks). */
    private static final double APPEARING = 12;

    private final TaskScheduler scheduler;
    private final Messages messages;
    private final Missions missions;
    private final Boats lent;

    /** By the player, at most one for each. */
    private final Map<UUID, RaceBoat> boats = new ConcurrentHashMap<>();

    RaceWork(TaskScheduler scheduler, Messages messages, Missions missions, Boats lent) {
        this.scheduler = scheduler;
        this.messages = messages;
        this.missions = missions;
        this.lent = lent;
    }

    @Override
    public void look(Player player, Assignment assignment) {
        UUID uuid = player.getUniqueId();
        if (!(assignment.mission().task() instanceof RaceTask task)
                || this.boats.containsKey(uuid)
                || player.isInsideVehicle()
                || this.lent.isRacing().test(uuid)) return;
        task.start(player.getWorld())
                .filter(start -> FieldWork.isNear(player, start.jetty(), APPEARING))
                .ifPresent(start -> this.scheduler.runAt(start.water(), () -> appear(uuid, start)));
    }

    /** On the region of the water. */
    private void appear(UUID owner, RaceTask.Start start) {
        Location water = start.water();
        if (!water.isChunkLoaded() || this.boats.containsKey(owner)) return;
        Location berth = start.pond()
                .place(
                        water.getWorld(),
                        start.pond().course().berth(start.pond().point(water)));
        LentCar boat = this.lent
                .lender()
                .lend(berth, DuckBoat.KIND, DuckBoat.COLOR, clicker -> board(owner, clicker))
                .orElse(null);
        if (boat == null) return;
        RaceBoat raced = new RaceBoat(this.messages, this.missions, this.lent, owner, boat, start);
        this.boats.put(owner, raced);
        Player player = Bukkit.getPlayer(owner);
        if (player != null) this.messages.send(player, "town.mission.race.duck-boat");
        boat.watch(raced::tick, () -> this.boats.remove(owner, raced));
    }

    /** Only its owner. On the thread of who clicks. */
    private void board(UUID owner, Player clicker) {
        RaceBoat boat = this.boats.get(owner);
        if (boat != null && clicker.getUniqueId().equals(owner)) boat.board(clicker);
    }
}
