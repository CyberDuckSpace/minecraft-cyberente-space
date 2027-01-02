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
import de.datenente.cyberente.space.race.run.FinishTitle;
import de.datenente.cyberente.space.race.run.RaceClock;
import de.datenente.cyberente.space.race.run.RaceProgress;
import de.datenente.cyberente.space.race.run.RaceView;
import de.datenente.cyberente.space.sounds.SoundGroup;
import de.datenente.cyberente.space.town.pond.PondCourse;
import de.datenente.cyberente.space.vehicles.car.LentCar;
import java.util.Optional;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;
import org.jspecify.annotations.Nullable;

/** A lent boat in a race. Everything on its thread; its driver is always in the same region. */
final class RaceBoat {

    /** Without its driver it goes away after this time. */
    private static final int EMPTY_TICKS = 20 * 30;

    private final Messages messages;
    private final Missions missions;
    private final RaceWork.Boats lent;
    private final UUID owner;
    private final LentCar boat;
    private final RaceTask.Start start;

    /** Null while nobody races, for example until a finished lap is saved. */
    private @Nullable Lap lap;

    /** The step of the lap; empty to begin it once more. */
    private volatile String step = "";

    private int emptyTicks;

    /** One try, from the way to the first gate to the finish. */
    private record Lap(RaceProgress progress, RaceView view, long limitMillis) {}

    RaceBoat(
            Messages messages, Missions missions, RaceWork.Boats lent, UUID owner, LentCar boat, RaceTask.Start start) {
        this.messages = messages;
        this.missions = missions;
        this.lent = lent;
        this.owner = owner;
        this.boat = boat;
        this.start = start;
    }

    void board(Player player) {
        this.boat.seat(player);
    }

    /** @return whether it is still needed */
    boolean tick() {
        Assignment assignment = assignment().orElse(null);
        Player player = Bukkit.getPlayer(this.owner);
        boolean isDriven = player != null && this.boat.isDrivenBy(player);
        if (assignment == null || !this.start.pond().town().isInside(this.boat.location())) {
            stop();
            if (isDriven) putAshore(player);
            return false;
        }
        if (!isDriven) {
            // The lap begins again
            stop();
            this.step = "";
            this.emptyTicks++;
            return this.emptyTicks < EMPTY_TICKS && player != null;
        }
        this.emptyTicks = 0;
        if (!assignment.stepId().equals(this.step)) begin(player, assignment);
        if (this.lap != null) race(player, assignment, this.lap);
        return true;
    }

    /** Empty when the race is over, given up or switched off. */
    private Optional<Assignment> assignment() {
        return this.missions
                .tracked(this.owner)
                .filter(assignment -> assignment.mission().task() instanceof RaceTask task && task.isOpen());
    }

    private void begin(Player driver, Assignment assignment) {
        stop();
        this.step = assignment.stepId();
        PondCourse course = this.start.pond().course();
        long limit = course.limitMillis(assignment.progress().delivered());
        RaceView view = this.lent.views().lap(driver, this.start.pond(), limit);
        view.show();
        this.lap = new Lap(
                new RaceProgress(
                        course.track(), 1, course.berth(this.start.pond().point(this.boat.location()))),
                view,
                limit);
    }

    private void stop() {
        if (this.lap != null) this.lap.view().hide();
        this.lap = null;
    }

    private void putAshore(Player driver) {
        this.boat.bring(driver, this.start.jetty());
    }

    // region Race
    private void race(Player driver, Assignment assignment, Lap running) {
        RaceProgress progress = running.progress();
        switch (progress.move(this.start.pond().point(this.boat.location()))) {
            case GATE -> play(driver, Sound.BLOCK_NOTE_BLOCK_BELL, 1f, 1.5f);
            case FINISH -> {
                finish(driver, assignment, RaceClock.millis(progress.bestLap()));
                return;
            }
            case NOTHING, LAP -> {}
        }
        if (PondCourse.leftMillis(running.limitMillis(), progress.lapTicks()) < 0) {
            this.messages.send(driver, "town.mission.race.slow");
            play(driver, Sound.BLOCK_NOTE_BLOCK_BASS, 1f, 0.7f);
            begin(driver, assignment);
            return;
        }
        running.view().update(progress, this.boat, 1, 1);
    }

    private void finish(Player driver, Assignment assignment, long millis) {
        // The next one begins when it is saved
        stop();
        play(driver, Sound.ENTITY_PLAYER_LEVELUP, 0.7f, 1.4f);
        FinishTitle.show(driver, this.messages, 0, millis);
        this.lent.times().finished(driver, millis);
        this.missions.countStep(driver, assignment).thenAccept(isCounted -> {
            if (isCounted) return;
            this.step = "";
            this.messages.send(driver, "town.mission.race.again");
        });
    }

    private static void play(Player driver, Sound sound, float volume, float pitch) {
        SoundGroup.MISSIONS.play(driver, driver.getLocation(), sound, SoundCategory.PLAYERS, volume, pitch);
    }
    // endregion
}
