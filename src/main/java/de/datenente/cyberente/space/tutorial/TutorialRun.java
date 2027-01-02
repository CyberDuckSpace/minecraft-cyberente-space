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
package de.datenente.cyberente.space.tutorial;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.TaskHandle;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.tour.TourMemory;
import de.datenente.cyberente.space.tour.TourProgress;
import de.datenente.cyberente.travel.TravelFade;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerTeleportEvent.TeleportCause;
import org.bukkit.plugin.Plugin;
import org.jspecify.annotations.Nullable;

/** One player goes from stop to stop. Runs on his timer, and everything here on his thread. */
final class TutorialRun implements Consumer<TaskHandle> {

    /**
     * What every run needs.
     *
     * @param enabled whether there is a tutorial at the moment
     */
    record Services(
            Plugin plugin,
            TaskScheduler scheduler,
            Messages messages,
            TravelFade fade,
            Guides guides,
            TutorialTasks tasks,
            TourMemory<TutorialStop> memory,
            SeenStops seen,
            BooleanSupplier enabled) {
        Logger logger() {
            return this.plugin.getLogger();
        }
    }

    /** How it ends. */
    enum End {
        /** He has seen the last stop. */
        FINISHED,
        /** He had enough, or the tutorial is switched off. */
        STOPPED,
        /** He went away on his own, he stays where he is. */
        LEFT
    }

    private final Services services;
    private final Player guest;
    private final World lobby;
    private final List<TutorialStop> stops;
    private final boolean hasFlights;
    private final Consumer<End> onEnd;
    private final TourProgress progress;

    private boolean isTravelling;
    /** From then on he is in the station, until he goes away. */
    private boolean hasArrived;

    private boolean isOver;
    private @Nullable TutorialStop skipped;

    /** He was asked to do something at this stop, and has not. */
    private boolean isLeftUndone;

    private Guides.@Nullable Guide guide;
    private @Nullable Talk talk;
    private @Nullable CameraFlight flight;

    /**
     * @param stops at least one
     * @param hasFlights false for Bedrock: there nobody knows whether the camera moves smoothly
     * @param onEnd at most once, he is still where the run has left him
     */
    TutorialRun(
            Services services,
            Player guest,
            World lobby,
            List<TutorialStop> stops,
            boolean hasFlights,
            Consumer<End> onEnd) {
        this.services = services;
        this.guest = guest;
        this.lobby = lobby;
        this.stops = stops;
        this.hasFlights = hasFlights;
        this.onEnd = onEnd;
        this.progress = new TourProgress(stops.size());
    }

    void start() {
        this.services
                .scheduler()
                .runOnTimer(this.guest, this, null, TourProgress.PERIOD_TICKS, TourProgress.PERIOD_TICKS);
        travel(stop());
    }

    private TutorialStop stop() {
        return this.stops.get(this.progress.stop());
    }

    // region Every half second
    @Override
    public void accept(TaskHandle timer) {
        if (this.isOver) {
            timer.cancel();
            return;
        }
        if (!this.services.enabled().getAsBoolean()) {
            end(End.STOPPED);
            return;
        }
        if (this.isTravelling) return;
        TutorialStop here = stop();
        if (here == this.skipped) {
            act(this.progress.skip());
            return;
        }
        TourProgress.Action action = this.progress.next(true, distance(), isBusy());
        boolean isAtItsEnd = action == TourProgress.Action.GO_ON || action == TourProgress.Action.FINISH;
        if (isAtItsEnd && !this.isLeftUndone) this.services.seen().add(this.guest, here);
        act(action);
    }

    private boolean isBusy() {
        return this.flight != null || this.talk != null;
    }

    private void act(TourProgress.Action action) {
        switch (action) {
            case WALK, WAIT -> {
                lookAtGuest();
                if (this.talk != null && !this.talk.goOn(TourProgress.PERIOD_TICKS)) {
                    this.isLeftUndone = this.talk.isLeftUndone();
                    this.talk = null;
                }
            }
            case CALL -> this.services.messages().send(this.guest, "tutorial.waiting", guideName());
            case TELL -> tell();
            case GO_ON -> travel(stop());
            case FINISH -> end(End.FINISHED);
            case GIVE_UP -> end(End.LEFT);
        }
    }

    private Component guideName() {
        return stop().guide().name(this.services.messages());
    }

    private void tell() {
        TutorialStop stop = stop();
        Messages messages = this.services.messages();
        Talk begun = new Talk(
                messages,
                this.guest,
                stop.guide(),
                messages.lines(stop.linesKey()),
                () -> stop.task().flatMap(kind -> this.services.tasks().begin(kind, this.guest, this.lobby)));
        begun.goOn(0);
        this.talk = begun;
    }

    /** From the guide; who flies is with him. */
    private double distance() {
        if (this.flight != null) return 0;
        if (!this.guest.getWorld().equals(this.lobby)) return Double.POSITIVE_INFINITY;
        return this.guest.getLocation().distance(stop().spot().guide(this.lobby));
    }

    private void lookAtGuest() {
        Guides.Guide present = this.guide;
        if (present == null || !present.isOwn() || this.flight != null) return;
        Location eyes = this.guest.getEyeLocation();
        Entity figure = present.figure();
        this.services
                .scheduler()
                .runOn(
                        figure,
                        () -> {
                            Location look = figure.getLocation();
                            look.setDirection(
                                    eyes.toVector().subtract(look.toVector()).setY(0));
                            figure.setRotation(look.getYaw(), 0);
                        },
                        null);
    }
    // endregion

