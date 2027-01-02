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
package de.datenente.cyberente.space.tour;

/**
 * How far a tour is, and what the guide does next: he walks ahead, waits for his guest and tells something at each stop. A guide
 * who does not walk is at each stop at once.
 */
public final class TourProgress {

    /** How often it is asked. */
    public static final int PERIOD_TICKS = 10;

    /** He waits for guests further away than this, until they are this close again (blocks). */
    private static final double FAR = 6;

    private static final double CLOSE = 4.5;

    /** At a stop the guest has time to look around (6 s). */
    private static final int LOOK_TICKS = 120;

    /** Calls a guest who does not come (8 s), and gives up at last (1 min). */
    private static final int CALL_TICKS = 160;

    private static final int PATIENCE_TICKS = 1200;

    public enum Action {
        WALK,
        /** Stands and looks at the guest. */
        WAIT,
        /** The same, and calls him. */
        CALL,
        /** Tells about the stop he is at. */
        TELL,
        /** Sets out for the next stop. */
        GO_ON,
        /** That was the last stop. */
        FINISH,
        /** The guest is gone. */
        GIVE_UP
    }

    private final int stops;
    private int stop;
    private int waited;
    private int looking;
    private boolean isWaiting;
    private boolean isTold;

    public TourProgress(int stops) {
        this.stops = stops;
    }

    /** The one he goes to or is at. */
    public int stop() {
        return this.stop;
    }

    /**
     * @param isAtStop whether he has arrived there
     * @param distance to the guest; infinite if he is not there
     */
    public Action next(boolean isAtStop, double distance) {
        return next(isAtStop, distance, false);
    }

    /** @param isBusy whether there is still something to do at this stop: then he does not go on */
    public Action next(boolean isAtStop, double distance, boolean isBusy) {
        this.isWaiting = distance > (this.isWaiting ? CLOSE : FAR);
        if (this.isWaiting) {
            this.waited += PERIOD_TICKS;
            if (this.waited >= PATIENCE_TICKS) return Action.GIVE_UP;
            return this.waited % CALL_TICKS == 0 ? Action.CALL : Action.WAIT;
        }
        this.waited = 0;
        if (!isAtStop) return Action.WALK;
        if (!this.isTold) {
            this.isTold = true;
            this.looking = LOOK_TICKS;
            return Action.TELL;
        }
        this.looking -= PERIOD_TICKS;
        return this.looking > 0 || isBusy ? Action.WAIT : skip();
    }

    /** Leaves the stop he goes to or is at. */
    public Action skip() {
        this.isTold = false;
        this.stop++;
        return this.stop < this.stops ? Action.GO_ON : Action.FINISH;
    }
}
