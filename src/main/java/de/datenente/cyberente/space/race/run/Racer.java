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
package de.datenente.cyberente.space.race.run;

import de.datenente.cyberente.scheduler.TaskHandle;
import de.datenente.cyberente.space.race.run.RaceProgress.Step;
import de.datenente.cyberente.space.race.track.Spot;
import de.datenente.cyberente.space.race.world.TrackSite;
import de.datenente.cyberente.space.vehicles.LentCar;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerTeleportEvent.TeleportCause;
import org.jspecify.annotations.Nullable;

/**
 * One driver in a {@link Race}, from the way there to the way home. Everything on the thread of the player (Folia: the car
 * they sit in is in the same region), if nothing else is said.
 */
final class Racer implements Consumer<TaskHandle> {

    /** The same for all, so times can be compared; the vehicle settings of the server do not matter. */
    static final int MAX_KMH = 80;

    /** Whoever falls deeper would be hurt; they must not escape by a race. */
    private static final float MAX_FALL = 3f;

    private static final int HUD_INTERVAL = 4;

    /** Without a gate for so long (ticks) somebody is warned, and then out. */
    private static final int IDLE_WARNING = 40 * 20;

    private static final int MAX_IDLE = 60 * 20;

    /** Until a car that is gone is replaced, and between two resets. */
    private static final int CAR_TICKS = 40;

    private static final int RESET_TICKS = 60;

    /** To see the result. */
    private static final long HOME_DELAY = 5 * 20L;

    private enum State {
        /** On the way to the grid. */
        ENTERING,
        DRIVING,
        ARRIVED,
        GONE
    }

    private final Player player;
    private final Race race;
    private final RaceServices services;
    private final TrackSite site;
    private final Spot start;
    private final String color;
    private final RaceProgress progress;
    private final RaceHud hud;

    /** Ends when they are out of the race world, or have left the server. */
    private final CompletableFuture<Void> gone = new CompletableFuture<>();

    private volatile State state = State.ENTERING;
    private @Nullable LentCar car;

    /** They are being teleported to the grid or to a gate. */
    private boolean isMoving;

    private boolean isWarned;
    private int carless;
    private int sinceReset = RESET_TICKS;
    private int ticks;

    /** @param color of the car */
    Racer(Player player, Race race, RaceServices services, Spot start, String color) {
        this.player = player;
        this.race = race;
        this.services = services;
        this.site = race.site();
        this.start = start;
        this.color = color;
        this.progress = new RaceProgress(race.track(), race.settings().laps(), start);
        this.hud = new RaceHud(services.messages(), player);
    }

    // region State
    Player player() {
        return this.player;
    }

    /** From any thread, like the other questions. */
    boolean isDriving() {
        return this.state == State.DRIVING;
    }

    boolean isEntering() {
        return this.state == State.ENTERING;
    }

    CompletableFuture<Void> whenGone() {
        return this.gone;
    }
    // endregion

    // region Enter
    /** Whether they can leave where they are now without losing or escaping anything. */
    static boolean isReady(Player player) {
        return !player.isDead()
                && !player.isInsideVehicle()
                && !player.isSleeping()
                && player.getFallDistance() < MAX_FALL;
    }

    void enter() {
        if (!isReady(this.player)) {
            leave(Exit.NOT_READY);
            return;
        }
        this.services.home().remember(this.player);
        this.isMoving = true;
        Location grid = this.site.place(this.start);
        this.services
                .fade()
                .depart(this.player, grid, () -> this.player.teleportAsync(grid, TeleportCause.PLUGIN))
                .whenComplete((moved, error) -> {
                    boolean isThere = error == null && Boolean.TRUE.equals(moved);
                    onThread(() -> entered(isThere));
                });
    }

    private void entered(boolean isThere) {
        this.isMoving = false;
        if (this.state != State.ENTERING) {
            // Cancelled on the way
            wayOut();
            return;
        }
        if (!isThere) {
            leave(Exit.NOT_READY);
            return;
        }
        this.state = State.DRIVING;
        this.hud.show();
        this.services.scheduler().runOnTimer(this.player, this, null, 1, 1);
        seat(this.start);
    }

    private void onThread(Runnable work) {
        if (this.services.scheduler().runOn(this.player, work, this::quit) == null) quit();
    }
    // endregion

    // region Car
    private void seat(Spot spot) {
        this.player.setFallDistance(0);
        Optional<LentCar> lent = this.services.cars().lend(this.site.place(spot), this.color, MAX_KMH, this::clicked);
        if (lent.isEmpty()) {
            leave(Exit.NO_CAR);
            return;
        }
        this.car = lent.get();
        this.car.hold(!this.race.isRunning());
        this.car.seat(this.player);
    }

    /** Only the own car. */
    private void clicked(Player clicker) {
        if (clicker.equals(this.player) && this.car != null) this.car.seat(this.player);
    }

    private void takeCar() {
        LentCar old = this.car;
        this.car = null;
        if (old == null) return;
        if (old.isDrivenBy(this.player)) this.player.leaveVehicle();
        old.takeBack();
    }

    /** They ask for it: back to the last gate. */
    void resetByCommand() {
        if (this.state == State.DRIVING && this.race.isRunning() && this.sinceReset >= RESET_TICKS) reset();
    }

