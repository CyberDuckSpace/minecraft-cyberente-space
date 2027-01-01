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

import de.datenente.cyberente.space.town.residents.ChickRow.Place;
import de.datenente.cyberente.space.town.residents.DuckAnimation.Activity;

/** Plays one chick: it is where the {@link ChickRow} of its mother wants it. On the region of the chick, which may be another one. */
final class ChickActor {

    /** How often it looks who is there. */
    private static final int LOOK_AROUND_TICKS = 10;

    private final Ducks ducks;
    private final DuckBody body;

    private Activity activity = Activity.STAND;
    private float yaw;
    private int ticks;
    private int since;
    private int peepUntil;

    ChickActor(Ducks ducks, DuckBody body, float yaw) {
        this.ducks = ducks;
        this.body = body;
        this.yaw = yaw;
    }

    DuckBody body() {
        return this.body;
    }

    /**
     * One step.
     *
     * @param rest what it does where it does not move
     */
    void play(Place place, Activity rest) {
        this.ticks += DuckWalk.STEP_TICKS;
        this.yaw = DuckActor.turn(this.yaw, place.yaw());
        this.body.follow(place.position(), place.swims(), this.yaw);
        if (this.ticks % LOOK_AROUND_TICKS == 0) {
            if (!this.body.isComplete()) {
                this.body.remove();
                return;
            }
            this.body.updateViewers();
        }
        if (!this.body.isSeen()) return;
        Activity now = now(place, rest);
        if (now != this.activity) {
            this.activity = now;
            this.since = this.ticks;
        }
        this.body.show(now, DuckAnimation.at(now, this.ticks - this.since), this.yaw);
    }

    private Activity now(Place place, Activity rest) {
        if (place.swims()) return Activity.SWIM;
        if (place.isMoving()) return Activity.WALK;
        return this.ticks < this.peepUntil ? Activity.QUACK : rest;
    }

    /** Somebody has clicked it. */
    void peep() {
        if (opensBill()) this.ducks.voice().peep(this.body);
    }

    /** By itself, quietly. */
    void murmur() {
        if (this.body.isSeen() && opensBill()) this.ducks.voice().murmur(this.body);
    }

    /** False while it is open: a second peep right after the first would only stutter. */
    private boolean opensBill() {
        if (this.ticks < this.peepUntil) return false;
        this.peepUntil = this.ticks + DuckAnimation.QUACK_TICKS;
        return true;
    }
}
