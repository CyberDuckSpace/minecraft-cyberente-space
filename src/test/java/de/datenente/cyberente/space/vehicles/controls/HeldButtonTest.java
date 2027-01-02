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

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class HeldButtonTest {

    /** The button is held down: the client clicks again every four ticks. */
    @Test
    void aHeldButtonIsNoTap() {
        HeldButton button = new HeldButton();
        assertTrue(button.press(100));
        assertFalse(button.isHeld(100), "could still be a tap");
        for (int tick = 101; tick <= 160; tick++) {
            if (tick % 4 == 0) assertFalse(button.press(tick));
            assertFalse(button.wasTapped(tick));
            if (tick >= 104) assertTrue(button.isHeld(tick));
        }
        assertFalse(button.isHeld(160 + HeldButton.PAUSE), "let go");
        assertFalse(button.wasTapped(160 + HeldButton.PAUSE));
    }

    @Test
    void aTapIsReportedOnce() {
        HeldButton button = new HeldButton();
        // One click can arrive for both hands, also a tick later
        button.press(100);
        button.press(100);
        button.press(101);
        for (int tick = 100; tick < 101 + HeldButton.PAUSE; tick++) {
            assertFalse(button.isHeld(tick));
            assertFalse(button.wasTapped(tick));
        }
        assertTrue(button.wasTapped(101 + HeldButton.PAUSE));
        assertFalse(button.wasTapped(102 + HeldButton.PAUSE));

        button.press(200);
        button.reset();
        assertFalse(button.wasTapped(220), "a trip has begun");
    }

    @Test
    void aHeldButtonIsOneClick() {
        HeldButton button = new HeldButton();
        assertTrue(button.press(0));
        for (int tick = 4; tick < 60; tick += 4) assertFalse(button.press(tick));
        assertTrue(button.press(70));
    }
}
