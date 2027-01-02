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
package de.datenente.cyberente.space.vacuum;

/** The air a player has left without a suit. Counted once per second. Pure rules, without a server. */
final class AirLeft {

    /** What happens to somebody in this second. */
    enum Step {
        /** Nothing: just arrived, so there is time to put something on. */
        GRACE,
        /** The air runs out. */
        RUNNING_OUT,
        /** There is none left. */
        SUFFOCATING,
        /** There is none left, but this one is spared. */
        SPARED
    }

    private final int full;

    /** Seconds. */
    private int grace;

    private int air;

    /** Whether the player has died of it and was in no safe place since: nobody dies of it again and again. */
    private boolean isSpared;

    AirLeft(int seconds) {
        this.full = seconds;
        this.air = seconds;
    }

    /** The player has come from somewhere else. */
    void arrive(int graceSeconds) {
        this.grace = graceSeconds;
        this.air = this.full;
    }

    /** A second in a safe place. */
    void breathe() {
        this.air = this.full;
        this.isSpared = false;
    }

    /** A second out there. */
    Step hold() {
        if (this.grace > 0) {
            this.grace--;
            return Step.GRACE;
        }
        if (this.air > 0) {
            this.air--;
            return Step.RUNNING_OUT;
        }
        return this.isSpared ? Step.SPARED : Step.SUFFOCATING;
    }

    void spare() {
        this.isSpared = true;
    }

    int graceSeconds() {
        return this.grace;
    }

    int airSeconds() {
        return this.air;
    }

    /** From 0 to 1. */
    double share() {
        return (double) this.air / this.full;
    }
}
