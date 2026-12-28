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
package de.datenente.cyberente.space.moon.station;

import java.util.Map;

/**
 * A runway for planes and the short way to it from the landing pad. The runway lies along x with its middle at 0/0, the
 * middle of the pad is {@link #PAD_DISTANCE} blocks north of it. Its surface has the height of the pad.
 */
final class RunwayBlueprint {

    static final int HALF_LENGTH = 30;
    static final int HALF_WIDTH = 4;

    /** Between the middle of the runway and the middle of the pad. */
    static final int PAD_DISTANCE = 28;

    private static final int WAY_HALF_WIDTH = 2;

    /** Bare ground beside everything that is paved. */
    private static final int SHOULDER = 1;

    /** The end of the runway without lines, then the stripes, then the marks to aim at. */
    private static final int STRIPES_END = 27;

    private static final int STRIPES_START = 23;
    private static final int AIM_END = 17;
    private static final int AIM_START = 14;

    private static final int LAMP_SPACING = 6;

    private static final String PAVING = "black_concrete";
    private static final String MARK = "white_concrete";
    private static final String WAY = "gray_concrete";
    private static final String WAY_LINE = "yellow_concrete";

    /** Orange light: here the runway ends. */
    private static final String END_LAMP = "shroomlight";

    /** The ground that has to be flat. */
    static final BlockPos RUNWAY_CORNER = new BlockPos(HALF_LENGTH + SHOULDER, 0, HALF_WIDTH + SHOULDER);

    static final BlockPos WAY_CORNER =
            new BlockPos(WAY_HALF_WIDTH + SHOULDER, 0, PadBlueprint.PAD_RADIUS - PAD_DISTANCE);

    private RunwayBlueprint() {}

    /** @param ground what the planet consists of */
    static Map<BlockPos, String> create(String ground) {
        StationCanvas canvas = new StationCanvas();
        for (int x = -HALF_LENGTH; x <= HALF_LENGTH; x++) {
            for (int z = -HALF_WIDTH; z <= HALF_WIDTH; z++) canvas.set(x, 0, z, paint(Math.abs(x), z));
        }
        way(canvas);
        canvas.foundation(ground);
        return canvas.blocks();
    }

    /** @param along distance from the middle */
    static String paint(int along, int z) {
        if (along == HALF_LENGTH) return z % 2 == 0 ? END_LAMP : MARK;
        int aside = Math.abs(z);
        if (aside == HALF_WIDTH) return along % LAMP_SPACING == 0 ? StationCanvas.LAMP : MARK;
        if (along >= STRIPES_START && along <= STRIPES_END) return aside % 2 == 1 ? MARK : PAVING;
        if (along >= AIM_START && along <= AIM_END) return aside == 2 ? MARK : PAVING;
        // The dashed line in the middle
        return z == 0 && along < STRIPES_START && along % 4 < 2 ? MARK : PAVING;
    }

    /** From the rim of the pad to the edge of the runway. */
    private static void way(StationCanvas canvas) {
        int rim = PadBlueprint.PAD_RADIUS;
        for (int z = rim - PAD_DISTANCE; z < -HALF_WIDTH; z++) {
            for (int x = -WAY_HALF_WIDTH; x <= WAY_HALF_WIDTH; x++) {
                int toPad = z + PAD_DISTANCE;
                if (x * x + toPad * toPad <= rim * rim) continue;
                canvas.set(x, 0, z, x == 0 ? WAY_LINE : WAY);
            }
        }
    }
}
