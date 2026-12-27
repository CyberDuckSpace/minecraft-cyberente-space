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

/** How much a mob is hurt by the ram. 2 damage = 1 heart. The same values as in the add-ons. */
final class RamDamage {

    /** Damage of the ram that shoots forward. */
    static final double STRIKE = 10;

    /** Blocks per tick, about 14 km/h: slower cars hurt nobody. */
    static final double MIN_SPEED = 0.2;

    /** 54 km/h, the top speed of the battle car. */
    static final double FULL_SPEED = 0.75;

    /** Enough for a zombie (20 health and a little armor). */
    static final double AT_FULL_SPEED = 24;

    private RamDamage() {}

    /** Damage for driving into a mob, 0 when the car is too slow or drives backwards. */
    static double ofImpact(double speed) {
        return speed < MIN_SPEED ? 0 : Math.min(speed / FULL_SPEED, 1) * AT_FULL_SPEED;
    }
}
