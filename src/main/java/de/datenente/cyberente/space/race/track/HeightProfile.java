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
package de.datenente.cyberente.space.race.track;

/**
 * How high the road is, in half blocks: slabs make the slopes smooth. Level around the start.
 *
 * @param length of the lap
 * @param rise of the hills (half blocks), 0 for a level course
 * @param hills how many
 */
record HeightProfile(double length, int rise, int hills) {

    static final HeightProfile LEVEL = new HeightProfile(1, 0, 0);

    /** One hill for so much road. */
    private static final double HILL_LENGTH = 190;

    private static final int MAX_RISE = 14;

    /** Half blocks for each block of road: a step comes every fourth block or later. */
    static final double MAX_SLOPE = 0.25;

    private static final double LEVEL_BEFORE = StartGrid.LENGTH + 2;
    private static final double LEVEL_AFTER = StartGrid.RUN_UP;

    static HeightProfile hilly(double length) {
        int hills = (int) Math.max(1, Math.round(length / HILL_LENGTH));
        double way = length - LEVEL_BEFORE - LEVEL_AFTER;
        int rise = (int) Math.min(MAX_RISE, MAX_SLOPE * way / (Math.PI * hills));
        return new HeightProfile(length, rise, hills);
    }

    /** In half blocks above the lowest road. */
    int at(double place) {
        if (this.rise == 0) return 0;
        double from = place % this.length;
        if (from < 0) from += this.length;
        double way = this.length - LEVEL_BEFORE - LEVEL_AFTER;
        double part = Math.clamp((from - LEVEL_AFTER) / way, 0, 1);
        return (int) Math.round(this.rise * (1 - Math.cos(2 * Math.PI * this.hills * part)) / 2);
    }

    /** The y of the surface; the lowest road has its blocks at y = 0. */
    double top(double place) {
        return 1 + at(place) / 2.0;
    }
}
