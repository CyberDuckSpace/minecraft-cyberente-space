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
package de.datenente.cyberente.space.vehicles.ship.animals;

import static org.junit.jupiter.api.Assertions.assertEquals;

import de.datenente.cyberente.space.vehicles.ship.animals.RescueBoxes.Action;
import org.junit.jupiter.api.Test;

class RescueBoxesTest {

    @Test
    void theBoxesLoadAndUnload() {
        // In the air above animals, then on the way, then at the station
        assertEquals(Action.LOAD, RescueBoxes.choose(0, true, false, true));
        assertEquals(Action.LOAD, RescueBoxes.choose(3, true, false, false));
        assertEquals(Action.FULL, RescueBoxes.choose(4, true, false, false));
        assertEquals(Action.LAND_FIRST, RescueBoxes.choose(4, false, false, true));
        assertEquals(Action.UNLOAD, RescueBoxes.choose(2, false, true, true));
        assertEquals(Action.UNLOAD, RescueBoxes.choose(2, true, true, true), "others already wait at the station");
        // On the ground where they got in
        assertEquals(Action.LOAD, RescueBoxes.choose(2, true, true, false));
        assertEquals(Action.UNLOAD, RescueBoxes.choose(2, false, true, false));
        assertEquals(Action.UNLOAD, RescueBoxes.choose(4, true, true, false));
        assertEquals(Action.NOBODY, RescueBoxes.choose(0, false, true, true));
    }
}
