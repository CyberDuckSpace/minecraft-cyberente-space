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

import java.util.List;
import java.util.stream.Stream;

/** Everything a driver can press that can have an action, see {@link ControlLayout}. */
public enum VehicleInput {
    /** As long as it is down, the action is used every tick. */
    JUMP("controls.input.jump"),
    /** Only Java has it. */
    SWAP_HANDS("controls.input.swap"),
    LEFT_CLICK("controls.input.left"),
    /** Without an action of its own it uses the chosen slot. */
    RIGHT_CLICK("controls.input.right"),
    SLOT_1("controls.input.slot"),
    SLOT_2("controls.input.slot"),
    SLOT_3("controls.input.slot"),
    SLOT_4("controls.input.slot"),
    SLOT_5("controls.input.slot"),
    SLOT_6("controls.input.slot"),
    SLOT_7("controls.input.slot"),
    SLOT_8("controls.input.slot");

    /** The places of the bar from left to right. The ninth slot is always the own item of the driver. */
    static final List<VehicleInput> SLOTS =
            Stream.of(values()).filter(VehicleInput::isSlot).toList();

    static final List<VehicleInput> KEYS =
            Stream.of(values()).filter(input -> !input.isSlot()).toList();

    private final String nameKey;

    VehicleInput(String nameKey) {
        this.nameKey = nameKey;
    }

    /** {0} is the number of a slot. */
    String nameKey() {
        return this.nameKey;
    }

    /** Whether the server hears of it from a Bedrock client with empty hands. */
    boolean isOnBedrock() {
        return this != SWAP_HANDS && this != RIGHT_CLICK;
    }

    boolean isSlot() {
        return ordinal() >= SLOT_1.ordinal();
    }
}
