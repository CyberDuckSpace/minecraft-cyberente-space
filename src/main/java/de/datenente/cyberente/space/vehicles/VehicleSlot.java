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

/**
 * The places of the hotbar for a Bedrock driver, the same in every vehicle. Bedrock tells nobody about a click into the air
 * with an empty hand, but always about another place: there a tap on a place uses the tool at once, and the driver goes
 * back, so that they can tap the same place again. In vehicles that need the hotbar they stay on the first one.
 */
enum VehicleSlot {
    /** The driver of a vehicle that needs the hotbar rests here. */
    REST,
    /** The beam of the UFO or the rockets of the fighter. */
    BEAM,
    /** The weapon, the boxes or the hold: whatever this vehicle has. */
    MAIN,
    ANIMALS,
    HORN,
    /** Bedrock has no key for it. */
    MENU,
    NONE;

    /** @param slot counted from 0 */
    static VehicleSlot of(int slot) {
        return slot < NONE.ordinal() ? values()[slot] : NONE;
    }

    /** As players count them. */
    int number() {
        return ordinal() + 1;
    }
}
