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
package de.datenente.cyberente.space.town.residents;

import de.datenente.cyberente.scheduler.TaskHandle;
import de.datenente.cyberente.space.town.TownLayout.Kind;
import de.datenente.cyberente.space.town.TownLayout.Spot;
import de.datenente.cyberente.space.town.residents.DuckAnimation.Activity;
import de.datenente.cyberente.space.town.residents.ResidentSchedule.Stay;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Consumer;
import java.util.function.Predicate;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.entity.Player;

/** One duck and its day: decides where to go and what to do there. On the region of the duck. */
final class Resident implements Consumer<TaskHandle> {

    private static final int THINK_TICKS = 10;

    /** Stays with somebody who talks to it. */
    private static final int CHAT_TICKS = 80;

    /** Looks at players this close. */
    private static final double NEAR = 5;

    private final Townsfolk who;
    private final Spot home;
    private final FreeSpots spots;
    private final Predicate<Spot> isOpen;
    private final DuckActor actor;
    private final Optional<Brood> brood;

    private Stay stay = new Stay(Activity.STAND, 0);
    private Spot goal;
    private int ticks;
    private int stayUntil;
    private int chatUntil;
    private int waitUntil;

    /** Sits at home for the night. */
    private boolean sleeps;

    /**
     * @param isOpen whether one can go to a spot right now
     * @param ground for the chicks, if it has some
     */
    Resident(
            Townsfolk who,
            Spot home,
            FreeSpots spots,
            Predicate<Spot> isOpen,
            Ducks ducks,
            DuckActor actor,
            ChickRow.Ground ground) {
        this.who = who;
        this.home = home;
        this.goal = home;
        this.spots = spots;
        this.isOpen = isOpen;
        this.actor = actor;
        // They do not all leave at once
        this.stayUntil = ThreadLocalRandom.current().nextInt(20, 300);
        DuckWalk walk = actor.walk();
        this.brood = who.chicks()
                .map(chicks -> new Brood(
                        ducks,
                        chicks,
                        new ChickRow(chicks.count(), walk.position(), walk.swims(), home.yaw(), ground),
                        () -> ducks.scheduler().runOn(body().carrier(), this::waitForPeep, null)));
    }

    DuckBody body() {
        return this.actor.body();
    }

    @Override
    public void accept(TaskHandle task) {
        this.ticks += DuckWalk.STEP_TICKS;
        if (this.ticks % THINK_TICKS == 0) {
            if (!body().isComplete()) {
                body().remove();
                task.cancel();
                return;
            }
            think();
            this.brood.ifPresent(chicks -> chicks.look(body()));
        }
        boolean chats = this.ticks < this.chatUntil;
        boolean waits = chats || this.ticks < this.waitUntil;
        this.actor.play(!waits, chats ? Activity.STAND : this.stay.activity());
        this.brood.ifPresent(
                chicks -> chicks.follow(this.actor.walk(), this.sleeps, this.home.yaw(), this.stay.activity()));
    }

    /** It is no longer there. From any thread. */
    void end() {
        this.spots.leave(this.who);
        this.brood.ifPresent(Brood::end);
    }

    /** One of its chicks stands still to peep. */
    private void waitForPeep() {
        this.waitUntil = this.ticks + DuckAnimation.QUACK_TICKS;
    }

    /** Somebody clicked it. */
    void listenTo(Location place) {
        this.chatUntil = this.ticks + CHAT_TICKS;
        this.actor.face(place);
        this.actor.quack();
    }

    // region Decisions
    private void think() {
        DuckWalk walk = this.actor.walk();
        boolean isNight = ResidentSchedule.isNight(body().place().getWorld().getTime(), this.who);
        if (walk.isOnTheWay()) {
            // Nobody leaves the loaded part of the town, and in the evening they go home
            if (walk.next().filter(this.isOpen).isEmpty()) walk.turnBack();
            else if (isNight && !this.goal.equals(this.home)) walk.stopSoon();
            this.stay = new Stay(Activity.STAND, 0);
            this.stayUntil = 0;
            this.sleeps = false;
            return;
        }
        if (this.stayUntil == 0) arrive(isNight);
        else if (this.ticks >= this.stayUntil || isNight && !this.goal.equals(this.home)) leave(isNight);
        else if (this.stay.activity() == Activity.STAND) lookAtSomebody();
    }

    private void arrive(boolean isNight) {
        boolean isHome = this.home.id().equals(this.actor.walk().reached());
        if (isNight && !isHome) {
            leave(true);
            return;
        }
        Kind where = isHome ? this.home.kind() : this.goal.kind();
        this.stay = ResidentSchedule.stay(where, isNight, ThreadLocalRandom.current());
        this.stayUntil = this.ticks + this.stay.ticks();
        this.sleeps = isNight;
        if (isHome) this.actor.face(this.home.yaw());
        else if (where != Kind.CROSSING) this.actor.face(this.goal.yaw());
    }

    private void leave(boolean isNight) {
        this.stayUntil = 0;
        Optional<Spot> next = ResidentSchedule.next(this.who, isNight, ThreadLocalRandom.current())
                .flatMap(kind -> this.spots.take(this.who, kind, this.isOpen, ThreadLocalRandom.current()));
        if (next.isEmpty()) this.spots.leave(this.who);
        this.goal = next.orElse(this.home);
        // Without a way it stays and tries another one later
        this.actor.walk().goTo(this.goal, this.who.swims() ? Routes.EVERYWHERE : Routes.ON_FOOT);
    }

    private void lookAtSomebody() {
        Location here = body().place();
        Player nearest = null;
        double distance = NEAR * NEAR;
        for (Player player : body().watchers()) {
            double away = player.getLocation().distanceSquared(here);
            if (away >= distance || player.getGameMode() == GameMode.SPECTATOR || body().isUnnoticed(player)) continue;
            distance = away;
            nearest = player;
        }
        if (nearest != null) this.actor.face(nearest.getLocation());
        else if (this.home.id().equals(this.actor.walk().reached())) this.actor.face(this.home.yaw());
    }
    // endregion
}
