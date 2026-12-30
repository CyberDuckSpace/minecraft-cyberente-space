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
 * How strong a gravity laser is.
 *
 * @param reach how far away it finds something (blocks)
 * @param speed how fast it moves things, 1 = as usual
 * @param size the widest monster it takes (blocks)
 * @param lasers as many usual ones it counts for with heavy objects
 */
public record GravityPower(double reach, double speed, double size, double lasers) {

    private static final double PERCENT = 100;

    private static final Figure REACH = Figure.decimal("reach", 12, 32);
    private static final Figure SPEED = Figure.whole("speedPercent", 100, 200);
    private static final Figure SIZE = Figure.decimal("monsterWidth", 1.5, 3);
    private static final Figure LASERS = Figure.decimal("lasers", 1, 3);

    /** Bundled are three levels of strength: with them it takes all monsters that are not too high, and moves the heaviest freight as fast as it goes. */
    public static final Device DEVICE = new Device(
            "gravity_laser",
            "gravity.item.name",
            new DeviceValue(ValueKind.RANGE, DeviceValue.USUAL_LEVELS, REACH),
            new DeviceValue(ValueKind.SPEED, DeviceValue.USUAL_LEVELS, SPEED),
            new DeviceValue(ValueKind.STRENGTH, 5, SIZE, LASERS));

    public static final GravityPower USUAL = of(Strength.USUAL);

    /** Things can be pushed away up to this part of the reach. */
    private static final double HOLD_SHARE = 2 / 3.0;

    /** Between the reach and where the beam breaks (blocks). */
    private static final double SLACK = 2;

    public static GravityPower of(Strength strength) {
        return new GravityPower(
                strength.number(REACH),
                strength.number(SPEED) / PERCENT,
                strength.number(SIZE),
                strength.number(LASERS));
    }

    /** It can hold something this far away (blocks). */
    public double hold() {
        return this.reach * HOLD_SHARE;
    }

    /** Further away than this the beam breaks (blocks). */
    public double breaking() {
        return this.reach + SLACK;
    }
}
