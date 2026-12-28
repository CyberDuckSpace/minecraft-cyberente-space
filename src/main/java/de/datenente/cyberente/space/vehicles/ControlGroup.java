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

import java.util.Map;

/** Vehicles that are controlled the same way. */
enum ControlGroup {
    CAR(groundLayout()),
    BOAT(groundLayout()),
    SHIP(new ControlLayout(Map.of())
            .with(VehicleInput.SWAP_HANDS, VehicleAction.MENU)
            .with(VehicleInput.LEFT_CLICK, VehicleAction.LASER, VehicleAction.FLASH)
            .with(
                    VehicleInput.SLOT_1,
                    VehicleAction.BEAM,
                    VehicleAction.ROCKET,
                    VehicleAction.BOXES,
                    VehicleAction.HOLD)
            .with(VehicleInput.SLOT_2, VehicleAction.LET_DOWN)
            .with(VehicleInput.SLOT_3, VehicleAction.HORN)
            .with(VehicleInput.SLOT_4, VehicleAction.FLY)
            .with(VehicleInput.SLOT_5, VehicleAction.MENU));

    private final ControlLayout usual;

    ControlGroup(ControlLayout usual) {
        this.usual = usual;
    }

    private static ControlLayout groundLayout() {
        return new ControlLayout(Map.of())
                .with(VehicleInput.JUMP, VehicleAction.BITE, VehicleAction.HORN)
                .with(VehicleInput.SWAP_HANDS, VehicleAction.MENU)
                .with(VehicleInput.SLOT_1, VehicleAction.HORN)
                .with(VehicleInput.SLOT_2, VehicleAction.MENU);
    }

    /** For drivers who have not chosen their own. */
    ControlLayout usual() {
        return this.usual;
    }
}
