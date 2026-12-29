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

import java.util.List;
import java.util.stream.IntStream;

/** Where the cars stand before the start: two next to each other, in rows behind the line. */
public final class StartGrid {

    /** As many as may drive in one race. */
    public static final int PLACES = 8;

    private static final int COLUMNS = 2;

    /** From the line to the middle of the first row, and from row to row; the longest car has 4 blocks. */
    private static final double FIRST_ROW = 4;

    private static final double ROW = 5.5;

    /** From the middle of the road. */
    static final double SIDE = 1.75;

    /** Straight road behind the line. */
    static final double LENGTH = FIRST_ROW + (PLACES / COLUMNS - 1) * ROW + 4;

    /** Straight road after the line. */
    static final double RUN_UP = 12;

    private StartGrid() {}

    /** The best place first, beginning on the right. */
    static List<Spot> on(Centerline line, HeightProfile heights) {
        return IntStream.range(0, PLACES)
                .mapToObj(place -> {
                    double behind = -(FIRST_ROW + place / COLUMNS * ROW);
                    double side = place % COLUMNS == 0 ? SIDE : -SIDE;
                    double heading = line.headingAt(behind);
                    return new Spot(line.at(behind).ahead(heading, 0, side), heights.top(behind), heading);
                })
                .toList();
    }
}
