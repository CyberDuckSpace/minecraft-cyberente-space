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
package de.datenente.cyberente.space.vehicles.car;

/** Counts the hits on a car: it takes several in a row to take it apart, so nobody does it by accident. */
public final class CarHits {

    /** For most vehicles. */
    public static final int USUAL = 2;

    /** A longer break starts again from the first hit. */
    static final int MAX_BREAK_TICKS = 40;

    private final int needed;
    private int count;
    private int lastTick;

    public CarHits(int needed) {
        this.needed = needed;
    }

    /** @return whether this was the last hit needed */
    public boolean hit(int tick) {
        if (this.count > 0 && tick - this.lastTick > MAX_BREAK_TICKS) this.count = 0;
        this.lastTick = tick;
        return ++this.count >= this.needed;
    }

    /** How many more it takes. */
    public int left() {
        return this.needed - this.count;
    }
}
