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
import de.datenente.cyberente.space.suit.modules.SuitModule;
import java.util.List;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.attribute.AttributeModifier.Operation;
import org.bukkit.entity.Player;

/**
 * Modules that only change what a player can do anyway. The game does the rest, on Java and Bedrock. The changes are not in
 * the item and not saved on the player: without this plugin or with the modules switched off there are none.
 */
final class AttributeModules {

    /**
     * @param module that changes it
     * @param amounts for each level
     */
    record Change(SuitModule module, Attribute attribute, Operation operation, List<Double> amounts) {

        double amount(int level) {
            return this.amounts.get(level - 1);
        }
    }

    static final List<Change> CHANGES = List.of(
            // Each point is one more breath the player does not lose: 2, 4 and 8 times as long
            new Change(SuitModule.AIR, Attribute.OXYGEN_BONUS, Operation.ADD_NUMBER, List.of(1.0, 3.0, 7.0)),
            // As shares, like the bonus of the suit itself
            new Change(SuitModule.SPEED, Attribute.MOVEMENT_SPEED, Operation.ADD_SCALAR, List.of(0.1, 0.2, 0.3)),
            new Change(SuitModule.MINING, Attribute.BLOCK_BREAK_SPEED, Operation.ADD_SCALAR, List.of(0.15, 0.3, 0.5)),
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

    private AttributeModules() {}

    static void apply(Player player, Worn worn) {
        for (Change change : CHANGES) {
            AttributeInstance attribute = player.getAttribute(change.attribute());
            if (attribute == null) continue;
            NamespacedKey key = SpaceKeys.of("suit_module_" + change.module().id());
            int level = worn.level(change.module());
            AttributeModifier present = attribute.getModifier(key);
            if (level == 0) {
                if (present != null) attribute.removeModifier(key);
                continue;
            }
            double amount = change.amount(level);
            if (present != null && present.getAmount() == amount) continue;
            if (present != null) attribute.removeModifier(key);
            attribute.addTransientModifier(new AttributeModifier(key, amount, change.operation()));
        }
    }
}
