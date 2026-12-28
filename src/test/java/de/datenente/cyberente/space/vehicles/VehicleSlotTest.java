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

import java.util.List;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class VehicleSlotTest {

    @Test
    void everyPlaceOfTheHotbarHasItsMeaning() {
        assertEquals(
                List.of(
                        VehicleSlot.REST,
                        VehicleSlot.BEAM,
                        VehicleSlot.MAIN,
                        VehicleSlot.ANIMALS,
                        VehicleSlot.HORN,
                        VehicleSlot.MENU,
                        VehicleSlot.NONE,
                        VehicleSlot.NONE,
                        VehicleSlot.NONE),
                IntStream.range(0, 9).mapToObj(VehicleSlot::of).toList());
    }

    /** The texts name these numbers. */
    @Test
    void playersCountFromOne() {
        assertEquals(2, VehicleSlot.BEAM.number());
        assertEquals(3, VehicleSlot.MAIN.number());
        assertEquals(4, VehicleSlot.ANIMALS.number());
        assertEquals(5, VehicleSlot.HORN.number());
        assertEquals(6, VehicleSlot.MENU.number());
    }
}
