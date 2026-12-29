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
package de.datenente.cyberente.space.upgrades;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class LevelsTest {

    private static final DeviceValue DAMAGE = GunPower.DEVICE.values().get(0);
    private static final DeviceValue RANGE = GunPower.DEVICE.values().get(1);
    private static final DeviceValue PAUSE = GunPower.DEVICE.values().get(2);

    @Test
    void theyAreReadAsTheyWereWritten() {
        Levels levels = Levels.NONE.with(RANGE, 2).with(DAMAGE, 3);
        assertEquals("damage=3,range=2", levels.text());
        assertEquals(levels, Levels.read(0, levels.text()));
        assertEquals(Levels.NONE, Levels.read(0, ""));
        assertTrue(Levels.NONE.isNone());
        assertFalse(Levels.single(1).isNone());
    }

    @Test
    void aSingleLevelIsForAllValues() {
        for (int level = 1; level <= 3; level++) {
            for (DeviceValue value : GunPower.DEVICE.values())
                assertEquals(level, Levels.single(level).of(value));
        }
        assertEquals(5, Levels.single(7).of(PAUSE), "it has no more");
        Levels better = Levels.single(2).with(DAMAGE, 3);
        assertEquals(3, better.of(DAMAGE));
        assertEquals(2, better.of(RANGE));
    }

    @Test
    void nothingGetsWorse() {
        Levels levels = Levels.single(2).with(DAMAGE, 5);
        assertEquals(levels, levels.with(DAMAGE, 4));
        assertEquals(2, levels.with(RANGE, 1).of(RANGE));
        assertEquals(5, levels.withAll(3).of(DAMAGE));
        assertEquals(3, levels.withAll(3).of(RANGE));
        assertEquals(levels, levels.withAll(1));
    }

    /** Of a later version, or broken. */
    @Test
    void whatNobodyKnowsStays() {
        Levels levels = Levels.read(1, "luck=4,range=1,what?,damage=lots");
        assertEquals(1, levels.of(DAMAGE));
        assertEquals(
                "damage=2,luck=4,range=1,what?,damage=lots",
                levels.with(DAMAGE, 2).text());
    }
}
