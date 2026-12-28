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
package de.datenente.cyberente.space.flags;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class WindDirectionTest {

    /** A year of a server that never stops. */
    static final long LATE = 365L * 24 * 3600 * 20;

    static final long HOUR = 3600 * 20;

    @Test
    void theSameTimeHasTheSameWind() {
        assertEquals(WindDirection.at("world", 123_456), WindDirection.at("world", 123_456));
        assertNotEquals(WindDirection.at("world", 123_456), WindDirection.at("moon", 123_456), 0.01);
    }

    @Test
    void itChangesSlowlyAndNeverJumps() {
        assertTrue(WindDirection.maxSpeed() < Math.toRadians(1));
        double perTick = WindDirection.maxSpeed() / 20;
        for (long start : new long[] {0, LATE}) {
            for (long tick = start; tick < start + HOUR; tick++) {
                double step = WindDirection.at("world", tick + 1) - WindDirection.at("world", tick);
                assertTrue(Math.abs(step) <= perTick + 1e-6, "a step of " + step + " at " + tick);
            }
        }
    }

    @Test
    void itReallyChanges() {
        for (long tick = 0; tick < 10 * HOUR; tick += HOUR / 4) {
            double low = Double.MAX_VALUE;
            double high = -Double.MAX_VALUE;
            for (long minute = 0; minute < 20; minute++) {
                double angle = WindDirection.at("world", tick + minute * 1200);
                low = Math.min(low, angle);
                high = Math.max(high, angle);
            }
            assertTrue(high - low > Math.toRadians(30), "nearly the same for 20 minutes from " + tick);
        }
    }

    @Test
    void itComesFromAllSides() {
        for (String world : new String[] {"world", "moon", "lobby"}) {
            Set<Integer> sides = new HashSet<>();
            for (long tick = 0; tick < 12 * HOUR; tick += 600) {
                sides.add((int) Math.floor((FlagTurn.wrap(WindDirection.at(world, tick)) + Math.PI) / (Math.PI / 4))
                        % 8);
            }
            assertEquals(8, sides.size(), world);
        }
    }
}
