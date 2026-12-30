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
 * How strong a mining tool is.
 *
 * @param speed how fast it mines, 1 = as usual
 * @param reach how far away the laser mines (blocks); the drill mines as far as the hand reaches
 * @param blocks at once: 1, 5 for a cross or 9 for 3x3
 * @param luck like the enchantment
 */
public record MiningPower(double speed, double reach, int blocks, int luck) {

    private static final double PERCENT = 100;

    private static final Figure SPEED = Figure.whole("speedPercent", 100, 400);
    private static final Figure REACH = Figure.decimal("reach", 8, 32);
    private static final Figure BLOCKS = Figure.whole("blocks", 1, 9);
    private static final Figure LUCK = Figure.whole("luck", 0, 3);

    private static final DeviceValue FASTER = new DeviceValue(ValueKind.SPEED, DeviceValue.USUAL_LEVELS, SPEED);
    private static final DeviceValue LARGER = new DeviceValue(ValueKind.AREA, 2, BLOCKS);
    private static final DeviceValue LUCKIER = new DeviceValue(ValueKind.LUCK, 3, LUCK);

    public static final Device DRILL = new Device("mining_drill", "mining.drill.name", FASTER, LARGER, LUCKIER);

    public static final Device LASER = new Device(
            "mining_laser",
            "mining.laser.name",
            FASTER,
            new DeviceValue(ValueKind.RANGE, DeviceValue.USUAL_LEVELS, REACH),
            LARGER,
            LUCKIER);

    public static final MiningPower USUAL = of(Strength.USUAL);

    public static MiningPower of(Strength strength) {
        return new MiningPower(
                strength.number(SPEED) / PERCENT, strength.number(REACH), strength.whole(BLOCKS), strength.whole(LUCK));
    }
}
