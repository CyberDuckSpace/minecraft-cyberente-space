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

import org.bukkit.entity.Player;

/**
 * The horn of a {@link Ship}: the space bar already climbs, so the pilot turns the mouse wheel or presses a number key.
 * On the region of the ship.
 */
final class ShipHorn {

    /** Who gets in while turning the wheel does not sound it (ticks). */
    static final int BOARDING_PAUSE = 10;

    private final Ship ship;
    private final Horn horn;

    /** When the pilot got in. */
    private int since;

    ShipHorn(Ship ship) {
        this.ship = ship;
        this.horn = new Horn(ship.services().hornSpeaker());
    }

    /** The pilot has just got in. */
    void takeOver() {
        this.since = this.ship.ticks();
    }

    void press(Player pilot) {
        if (this.ship.ticks() - this.since < BOARDING_PAUSE) return;
        this.horn.press(this.ship.services().horns().apply(pilot));
    }

    void tick() {
        this.horn.tick(this.ship.seat());
    }
}
