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
 * What the levels bring the tractor beam of a ship.
 *
 * @param reach how far down it reaches (blocks)
 * @param lift how fast it pulls (blocks per tick)
 * @param moreTargets how many more it holds at the same time
 */
public record BeamBoost(double reach, double lift, int moreTargets) {

    private static final double TICKS_PER_SECOND = 20;

    private static final Figure REACH = Figure.decimal("reach", 32, 80);
    private static final Figure LIFT = Figure.decimal("blocksPerSecond", 5, 20);
    private static final Figure MORE_TARGETS = Figure.whole("moreTargets", 0, 24);

    public static final Device DEVICE = new Device(
            "tractor_beam",
            "upgrade.tractor-beam.name",
            new DeviceValue(ValueKind.RANGE, DeviceValue.USUAL_LEVELS, REACH),
            new DeviceValue(ValueKind.LIFT, DeviceValue.USUAL_LEVELS, LIFT),
            new DeviceValue(ValueKind.TARGETS, DeviceValue.USUAL_LEVELS, MORE_TARGETS));

    public static BeamBoost of(Strength strength) {
        return new BeamBoost(
                strength.number(REACH), strength.number(LIFT) / TICKS_PER_SECOND, strength.whole(MORE_TARGETS));
    }
}
