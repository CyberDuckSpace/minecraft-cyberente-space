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

import de.datenente.cyberente.space.vehicles.ship.flight.ShipFlight.Controls;

/**
 * The keys that were down when the autopilot took over. They do not end what it does, as whoever confirms the landing often still
 * flies: only another key does, or one of them pressed again.
 */
public final class HeldKeys {

    private Controls held = Controls.NONE;

    /** @param now the keys that are down while the autopilot takes over */
    public void hold(Controls now) {
        this.held = now;
    }

    /** From now on every key counts. */
    public void forget() {
        this.held = Controls.NONE;
    }

    /** Every tick. @return whether the pilot has pressed a key since then */
    public boolean isPressed(Controls now) {
        this.held = this.held.and(now);
        return !this.held.equals(now);
    }
}
