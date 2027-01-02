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
package de.datenente.cyberente.space.defense;

import java.util.function.BooleanSupplier;

/**
 * How long a laser of a player shoots. The stations have power of their own.
 *
 * @param enabled while batteries are off each laser shoots without end
 * @param shots with a full one
 * @param cellPercent how much an energy cell charges
 */
public record LaserBattery(BooleanSupplier enabled, int shots, int cellPercent) {

    private static final int FULL = 100;

    boolean isOn() {
        return this.enabled.getAsBoolean();
    }

    boolean isEmpty(LaserData laser) {
        return isOn() && laser.shots() >= this.shots;
    }

    /** What is left, in percent; only an empty one has 0. */
    int percent(LaserData laser) {
        int left = Math.max(0, this.shots - laser.shots());
        return Math.ceilDiv(left * FULL, this.shots);
    }

    LaserData used(LaserData laser) {
        return isOn() ? laser.withShots(laser.shots() + 1) : laser;
    }

    LaserData charged(LaserData laser) {
        return laser.withShots(Math.min(laser.shots(), this.shots) - Math.ceilDiv(this.shots * this.cellPercent, FULL));
    }
}
