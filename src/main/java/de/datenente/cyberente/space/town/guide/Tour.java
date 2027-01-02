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
package de.datenente.cyberente.space.town.guide;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.TaskHandle;
import de.datenente.cyberente.space.tour.TourProgress;
import de.datenente.cyberente.space.town.TownLayout.Spot;
import de.datenente.cyberente.space.town.residents.DuckActor;
import de.datenente.cyberente.space.town.residents.DuckSpeech;
import de.datenente.cyberente.space.town.residents.DuckWalk;
import de.datenente.cyberente.space.town.residents.Routes;
import de.datenente.cyberente.space.town.residents.Townsfolk;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.entity.Player;

/** Fridolin walks through the town with one player, who is the only one to see this Fridolin. On the region of the duck. */
final class Tour implements Consumer<TaskHandle> {

    private final Messages messages;
    private final DuckSpeech speech;
    private final Player guest;
    private final List<Spot> stops;
    private final DuckActor actor;
    private final BooleanSupplier isWanted;
    private final Wishes wishes;
    private final TourProgress progress;

    private int ticks;
    private boolean walks = true;

    /** What the player wants, and how far he is. On the region of the duck. */
    interface Wishes {

        /** Whether he wants to skip this stop, asked again and again. */
        boolean skips(Spot stop);

        void setsOutFor(Spot stop);

        void finishes();
    }

    /**
     * @param stops at least one
     * @param isWanted false once the feature is off or the player had enough
     */
    Tour(
            Messages messages,
            DuckSpeech speech,
            Player guest,
            List<Spot> stops,
            DuckActor actor,
            BooleanSupplier isWanted,
            Wishes wishes) {
        this.messages = messages;
        this.speech = speech;
        this.guest = guest;
        this.stops = stops;
        this.actor = actor;
        this.isWanted = isWanted;
        this.wishes = wishes;
        this.progress = new TourProgress(stops.size());
        goOn();
    }

    @Override
    public void accept(TaskHandle task) {
        if (!this.guest.isConnected() || !this.isWanted.getAsBoolean()) {
            end(task);
            return;
        }
        this.ticks += DuckWalk.STEP_TICKS;
        if (this.ticks % TourProgress.PERIOD_TICKS == 0 && !goesOn()) {
            end(task);
            return;
        }
        this.actor.play(this.walks);
    }

    /** @return false at the end */
    private boolean goesOn() {
        boolean isAtStop = !this.actor.walk().isOnTheWay();
        boolean isSkipped = this.wishes.skips(this.stops.get(this.progress.stop()));
        TourProgress.Action action = isSkipped ? this.progress.skip() : this.progress.next(isAtStop, distance());
        this.walks = action == TourProgress.Action.WALK || action == TourProgress.Action.GO_ON;
        switch (action) {
            case WALK -> {}
            case WAIT -> lookAtGuest();
            case CALL -> {
                lookAtGuest();
                say("town.guide.waiting");
            }
            case TELL -> {
                lookAtGuest();
                TourStop.at(this.stops.get(this.progress.stop()).id()).ifPresent(stop -> say(stop.textKey()));
            }
            case GO_ON -> goOn();
            case FINISH -> {
                this.wishes.finishes();
                say("town.guide.end");
            }
            case GIVE_UP -> say("town.guide.lost");
        }
        return action != TourProgress.Action.FINISH && action != TourProgress.Action.GIVE_UP;
    }

    private void goOn() {
        Spot stop = this.stops.get(this.progress.stop());
        this.wishes.setsOutFor(stop);
        this.actor.walk().goTo(stop, Routes.ON_FOOT);
    }

    /** Somebody on another region (Folia) is far away. */
    private double distance() {
        if (!Bukkit.isOwnedByCurrentRegion(this.guest)) return Double.POSITIVE_INFINITY;
        Location here = this.actor.body().place();
        Location there = this.guest.getLocation();
        return here.getWorld().equals(there.getWorld()) ? here.distance(there) : Double.POSITIVE_INFINITY;
    }

    private void lookAtGuest() {
        if (distance() < Double.POSITIVE_INFINITY) this.actor.face(this.guest.getLocation());
    }

    private void say(String key) {
        this.speech.say(this.guest, Townsfolk.FRIDOLIN, this.messages.text(key));
        this.actor.quack();
    }

    private void end(TaskHandle task) {
        task.cancel();
        if (this.guest.isConnected()) {
            this.guest.spawnParticle(Particle.CLOUD, this.actor.body().place().add(0, 0.7, 0), 12, 0.3, 0.4, 0.3, 0.02);
        }
        this.actor.body().remove();
    }
}
