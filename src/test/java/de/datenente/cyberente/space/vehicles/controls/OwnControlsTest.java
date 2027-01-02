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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class OwnControlsTest {

    private static List<VehicleAction> on(OwnControls controls, ControlGroup group, VehicleInput input) {
        return controls.of(group, false).actions().getOrDefault(input, List.of());
    }

    @Test
    void aChangeOnlyCountsForTheseVehicles() {
        OwnControls own = OwnControls.USUAL.with(ControlGroup.CAR, VehicleInput.JUMP, VehicleAction.MENU);
        assertEquals(List.of(VehicleAction.MENU), on(own, ControlGroup.CAR, VehicleInput.JUMP));
        assertEquals(ControlGroup.BOAT.usual(), own.of(ControlGroup.BOAT, false));
        assertEquals(List.of(VehicleAction.MENU), on(own, ControlGroup.CAR, VehicleInput.SWAP_HANDS));
    }

    @Test
    void resettingBringsTheUsualOnesBack() {
        OwnControls own = OwnControls.USUAL.with(ControlGroup.SHIP, VehicleInput.SLOT_1, null);
        assertFalse(own.isUsual(ControlGroup.SHIP));
        assertEquals(OwnControls.USUAL, own.reset(ControlGroup.SHIP));
    }

    @Test
    void itIsTheSameAfterSaving() {
        OwnControls own = OwnControls.read("one-item")
                .with(ControlGroup.CAR, VehicleInput.JUMP, VehicleAction.NEXT)
                .with(ControlGroup.SHIP, VehicleInput.SLOT_2, null);
        assertEquals("one-item;CAR.JUMP=NEXT;SHIP.SLOT_2=", own.write());
        assertEquals(own, OwnControls.read(own.write()));
        assertEquals("CAR.JUMP=NEXT;SHIP.SLOT_2=", own.withoutOneItem().write());
        assertEquals(OwnControls.USUAL, OwnControls.read(""));
    }

    @Test
    void theLongestOnesFitIntoTheDatabase() {
        OwnControls own = OwnControls.read("one-item");
        for (ControlGroup group : ControlGroup.values()) {
            for (VehicleInput input : VehicleInput.values()) own = own.with(group, input, VehicleAction.LET_DOWN);
        }
        assertTrue(own.write().length() < 2000);
    }

    @Test
    void whatThisVersionDoesNotKnowIsLeftOut() {
        String text = "TRAIN.JUMP=HORN;CAR.SLOT_9=HORN;CAR.JUMP=WINGS;x;CAR.LEFT_CLICK=HORN";
        assertEquals("CAR.LEFT_CLICK=HORN", OwnControls.read(text).write());
    }

    @Test
    void withOneItemTheBarOnlyHasTheMenu() {
        OwnControls own = OwnControls.USUAL;
        for (ControlGroup group : ControlGroup.values()) {
            assertEquals(List.of(VehicleAction.MENU), own.of(group, true).slots(action -> true));
        }
        assertEquals(List.of(VehicleAction.BITE, VehicleAction.HORN), on(own, ControlGroup.CAR, VehicleInput.JUMP));
    }

    // region Menu
    private static List<VehicleInput> inputs(ControlGroup group, boolean oneItem, boolean bedrock) {
        return ControlMenu.inputs(group, group.usual(), oneItem, bedrock);
    }

    @Test
    void theMenuShowsTheKeysAndOneMoreSlot() {
        assertEquals(
                List.of(
                        VehicleInput.JUMP,
                        VehicleInput.SWAP_HANDS,
                        VehicleInput.LEFT_CLICK,
                        VehicleInput.RIGHT_CLICK,
                        VehicleInput.SLOT_1,
                        VehicleInput.SLOT_2,
                        VehicleInput.SLOT_3,
                        VehicleInput.SLOT_4),
                inputs(ControlGroup.CAR, false, false));
    }

    @Test
    void itLeavesOutWhatTheDriverCannotPress() {
        assertEquals(List.of(VehicleInput.JUMP, VehicleInput.LEFT_CLICK), inputs(ControlGroup.BOAT, true, true));
        assertFalse(inputs(ControlGroup.SHIP, false, false).contains(VehicleInput.JUMP));
    }
    // endregion
}
