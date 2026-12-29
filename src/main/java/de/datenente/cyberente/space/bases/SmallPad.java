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
package de.datenente.cyberente.space.bases;

import de.datenente.cyberente.space.moon.station.StationCanvas;

/** The small landing pad in front of the door of a side base. */
public final class SmallPad {

    /** Room for one ship. */
    public static final int RADIUS = 6;

    private static final String GROUND = "gray_concrete";
    private static final String MARK = "white_concrete";

    /** Half the height and half the width of the letter in the middle. */
    private static final int LETTER = 2;

    private SmallPad() {}

    /** @param middleX in the east, straight ahead of the door */
    static void addTo(StationCanvas canvas, int middleX) {
        addTo(canvas, middleX, 0);
    }

    public static void addTo(StationCanvas canvas, int middleX, int middleZ) {
        for (int x = -RADIUS; x <= RADIUS; x++) {
            for (int z = -RADIUS; z <= RADIUS; z++) {
                if (x * x + z * z <= RADIUS * RADIUS) canvas.set(middleX + x, 0, middleZ + z, paint(x, z));
            }
        }
    }

    /** An H in a ring of lamps and yellow. */
    private static String paint(int x, int z) {
        double distance = Math.sqrt(x * x + z * z);
        if (distance > RADIUS - 1) return isLamp(x, z) ? StationCanvas.LAMP : "yellow_concrete";
        if (x == 0 && z == 0) return StationCanvas.LAMP;
        boolean isLetter = Math.abs(x) <= LETTER && Math.abs(z) == LETTER || x == 0 && Math.abs(z) < LETTER;
        return isLetter ? MARK : GROUND;
    }

    /** Eight of them, evenly around. */
    private static boolean isLamp(int x, int z) {
        return x == 0 || z == 0 || Math.abs(x) == Math.abs(z);
    }
}
