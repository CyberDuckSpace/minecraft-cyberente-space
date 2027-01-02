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
package de.datenente.cyberente.space.suit.effects;

import de.datenente.cyberente.space.SpaceKeys;
import de.datenente.cyberente.space.suit.improvements.Improvement;
import de.datenente.cyberente.space.suit.modules.SuitModule;
import java.util.List;
import java.util.function.DoubleUnaryOperator;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.attribute.AttributeModifier.Operation;
import org.bukkit.entity.Player;

/**
 * Modules and improvements that only change what a player can do anyway. The game does the rest, on Java and Bedrock. The changes are not in
 * the item and not saved on the player: without this plugin or with the modules switched off there are none.
 */
final class AttributeModules {

    /**
     * @param module that changes it
     * @param amounts for each level
     */
    record Change(SuitModule module, Attribute attribute, Operation operation, List<Double> amounts) {

        /** 0 if the module does not work. */
        double amount(Worn worn) {
            int level = worn.level(this.module);
            if (level == 0) return 0;
            // Room for less than one point would be a shield that never shows
            if (this.module == SuitModule.SHIELD) return Shield.points(worn);
            return worn.scaled(this.module, this.amounts.get(level - 1));
        }
    }

    /** @param amount out of the value of all parts, which is in percent for most of them */
    record Gain(Improvement improvement, Attribute attribute, Operation operation, DoubleUnaryOperator amount) {

        /** @param share of the value */
        Gain(Improvement improvement, Attribute attribute, Operation operation, double share) {
            this(improvement, attribute, operation, value -> value * share);
        }

        double amount(Worn worn) {
            return this.amount.applyAsDouble(worn.value(this.improvement));
        }
    }

    static final List<Change> CHANGES = List.of(
            // Each point is one more breath the player does not lose: 2, 4 and 8 times as long
            new Change(SuitModule.AIR, Attribute.OXYGEN_BONUS, Operation.ADD_NUMBER, List.of(1.0, 3.0, 7.0)),
            // As shares, like the bonus of the suit itself
            new Change(SuitModule.SPEED, Attribute.MOVEMENT_SPEED, Operation.ADD_SCALAR, List.of(0.1, 0.2, 0.3)),
            new Change(SuitModule.MINING, Attribute.BLOCK_BREAK_SPEED, Operation.ADD_SCALAR, List.of(0.15, 0.3, 0.5)),
            // Like the enchantment Depth Strider. Bedrock does not know it, see Swimming
            new Change(
                    SuitModule.SWIMMING,
                    Attribute.WATER_MOVEMENT_EFFICIENCY,
                    Operation.ADD_NUMBER,
                    List.of(1 / 3.0, 2 / 3.0, 1.0)),
            // About 2, 2.8 and 3.6 instead of 1.25 blocks; the longer way down does not hurt
            new Change(SuitModule.JUMP_JETS, Attribute.JUMP_STRENGTH, Operation.ADD_NUMBER, List.of(0.12, 0.22, 0.32)),
            new Change(
                    SuitModule.JUMP_JETS, Attribute.SAFE_FALL_DISTANCE, Operation.ADD_NUMBER, List.of(1.0, 2.0, 3.0)),
            new Change(
                    SuitModule.SOFT_LANDING,
                    Attribute.FALL_DAMAGE_MULTIPLIER,
                    Operation.MULTIPLY_SCALAR_1,
                    List.of(-0.5, -0.8, -1.0)),
            // Room for the hearts of the shield, see Shield
            new Change(SuitModule.SHIELD, Attribute.MAX_ABSORPTION, Operation.ADD_NUMBER, Shield.POINTS));

    /** Protection against lasers is no attribute, see {@link SuitEffects#laserShare}. */
    static final List<Gain> GAINS = List.of(
            new Gain(Improvement.PROTECTION, Attribute.ARMOR, Operation.ADD_NUMBER, ArmorPoints::armor),
            new Gain(Improvement.PROTECTION, Attribute.ARMOR_TOUGHNESS, Operation.ADD_NUMBER, ArmorPoints::toughness),
            new Gain(Improvement.STEADINESS, Attribute.KNOCKBACK_RESISTANCE, Operation.ADD_NUMBER, 0.01),
            new Gain(Improvement.SPEED, Attribute.MOVEMENT_SPEED, Operation.ADD_SCALAR, 0.01),
            new Gain(Improvement.JUMP, Attribute.JUMP_STRENGTH, Operation.ADD_SCALAR, 0.01));

    private AttributeModules() {}

    static void apply(Player player, Worn worn) {
        for (Change change : CHANGES) {
            NamespacedKey key = SpaceKeys.of("suit_module_" + change.module().id());
            set(player, change.attribute(), key, change.amount(worn), change.operation());
        }
        for (Gain gain : GAINS) {
            NamespacedKey key =
                    SpaceKeys.of("suit_improvement_" + gain.improvement().id());
            set(player, gain.attribute(), key, gain.amount(worn), gain.operation());
        }
    }

    /** @param amount 0 for no change */
    private static void set(Player player, Attribute type, NamespacedKey key, double amount, Operation operation) {
        AttributeInstance attribute = player.getAttribute(type);
        if (attribute == null) return;
        AttributeModifier present = attribute.getModifier(key);
        if (present == null ? amount == 0 : present.getAmount() == amount) return;
        if (present != null) attribute.removeModifier(key);
        if (amount != 0) attribute.addTransientModifier(new AttributeModifier(key, amount, operation));
    }
}
