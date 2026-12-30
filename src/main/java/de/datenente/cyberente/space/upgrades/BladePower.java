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
package de.datenente.cyberente.space.upgrades;

/**
 * What the levels of the energy blade bring. Its usual damage is in {@code combat.json}.
 *
 * @param moreDamage than that, with each hit; two are one heart
 */
public record BladePower(double moreDamage) {

    private static final Figure MORE_DAMAGE =
            Figure.decimal("moreDamage", 0, 20).shownTimes(1 / 2.0);

    public static final Device DEVICE = new Device(
            "energy_blade",
            "combat.energy-blade.name",
            new DeviceValue(ValueKind.HIT, DeviceValue.MAX_LEVEL, MORE_DAMAGE));

    public static BladePower of(Strength strength) {
        return new BladePower(strength.number(MORE_DAMAGE));
    }
}