    private void reset() {
        this.isMoving = true;
        this.sinceReset = 0;
        Spot spot = this.progress.spot();
        takeCar();
        this.player.teleportAsync(this.site.place(spot), TeleportCause.PLUGIN).whenComplete((moved, error) -> {
            boolean isThere = error == null && Boolean.TRUE.equals(moved);
            onThread(() -> {
                this.isMoving = false;
                if (this.state == State.GONE) wayOut();
                // Otherwise the next tick sees that there is no car
                if (this.state != State.DRIVING || !isThere) return;
                this.progress.put(spot);
                seat(spot);
            });
        });
    }
    // endregion

    // region Drive
    @Override
    public void accept(TaskHandle task) {
        if (this.state == State.GONE) {
            task.cancel();
            return;
        }
        if (this.player.isDead()) return;
        if (this.player.getWorld() != this.site.world()) {
            leave(Exit.LEFT);
            return;
        }
        if (this.state != State.DRIVING) return;
        this.ticks++;
        this.sinceReset++;
        boolean drives = isInCar();
        boolean isRunning = this.race.isRunning();
        if (this.car != null) this.car.hold(!isRunning);
        if (isRunning) drive(drives);
        if (this.state != State.DRIVING) return;
        if (!this.isMoving && (this.site.isBelow(this.player.getLocation()) || isCarGone())) reset();
        if (isRunning && this.ticks % HUD_INTERVAL == 0) {
            this.hud.update(
                    this.progress,
                    this.race.settings().laps(),
                    this.race.place(this.player.getUniqueId()),
                    this.race.drivers());
        }
    }

    private boolean isInCar() {
        return !this.isMoving && this.car != null && !this.car.isGone() && this.car.isDrivenBy(this.player);
    }

    private boolean isCarGone() {
        this.carless = this.car == null || this.car.isGone() ? this.carless + 1 : 0;
        return this.carless > CAR_TICKS;
    }

    private void drive(boolean drives) {
        Step step = Step.NOTHING;
        if (drives) step = this.progress.move(this.site.point(this.player.getLocation()));
        else this.progress.stand();
        this.race.report(this.player.getUniqueId(), this.progress.score());
        switch (step) {
            case GATE -> this.isWarned = false;
            case LAP -> {
                this.isWarned = false;
                this.player.playSound(this.player, Sound.BLOCK_NOTE_BLOCK_PLING, 1f, 1.5f);
                this.services
                        .messages()
                        .send(
                                this.player,
                                "race.lap",
                                this.progress.lap() - 1,
                                RaceClock.show(RaceClock.millis(this.progress.lastLap())));
            }
            case FINISH -> arrive();
            case NOTHING -> watchIdle();
        }
    }

    private void watchIdle() {
        if (this.progress.idleTicks() > MAX_IDLE) {
            leave(Exit.IDLE);
        } else if (this.progress.idleTicks() > IDLE_WARNING && !this.isWarned) {
            this.isWarned = true;
            this.services.messages().send(this.player, "race.idle-warning");
        }
    }

    private void arrive() {
        this.state = State.ARRIVED;
        this.hud.hide();
        this.player.playSound(this.player, Sound.UI_TOAST_CHALLENGE_COMPLETE, 1f, 1f);
        this.race.arrived(this, this.progress.ticks(), RaceClock.millis(this.progress.bestLap()));
        Runnable home = () -> {
            if (this.state == State.ARRIVED) goHome();
        };
        if (this.services.scheduler().runOnLater(this.player, home, this::quit, HOME_DELAY) == null) quit();
    }
    // endregion

    // region Leave
    /** Out of the race. Nothing happens for somebody who has left or arrived already. */
    void leave(Exit reason) {
        if (this.state != State.ENTERING && this.state != State.DRIVING) return;
        this.state = State.GONE;
        this.hud.hide();
        takeCar();
        if (reason.messageKey() != null) this.services.messages().send(this.player, reason.messageKey());
        this.race.left(this);
        if (reason == Exit.QUIT) this.gone.complete(null);
        // Otherwise they are on the way, and have to arrive first
        else if (!this.isMoving) wayOut();
    }

    private void wayOut() {
        boolean isInWorld = this.player.getWorld() == this.site.world();
        // The dead are brought home when they come back
        if (isInWorld && !this.player.isDead()) {
            goHome();
            return;
        }
        if (!isInWorld) this.services.home().forget(this.player);
        this.gone.complete(null);
    }

    /** From any thread. */
    void leaveLater(Exit reason) {
        onThread(() -> leave(reason));
    }

    /** They are no longer on the server; whatever else there is to do was done on the event. */
    private void quit() {
        if (this.state == State.ENTERING || this.state == State.DRIVING) {
            this.state = State.GONE;
            if (this.car != null) this.car.takeBack();
            this.race.left(this);
        }
        this.gone.complete(null);
    }

    private void goHome() {
        this.state = State.GONE;
        this.hud.hide();
        takeCar();
        this.services.home().bring(this.player).whenComplete((isBack, error) -> this.gone.complete(null));
    }

    /** The player leaves the server; the way home waits for them. */
    void onQuit() {
        if (this.state == State.ARRIVED) {
            this.state = State.GONE;
            takeCar();
            this.gone.complete(null);
        } else {
            leave(Exit.QUIT);
        }
    }
    // endregion
}
