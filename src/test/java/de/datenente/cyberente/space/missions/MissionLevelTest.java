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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class MissionLevelTest {

    @Test
    void theLevelsBeginAtTheirThresholds() {
        assertEquals(new MissionLevel(1, 0, 3), MissionLevel.of(0));
        assertEquals(new MissionLevel(1, 2, 3), MissionLevel.of(2));
        assertEquals(new MissionLevel(2, 3, 7), MissionLevel.of(3));
        assertEquals(new MissionLevel(3, 7, 12), MissionLevel.of(7));
        assertEquals(new MissionLevel(9, 62, 63), MissionLevel.of(62));
        assertFalse(MissionLevel.of(62).isHighest());
    }

    @Test
    void theHighestLevelHasNoNextOne() {
        assertEquals(new MissionLevel(MissionLevel.MAX, 63, 0), MissionLevel.of(63));
        assertEquals(10, MissionLevel.of(10_000).level());
        assertTrue(MissionLevel.of(63).isHighest());
    }
}
