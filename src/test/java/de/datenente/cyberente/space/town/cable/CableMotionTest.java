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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class CableMotionTest {

    private static final double EXACT = 1e-9;

    @ParameterizedTest
    @EnumSource(CableStation.class)
    void itGoesFromDockToDock(CableStation from) {
        assertEquals(from.dock(), CableMotion.place(from, 0), EXACT);
        assertEquals(from.other().dock(), CableMotion.place(from, CableMotion.TICKS), EXACT);
        assertEquals(from.other().dock(), CableMotion.place(from, CableMotion.TICKS + 5), EXACT);
    }

    @Test
    void halfOfTheTimeIsHalfOfTheWay() {
        assertEquals(0.5, CableMotion.share(CableMotion.TICKS / 2), EXACT);
    }

    /** Nobody is jolted: neither by the speed nor by a change of it. */
    @Test
    void itIsSmooth() {
        double speedBefore = 0;
        for (int tick = 1; tick <= CableMotion.TICKS; tick++) {
            double speed = CableMotion.place(CableStation.WEST, tick) - CableMotion.place(CableStation.WEST, tick - 1);
            assertTrue(speed > 0 && speed < 0.2, tick + ": " + speed);
            assertTrue(Math.abs(speed - speedBefore) < 0.01, tick + ": " + speed + " after " + speedBefore);
            speedBefore = speed;
        }
    }
}
