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
package de.datenente.cyberente.space.missions;

import java.util.SplittableRandom;

/**
 * How far from the station the place of a stage lies, in blocks. A stage without one is near, see {@link MissionArea}.
 *
 * @param from at least
 * @param to at most
 */
public record Distance(int from, int to) {

    /** Closer there are the landing pads. */
    static final int MIN = 80;

    /** Further away nobody finds the way back. */
    static final int MAX = 5000;

    public Distance {
        if (from < MIN || to > MAX || from > to) {
            throw new IllegalArgumentException(
                    "\"distance\" needs two numbers from " + MIN + " to " + MAX + ", the smaller one first");
        }
    }

    double choose(SplittableRandom random) {
        return this.from + random.nextDouble() * (this.to - this.from);
    }
}
