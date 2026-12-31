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
import de.datenente.cyberente.space.missions.Assignment;
import de.datenente.cyberente.space.missions.Missions;
import de.datenente.cyberente.space.town.missions.PondCourse.Point;
import de.datenente.cyberente.space.town.times.PondTimes;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Boat;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.jspecify.annotations.Nullable;

/** A lent boat in a race. Everything on its thread; its driver is always in the same region. */
final class RaceBoat {

    /** Without its driver it goes away after this time. */
    private static final int EMPTY_TICKS = 20 * 30;

    /** How often the driver sees the gate and the time. */
    private static final int SHOW_TICKS = 5;

    private static final double MILLIS = 1000.0;

    private final Messages messages;
    private final Missions missions;
    private final UUID owner;
    private final Boat boat;
    private final RaceTask.Start start;
    private final PondTimes times;

    /** Null while nobody races, for example until a finished lap is saved. */
    private @Nullable PondLap lap;

    /** The step of the lap; empty to begin it once more. */
    private volatile String step = "";

    private int ticks;
    private int emptyTicks;

    RaceBoat(Messages messages, Missions missions, PondTimes times, UUID owner, Boat boat, RaceTask.Start start) {
        this.messages = messages;
        this.missions = missions;
        this.times = times;
        this.owner = owner;
        this.boat = boat;
        this.start = start;
    }

    boolean is(@Nullable Entity entity) {
        return this.boat.equals(entity);
    }

    /** The driver got out: the lap begins again. */
    void left() {
        if (this.lap != null) this.lap.restart();
    }

    /** @return whether it is still needed */
    boolean tick() {
        Assignment assignment = assignment().orElse(null);
        if (assignment == null || !this.start.town().isInside(this.boat.getLocation())) return false;
        Player driver = driver();
        if (driver == null) {
            this.emptyTicks++;
            return this.emptyTicks < EMPTY_TICKS && Bukkit.getPlayer(this.owner) != null;
        }
        this.emptyTicks = 0;
        this.ticks++;
        if (!assignment.stepId().equals(this.step)) begin(assignment);
        if (this.lap != null) race(driver, assignment, this.lap);
        return true;
    }

    /** Empty when the race is over, given up or switched off. */
    private Optional<Assignment> assignment() {
        return this.missions
                .tracked(this.owner)
                .filter(assignment -> assignment.mission().task() instanceof RaceTask task && task.isOpen());
    }

    private @Nullable Player driver() {
        return this.boat.getPassengers().stream()
                .filter(Player.class::isInstance)
                .map(Player.class::cast)
                .filter(player -> player.getUniqueId().equals(this.owner))
                .findFirst()
                .orElse(null);
    }

    private void begin(Assignment assignment) {
        this.step = assignment.stepId();
        PondCourse course = this.start.course();
        this.lap = new PondLap(course, course.limitMillis(assignment.progress().delivered()));
    }

    // region Race
    private void race(Player driver, Assignment assignment, PondLap running) {
        long now = System.currentTimeMillis();
        switch (running.move(here(), now)) {
            case NONE -> {}
            case STARTED, GATE ->
                driver.playSound(driver.getLocation(), Sound.BLOCK_NOTE_BLOCK_BELL, SoundCategory.PLAYERS, 1f, 1.5f);
            case TOO_SLOW -> {
                this.messages.send(driver, "town.mission.race.slow");
                driver.playSound(driver.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, SoundCategory.PLAYERS, 1f, 0.7f);
            }
            case FINISHED -> {
                // The next one begins when it is saved
                this.lap = null;
                driver.playSound(driver.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, SoundCategory.PLAYERS, 0.7f, 1.4f);
                this.times.finished(driver, running.lastMillis());
                this.missions.countStep(driver, assignment).thenAccept(isCounted -> {
                    if (isCounted) return;
                    this.step = "";
                    this.messages.send(driver, "town.mission.race.again");
                });
                return;
            }
        }
        if (this.ticks % SHOW_TICKS == 0) show(driver, running, now);
    }

    private Point here() {
        Location place = this.boat.getLocation();
        return new Point(
                place.getX() - this.start.town().middle().x(),
                place.getZ() - this.start.town().middle().z());
    }

    private void show(Player driver, PondLap running, long now) {
        OptionalLong left = running.leftMillis(now);
        if (left.isEmpty()) {
            driver.sendActionBar(this.messages.text("town.mission.race.to-start"));
        } else {
            driver.sendActionBar(this.messages.text(
                    "town.mission.race.running",
                    running.nextNumber(),
                    running.gates(),
                    Math.round(left.getAsLong() / MILLIS)));
        }
        light(driver, running.nextGate().left());
        light(driver, running.nextGate().right());
    }

    /** On top of a buoy. */
    private void light(Player driver, Point buoy) {
        Location place = new Location(
                this.boat.getWorld(),
                this.start.town().middle().x() + buoy.x(),
                this.start.water().getY() + 2.5,
                this.start.town().middle().z() + buoy.z());
        driver.spawnParticle(Particle.HAPPY_VILLAGER, place, 6, 0.2, 0.8, 0.2, 0, null, true);
    }
    // endregion
}
