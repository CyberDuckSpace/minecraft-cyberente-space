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
package de.datenente.cyberente.space.vehicles;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class ShipToolsTest {

    @Test
    void theFirstSlotsAreTheTools() {
        for (int slot = 0; slot < 3; slot++) assertEquals(slot, ShipTools.choose(1, slot, 3));
    }

    @Test
    void theWheelGoesRoundWithinTheTools() {
        assertEquals(0, ShipTools.choose(2, 3, 3));
        assertEquals(2, ShipTools.choose(0, 8, 3));
    }

    @Test
    void otherSlotsChangeNothing() {
        assertEquals(1, ShipTools.choose(1, 7, 3));
        assertEquals(0, ShipTools.choose(0, 4, 3));
        assertEquals(2, ShipTools.choose(2, 8, 3));
    }

    @Test
    void aShipWithOnlyAHornKeepsIt() {
        for (int slot = 0; slot < 9; slot++) assertEquals(0, ShipTools.choose(0, slot, 1));
    }
}
