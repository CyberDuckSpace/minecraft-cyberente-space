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
package de.datenente.cyberente.space.vehicles.ship.flight;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.datenente.cyberente.space.vehicles.ship.flight.ShipFlight.Controls;
import org.junit.jupiter.api.Test;

class HeldKeysTest {

    private static final Controls FORWARD = new Controls(true, false, false, false, false, false);
    private static final Controls UP = new Controls(false, false, false, false, true, false);
    private static final Controls BOTH = new Controls(true, false, false, false, true, false);

    private final HeldKeys keys = new HeldKeys();

    @Test
    void everyKeyEndsATripThatNobodyConfirmed() {
        assertFalse(this.keys.isPressed(Controls.NONE));
        assertTrue(this.keys.isPressed(FORWARD));
        assertTrue(this.keys.isPressed(FORWARD), "only the first tick counted");
    }

    @Test
    void aKeyThatIsStillDownDoesNotEndTheLanding() {
        this.keys.hold(FORWARD);
        for (int tick = 0; tick < 5; tick++) assertFalse(this.keys.isPressed(FORWARD));
        assertFalse(this.keys.isPressed(Controls.NONE));
    }

    @Test
    void anotherKeyEndsItAndSoDoesTheSameOneAgain() {
        this.keys.hold(FORWARD);
        assertTrue(this.keys.isPressed(BOTH));
        this.keys.hold(FORWARD);
        assertTrue(this.keys.isPressed(UP));
        this.keys.hold(FORWARD);
        assertFalse(this.keys.isPressed(Controls.NONE));
        assertTrue(this.keys.isPressed(FORWARD));
    }

    @Test
    void afterwardsEveryKeyCountsAgain() {
        this.keys.hold(BOTH);
        this.keys.forget();
        assertTrue(this.keys.isPressed(FORWARD));
    }
}
