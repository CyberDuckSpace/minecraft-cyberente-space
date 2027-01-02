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
package de.datenente.cyberente.space.vehicles.weapons;

import org.bukkit.entity.Player;

/** A weapon of an {@link ArmedVehicle} that must not shoot: a cross every time, the reason only now and then. */
final class ShotRefusal {

    /** Until the next try; a held key comes again and again. */
    static final int PAUSE = 10;

    /** Not more often than this the pilot reads why. */
    static final int TELL_PAUSE = 100;

    private final ArmedVehicle vehicle;
    private int lastTold = -TELL_PAUSE;

    ShotRefusal(ArmedVehicle vehicle) {
        this.vehicle = vehicle;
    }

    /** @param key of the message that says why */
    void show(Player pilot, String key) {
        EmptyShot.show(pilot, this.vehicle.guns().scheduler());
        int tick = this.vehicle.ticks();
        if (tick - this.lastTold < TELL_PAUSE) return;
        this.lastTold = tick;
        this.vehicle.guns().messages().send(pilot, key);
    }
}
