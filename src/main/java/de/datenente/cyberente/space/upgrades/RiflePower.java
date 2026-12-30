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

/** How strong a heavy laser rifle is: a {@link GunPower} with values of its own. */
public final class RiflePower {

    private static final Figure DAMAGE = Figure.decimal("damage", 14, 30).shownTimes(1 / 2.0);
    private static final Figure RANGE = Figure.decimal("range", 64, 128);
    private static final Figure PAUSE = Figure.whole("pauseTicks", 50, 20).shownTimes(1 / 20.0);
    private static final Figure PIERCE = Figure.whole("moreTargets", 0, 2);

    public static final Device DEVICE = new Device(
            "laser_rifle",
            "guns.rifle.name",
            new DeviceValue(ValueKind.DAMAGE, DeviceValue.MAX_LEVEL, DAMAGE),
            new DeviceValue(ValueKind.RANGE, DeviceValue.USUAL_LEVELS, RANGE),
            new DeviceValue(ValueKind.PAUSE, DeviceValue.USUAL_LEVELS, PAUSE),
            new DeviceValue(ValueKind.PIERCE, 2, PIERCE));

    /** As it is sold. */
    public static final GunPower USUAL = of(Strength.USUAL);

    private RiflePower() {}

    public static GunPower of(Strength strength) {
        return new GunPower(
                strength.number(DAMAGE), strength.number(RANGE), strength.whole(PAUSE), strength.whole(PIERCE));
    }
}
