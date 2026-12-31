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
package de.datenente.cyberente.space.tools;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.datenente.cyberente.space.tools.HandMotion.Step;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class HandMotionTest {

    @Test
    void theLaserGunFlashesAndIsReadyBeforeTheNextShot() {
        assertEquals(
                List.of(
                        new Step(2, 1),
                        new Step(4, 1 - 2 / 15f),
                        new Step(6, 1 - 4 / 15f),
                        new Step(10, 1 - 8 / 15f),
                        new Step(15, HandMotion.REST)),
                HandMotion.shot(15));
    }

    /** With and without all levels, and what an admin could write into the file. */
    @ParameterizedTest
    @ValueSource(ints = {1, 2, 3, 5, 10, 12, 20, 50, 200})
    void everyShotEndsAtRest(int pause) {
        List<Step> steps = HandMotion.shot(pause);
        assertTrue(steps.size() <= 5, "too many: " + steps);
        assertEquals(HandMotion.REST, steps.getLast().number());
        for (int i = 1; i < steps.size(); i++) {
            assertTrue(steps.get(i).delay() > steps.get(i - 1).delay(), "order of " + steps);
            assertTrue(steps.get(i).number() < steps.get(i - 1).number(), "numbers of " + steps);
        }
        if (pause > 2) assertEquals(new Step(2, 1), steps.getFirst());
    }
}
