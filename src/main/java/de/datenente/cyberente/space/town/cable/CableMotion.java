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

/** Where the gondola is on its way: it starts and stops gently. Without server. */
final class CableMotion {

    /** Ticks until it has its full speed, and as many for slowing down. */
    private static final int RAMP = 40;

    /** Of a whole ride (ticks). */
    static final int TICKS = 240;

    private CableMotion() {}

    /** @return 0 at the start, 1 at the end */
    static double share(int tick) {
        double time = Math.clamp((double) tick, 0, TICKS);
        // The way at full speed for all but one ramp is the whole way
        double fullSpeed = 1.0 / (TICKS - RAMP);
        if (time > TICKS / 2.0) return 1 - fullSpeed * begin(TICKS - time);
        return fullSpeed * begin(time);
    }

    /** How long it would have to go at full speed to get as far. */
    private static double begin(double time) {
        return time < RAMP ? time * time / (2 * RAMP) : time - RAMP / 2.0;
    }

    /** Along x, relative to the middle of the town. */
    static double place(CableStation from, int tick) {
        return from.dock() + (from.other().dock() - from.dock()) * share(tick);
    }
}
