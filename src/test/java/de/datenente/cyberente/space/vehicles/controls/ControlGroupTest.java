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
package de.datenente.cyberente.space.vehicles.controls;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ControlGroupTest {

    private static final Set<VehicleAction> UFO = EnumSet.of(
            VehicleAction.BEAM,
            VehicleAction.FLASH,
            VehicleAction.LET_DOWN,
            VehicleAction.HORN,
            VehicleAction.FLY,
            VehicleAction.MENU);

    /** Bedrock has one slot less, and the flash of the left button is in there as well. */
    @Test
    void whoeverHangsInTheBeamTakesThePlaceOfTheHorn() {
        List<VehicleAction> before = ControlGroup.SHIP.usual().slots(UFO::contains);
        assertEquals(VehicleAction.HORN, before.get(2));

        Set<VehicleAction> holding = EnumSet.copyOf(UFO);
        holding.addAll(List.of(VehicleAction.BEAM_UP, VehicleAction.BEAM_DOWN));
        List<VehicleAction> slots = ControlGroup.SHIP.usual().slots(holding::contains);
        assertEquals(List.of(VehicleAction.BEAM_UP, VehicleAction.BEAM_DOWN), slots.subList(2, 4));
        assertTrue(slots.contains(VehicleAction.MENU));
        assertTrue(slots.size() + 1 <= VehicleBar.SLOTS - 1, "too many for Bedrock: " + slots);
    }
}