    // region On the way
    private void travel(TutorialStop stop) {
        leaveStop();
        this.services.memory().setNext(this.guest, stop.id());
        this.isTravelling = true;
        this.isLeftUndone = false;
        this.services.guides().call(stop, this.lobby).whenComplete((called, error) -> {
            if (error != null)
                this.services.logger().log(Level.WARNING, "No stop " + stop.id() + " in the tutorial", error);
            Optional<Guides.Guide> here = error == null ? called : Optional.empty();
            this.services
                    .scheduler()
                    .runOn(this.guest, () -> set(stop, here), () -> here.ifPresent(this.services.guides()::dismiss));
        });
    }

    private void set(TutorialStop stop, Optional<Guides.Guide> called) {
        if (this.isOver) {
            called.ifPresent(this.services.guides()::dismiss);
            return;
        }
        if (called.isEmpty()) {
            this.isTravelling = false;
            // Not his fault
            this.services.seen().add(this.guest, stop);
            act(this.progress.skip());
            return;
        }
        this.guide = called.get();
        CameraPath path = this.hasFlights ? stop.flight().orElse(null) : null;
        boolean isThere = path == null && isAt(stop) && !this.guest.isInsideVehicle();
        if (isThere) {
            arrive(stop, null);
            return;
        }
        Location target = path == null ? stop.spot().guest(this.lobby) : path.at(this.lobby, 0);
        this.services
                .fade()
                .depart(this.guest, target, () -> move(target, path != null))
                .whenComplete((isThereNow, error) -> this.services
                        .scheduler()
                        .runOn(
                                this.guest,
                                () -> {
                                    if (this.isOver) return;
                                    if (hasLeft()) end(End.LEFT);
                                    else if (Boolean.TRUE.equals(isThereNow)) arrive(stop, path);
                                    else end(End.STOPPED);
                                },
                                null));
    }

    private CompletableFuture<Boolean> move(Location target, boolean isFlight) {
        if (this.isOver || hasLeft()) return CompletableFuture.completedFuture(false);
        this.guest.leaveVehicle();
        if (isFlight) BeforeTutorial.takeOff(this.guest);
        return this.guest.teleportAsync(target, TeleportCause.PLUGIN);
    }

    private boolean isAt(TutorialStop stop) {
        Location place = stop.spot().guest(this.lobby);
        return this.guest.getWorld().equals(this.lobby)
                && this.guest.getLocation().distanceSquared(place) < 4;
    }

    private void arrive(TutorialStop stop, @Nullable CameraPath path) {
        this.isTravelling = false;
        this.hasArrived = true;
        if (this.guide != null) this.services.guides().show(this.guest, this.guide);
        if (path == null) {
            BeforeTutorial.land(this.guest);
            return;
        }
        // The rules of the world he comes from may have given him another game mode
        BeforeTutorial.takeOff(this.guest);
        this.flight = CameraFlight.start(
                this.services.plugin(), this.services.scheduler(), this.guest, path, () -> touchDown(stop));
    }

    /** At the end of a flight. */
    private void touchDown(TutorialStop stop) {
        // On Folia somebody may have taken him away a moment ago: nobody brings him back
        if (this.isOver || this.flight == null || hasLeft()) return;
        this.isTravelling = true;
        this.flight = null;
        this.guest
                .teleportAsync(stop.spot().guest(this.lobby), TeleportCause.PLUGIN)
                .whenComplete((isThere, error) -> this.services
                        .scheduler()
                        .runOn(
                                this.guest,
                                () -> {
                                    if (this.isOver) return;
                                    BeforeTutorial.land(this.guest);
                                    this.isTravelling = false;
                                },
                                null));
    }

    private void leaveStop() {
        if (this.flight != null) this.flight.cancel();
        if (this.talk != null) this.talk.end();
        if (this.guide != null) this.services.guides().dismiss(this.guide);
        this.flight = null;
        this.talk = null;
        this.guide = null;
    }
    // endregion

    // region From outside
    /** What he has to do right now. */
    Optional<TutorialTask> task() {
        return this.talk == null ? Optional.empty() : this.talk.task();
    }

    /** Goes on with the next stop, unless he has left this one in the meantime. */
    boolean skip(TutorialStop stop) {
        if (stop() != stop) return false;
        this.skipped = stop;
        return true;
    }

    boolean isGuide(Entity entity) {
        return this.guide != null && this.guide.figure().equals(entity);
    }

    /** Whether he was told to click the button in the menu, and has just done it. */
    boolean hasFoundMenu() {
        if (this.talk == null || !(this.talk.task().orElse(null) instanceof MenuTask task)) return false;
        task.clicked();
        return true;
    }

    /** Whether he has gone somewhere else. On the way here he may still be in another world. */
    boolean hasLeft() {
        return this.hasArrived && !this.guest.getWorld().equals(this.lobby);
    }

    void end(End how) {
        if (this.isOver) return;
        abandon();
        this.onEnd.accept(how);
    }

    /** Without {@code onEnd}. */
    void abandon() {
        this.isOver = true;
        leaveStop();
    }
    // endregion
}
