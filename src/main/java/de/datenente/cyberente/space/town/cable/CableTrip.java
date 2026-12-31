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
package de.datenente.cyberente.space.town.cable;

import org.jspecify.annotations.Nullable;

/** When the gondola goes and where. Without server; only on the thread of the gondola. */
final class CableTrip {

    /** Once somebody sits in it, others can still get in for this time (ticks). */
    static final int BOARDING_TICKS = 80;

    /** With all seats taken nobody has to wait. */
    static final int FULL_TICKS = 20;

    /** Between a call and the start, if nobody sits in it. */
    static final int CALL_TICKS = 20;

    /** From the end of the ride until everybody gets out. */
    static final int ARRIVAL_TICKS = 10;

    private enum Phase {
        WAITING,
        MOVING,
        ARRIVED
    }

    /** What happened in this tick. */
    enum Event {
        NONE,
        /** It would go now, see {@link #stay}. */
        LEAVES,
        ARRIVES,
        /** Everybody gets out. */
        ENDS
    }

    private final int seats;
    private Phase phase = Phase.WAITING;
    private CableStation station;

    /** Who waits there; null if nobody has called. */
    private @Nullable CableStation called;

    /** Since the phase began, or since somebody got in or called. */
    private int ticks;

    private boolean isLeaving;

    /** @param station where it waits */
    CableTrip(CableStation station, int seats) {
        this.station = station;
        this.seats = seats;
    }

    /** @param riders how many sit in it now */
    Event tick(int riders) {
        return switch (this.phase) {
            case WAITING -> waits(riders);
            case MOVING -> {
                if (++this.ticks < CableMotion.TICKS) yield Event.NONE;
                this.station = this.station.other();
                begin(Phase.ARRIVED);
                yield Event.ARRIVES;
            }
            case ARRIVED -> {
                if (++this.ticks < ARRIVAL_TICKS) yield Event.NONE;
                begin(Phase.WAITING);
                yield Event.ENDS;
            }
        };
    }

    private Event waits(int riders) {
        if (this.called == this.station) this.called = null;
        boolean wants = riders > 0 || this.called != null;
        if (wants != this.isLeaving) {
            this.isLeaving = wants;
            this.ticks = 0;
        }
        if (!wants) return Event.NONE;
        this.ticks++;
        if (secondsLeft(riders) > 0) return Event.NONE;
        begin(Phase.MOVING);
        return Event.LEAVES;
    }

    private void begin(Phase next) {
        this.phase = next;
        this.ticks = 0;
        this.isLeaving = false;
    }

    /** Until it goes with these riders, rounded up. */
    int secondsLeft(int riders) {
        int wait = riders == 0 ? CALL_TICKS : BOARDING_TICKS;
        int left = wait - this.ticks;
        if (riders >= this.seats) left = Math.min(left, FULL_TICKS - this.ticks);
        return Math.ceilDiv(Math.max(0, left), 20);
    }

    /** Right after {@link Event#LEAVES}: something is in the way, so it does not go, and nobody waits for it any longer. */
    void stay() {
        begin(Phase.WAITING);
        this.called = null;
    }

    /**
     * Somebody wants to have it there.
     *
     * @return whether it is there already
     */
    boolean call(CableStation from) {
        if (isWaiting() && this.station == from) return true;
        this.called = from;
        return false;
    }

    /** One can only get in while it hangs still. */
    boolean isWaiting() {
        return this.phase == Phase.WAITING;
    }

    boolean isMoving() {
        return this.phase == Phase.MOVING;
    }

    /** Where it is, or where it comes from. */
    CableStation station() {
        return this.station;
    }

    /** Where it will be next, if nothing else happens. */
    CableStation goal() {
        return isMoving() ? this.station.other() : this.station;
    }

    /** Along x, relative to the middle of the town. */
    double place() {
        return isMoving() ? CableMotion.place(this.station, this.ticks) : this.station.dock();
    }
}
