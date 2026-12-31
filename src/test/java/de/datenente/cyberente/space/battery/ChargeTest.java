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
package de.datenente.cyberente.space.battery;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ChargeTest {

    @Test
    void neitherValueLeavesItsRange() {
        Charge charge = new Charge(98, 1);
        assertEquals(new Charge(100, 1), charge.drainedBy(5));
        assertEquals(new Charge(0, 1), charge.drainedBy(-200));
        assertEquals(new Charge(98, 0), charge.wornBy(-3));
        assertEquals(2, charge.left());
    }

    @Test
    void theLastPercentStillWorks() {
        assertFalse(new Charge(99, 99).isEmpty() || new Charge(99, 99).isWornOut());
        assertTrue(new Charge(100, 0).isEmpty());
        assertTrue(new Charge(0, 100).isWornOut());
    }

    @Test
    void durabilityIsWornOutAtItsLastPoint() {
        assertEquals(0, Durability.percent(0, 249));
        assertEquals(1, Durability.percent(1, 249), "a scratch shows");
        assertEquals(99, Durability.percent(248, 249), "it still works");
        assertEquals(100, Durability.percent(249, 249));
        assertEquals(100, Durability.percent(250, 249));
        assertEquals(100, Durability.percent(0, 0));
    }
}
