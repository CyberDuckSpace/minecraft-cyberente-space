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

import java.util.List;
import org.bukkit.Material;

/** Vehicles that are controlled the same way. */
enum ControlGroup {
    CAR(
            "controls.group.car",
            Material.MINECART,
            VehicleInput.KEYS,
            List.of(
                    VehicleAction.HORN,
                    VehicleAction.BITE,
                    VehicleAction.LASER,
                    VehicleAction.ROCKET,
                    VehicleAction.WAY,
                    VehicleAction.MENU,
                    VehicleAction.NEXT),
            // As in the fighter: laser on the left, rockets on the right button
            groundLayout()
                    .with(VehicleInput.LEFT_CLICK, VehicleAction.LASER)
                    .with(VehicleInput.SLOT_1, VehicleAction.ROCKET, VehicleAction.HORN)),
    BOAT(
            "controls.group.boat",
            Material.OAK_BOAT,
            VehicleInput.KEYS,
            List.of(VehicleAction.HORN, VehicleAction.WAY, VehicleAction.MENU, VehicleAction.NEXT),
            groundLayout()),
    /** The jump key flies up. */
    SHIP(
            "controls.group.ship",
            Material.FIREWORK_ROCKET,
            List.of(VehicleInput.SWAP_HANDS, VehicleInput.LEFT_CLICK, VehicleInput.RIGHT_CLICK),
            List.of(
                    VehicleAction.BEAM,
                    VehicleAction.FLASH,
                    VehicleAction.LASER,
                    VehicleAction.ROCKET,
                    VehicleAction.BOXES,
                    VehicleAction.LET_DOWN,
                    VehicleAction.BEAM_UP,
                    VehicleAction.BEAM_DOWN,
                    VehicleAction.HOLD,
                    VehicleAction.HORN,
                    VehicleAction.FLY,
                    VehicleAction.MENU,
                    VehicleAction.NEXT),
            ControlLayout.EMPTY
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
                    .with(VehicleInput.SLOT_5, VehicleAction.MENU)
                    .with(VehicleInput.SLOT_6, VehicleAction.BEAM_UP)
                    .with(VehicleInput.SLOT_7, VehicleAction.BEAM_DOWN)),
    /** Like the ships, but they stay in their world. */
    PLANE(
            "controls.group.plane",
            Material.ELYTRA,
            List.of(VehicleInput.SWAP_HANDS, VehicleInput.LEFT_CLICK, VehicleInput.RIGHT_CLICK),
            List.of(
                    VehicleAction.BEAM,
                    VehicleAction.LASER,
                    VehicleAction.ROCKET,
                    VehicleAction.LET_DOWN,
                    VehicleAction.BEAM_UP,
                    VehicleAction.BEAM_DOWN,
                    VehicleAction.HOLD,
                    VehicleAction.HORN,
                    VehicleAction.WAY,
                    VehicleAction.MENU,
                    VehicleAction.NEXT),
            ControlLayout.EMPTY
                    .with(VehicleInput.SWAP_HANDS, VehicleAction.MENU)
                    .with(VehicleInput.LEFT_CLICK, VehicleAction.LASER)
                    .with(VehicleInput.SLOT_1, VehicleAction.ROCKET, VehicleAction.HOLD)
                    .with(VehicleInput.SLOT_2, VehicleAction.BEAM)
                    .with(VehicleInput.SLOT_3, VehicleAction.LET_DOWN)
                    .with(VehicleInput.SLOT_4, VehicleAction.HORN)
                    .with(VehicleInput.SLOT_5, VehicleAction.WAY)
                    .with(VehicleInput.SLOT_6, VehicleAction.MENU)
                    .with(VehicleInput.SLOT_7, VehicleAction.BEAM_UP)
                    .with(VehicleInput.SLOT_8, VehicleAction.BEAM_DOWN));

    private final String nameKey;
    private final Material icon;
    private final List<VehicleInput> keys;
    private final List<VehicleAction> choices;
    private final ControlLayout usual;

    /**
     * @param keys which ones are free, as the vehicle does not steer with them
     * @param choices what can be on them
     */
    ControlGroup(
            String nameKey, Material icon, List<VehicleInput> keys, List<VehicleAction> choices, ControlLayout usual) {
        this.nameKey = nameKey;
        this.icon = icon;
        this.keys = keys;
        this.choices = choices;
        this.usual = usual;
    }

    private static ControlLayout groundLayout() {
        return ControlLayout.EMPTY
                .with(VehicleInput.JUMP, VehicleAction.BITE, VehicleAction.HORN)
                .with(VehicleInput.SWAP_HANDS, VehicleAction.MENU)
                .with(VehicleInput.SLOT_1, VehicleAction.HORN)
                .with(VehicleInput.SLOT_2, VehicleAction.MENU)
                .with(VehicleInput.SLOT_3, VehicleAction.WAY);
    }

    String nameKey() {
        return this.nameKey;
    }

    Material icon() {
        return this.icon;
    }

    List<VehicleInput> keys() {
        return this.keys;
    }

    List<VehicleAction> choices() {
        return this.choices;
    }

    /** For drivers who have not chosen their own. */
    ControlLayout usual() {
        return this.usual;
    }
}
