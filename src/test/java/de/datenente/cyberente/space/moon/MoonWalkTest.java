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
package de.datenente.cyberente.space.moon;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;
import java.util.UUID;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class MoonWalkTest {

    @Test
    void theCowLooksAgainstTheWayItMoves() {
        // Yaw 0 looks south (+z), 90 west (-x)
        assertEquals(180f, Math.abs(MoonWalk.yawAgainst(0, 1)));
        assertEquals(0f, MoonWalk.yawAgainst(0, -1));
        assertEquals(90f, MoonWalk.yawAgainst(1, 0));
        assertEquals(-90f, MoonWalk.yawAgainst(-1, 0));
    }

    @Test
    void onlySomeCowsDance() {
        Random random = new Random(1);
        long dancers = IntStream.range(0, 1000)
                .filter(cow -> MoonWalk.isDancer(new UUID(random.nextLong(), random.nextLong())))
                .count();
        assertTrue(dancers > 180 && dancers < 320, dancers + " of 1000");
    }
}
