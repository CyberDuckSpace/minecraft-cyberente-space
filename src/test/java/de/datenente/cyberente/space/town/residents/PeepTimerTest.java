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
package de.datenente.cyberente.space.town.residents;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;
import org.junit.jupiter.api.Test;

class PeepTimerTest {

    @Test
    void aRowPeepsRarelyAndNotInABeat() {
        PeepTimer timer = new PeepTimer(new Random(7));
        int silence = 0;
        int shortest = Integer.MAX_VALUE;
        int longest = 0;
        for (int peeps = 0; peeps < 200; ) {
            silence += DuckWalk.STEP_TICKS;
            if (!timer.isTime()) continue;
            peeps++;
            shortest = Math.min(shortest, silence);
            longest = Math.max(longest, silence);
            silence = 0;
        }
        assertTrue(shortest >= PeepTimer.MIN_SILENCE, "after " + shortest);
        assertTrue(longest <= PeepTimer.MAX_SILENCE, "after " + longest);
        assertTrue(longest > 2 * shortest, "like a clock");
    }
}
