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
package de.datenente.cyberente.space.suit;

import de.datenente.cyberente.space.suit.improvements.Improvement;
import de.datenente.cyberente.space.upgrades.Price;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.BooleanSupplier;

/**
 * How strong suits are. While the combat suits are off every material is as strong as netherite and there are no
 * improvements, as before.
 *
 * @param grades of all materials, for combat suits
 * @param improvements all of them
 * @param combat whether the combat suits are on
 */
public record SuitRules(Map<SuitMaterial, Grade> grades, Map<Improvement, Track> improvements, BooleanSupplier combat) {

    private static final double PERCENT = 100;

    /** More than that would make somebody immune. */
    private static final double MAX_LASER_PROTECTION = 0.8;

    public SuitRules {
        grades = Map.copyOf(grades);
        improvements = Map.copyOf(improvements);
    }

    /**
     * What a material is worth.
     *
     * @param effectPercent how strong modules and improvements work in it
     * @param slots for modules
     * @param maxLevel of improvements
     */
    public record Grade(int effectPercent, int slots, int maxLevel) {}

    /**
     * How an improvement goes on.
     *
     * @param values what each level brings in netherite, all levels up to it together, see {@link Improvement}
     * @param prices of the levels that are offered; there can be fewer than values, since a suit keeps what it has
     */
    public record Track(List<Double> values, List<Price> prices) {
        public Track {
            values = List.copyOf(values);
            prices = List.copyOf(prices.subList(0, Math.min(prices.size(), values.size())));
        }

        /** Above the last level it does not get stronger. */
        double value(int level) {
            int last = Math.min(level, this.values.size());
            return last <= 0 ? 0 : this.values.get(last - 1);
        }
    }

    public boolean isCombat() {
        return this.combat.getAsBoolean();
    }

    /** How many modules a part has room for. Those that are in it already stay, also if there are more. */
    public int slots(SuitMaterial material) {
        return isCombat() ? this.grades.get(material).slots() : material.slots();
    }

    /** The share of the full effect modules and improvements have. */
    public double effect(SuitMaterial material) {
        return isCombat() ? this.grades.get(material).effectPercent() / PERCENT : 1;
    }

    /** How far improvements go in this material. Who has more already keeps it. */
    public int maxLevel(SuitMaterial material) {
        return this.grades.get(material).maxLevel();
    }

    /** The next better material that improvements can have this level in. */
    public Optional<SuitMaterial> betterFor(SuitMaterial material, int level) {
        return Arrays.stream(SuitMaterial.values())
                .filter(better -> better.compareTo(material) > 0 && maxLevel(better) >= level)
                .findFirst();
    }

    /** What an improvement brings in this material, in its own unit; nothing while the combat suits are off. */
    public double value(Improvement improvement, SuitMaterial material, int level) {
        return isCombat() ? this.improvements.get(improvement).value(level) * effect(material) : 0;
    }

    /**
     * What is left of the damage of a laser.
     *
     * @param percent of all parts together
     */
    public static double laserShare(double percent) {
        return 1 - Math.clamp(percent / PERCENT, 0, MAX_LASER_PROTECTION);
    }
}
