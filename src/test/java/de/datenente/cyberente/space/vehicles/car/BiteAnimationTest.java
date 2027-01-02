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
package de.datenente.cyberente.space.vehicles.car;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.datenente.cyberente.space.vehicles.model.BitePose;
import java.util.List;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

/** The same times as in the addons for Java and Bedrock. */
class BiteAnimationTest {

    @Test
    void itOpensShootsForwardAndSnapsShut() {
        BitePose open = BiteAnimation.at(3);
        assertEquals(1f, open.open());
        assertTrue(open.reach() < 0);
        BitePose shut = BiteAnimation.at(BiteAnimation.BITE_TICK);
        assertEquals(0f, shut.open());
        assertEquals(1f, shut.reach());
    }

    @Test
    void itStartsAndEndsAtRest() {
        for (int tick : new int[] {-1, 0, BiteAnimation.LENGTH_TICKS, 1000}) {
            assertEquals(BitePose.REST, BiteAnimation.at(tick));
        }
    }

    /** The resource pack has a model for each of these numbers (MOUTH_STAGES in scripts/generate_car.py). */
    @Test
    void thePackGetsANumberFromZeroToOne() {
        List<String> signals = IntStream.range(0, BiteAnimation.LENGTH_TICKS)
                .mapToObj(tick ->
                        "%.2f".formatted(BiteAnimation.at(tick).signal()).replace(',', '.'))
                .toList();
        assertEquals(
                List.of(
                        "0.00", "0.05", "0.05", "0.10", "0.20", "1.00", "0.95", "0.95", "1.00", "1.00", "0.86", "0.71",
                        "0.57", "0.43", "0.29", "0.00"),
                signals);
    }
}
