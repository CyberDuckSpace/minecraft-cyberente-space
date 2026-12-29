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

import de.datenente.cyberente.space.suit.SuitItems;
import de.datenente.cyberente.space.suit.SuitMaterial;
import de.datenente.cyberente.space.suit.SuitPiece;
import de.datenente.cyberente.space.suit.SuitRules;
import de.datenente.cyberente.space.suit.improvements.Improvement;
import de.datenente.cyberente.space.suit.modules.ModuleSet.Installed;
import de.datenente.cyberente.space.suit.modules.SuitModule;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * What works for a player right now.
 *
 * @param improvements what they bring, all parts together
 */
public record Worn(Map<SuitModule, Power> modules, Map<Improvement, Double> improvements) {

    /**
     * A module that works.
     *
     * @param effect its share of the full effect, from the material of the part it is in
     */
    public record Power(int level, double effect) {}

    static final Worn NOTHING = new Worn(Map.of(), Map.of());

    /** What the player has on. Modules that are switched off and everything in a worn out suit do not count. */
    static Worn by(Player player, SuitRules rules) {
        Map<SuitModule, Power> modules = new EnumMap<>(SuitModule.class);
        Map<Improvement, Double> improvements = new EnumMap<>(Improvement.class);
        for (SuitPiece piece : SuitPiece.values()) {
            ItemStack item = player.getInventory().getItem(piece.equipmentSlot());
            SuitMaterial material = SuitItems.materialOf(item).orElse(null);
            if (material == null || SuitItems.pieceOf(item) != piece || SuitItems.isWornOut(item)) continue;
            SuitItems.modulesOf(item).modules().forEach((module, installed) -> {
                if (!counts(module, piece, installed)) return;
                modules.put(module, new Power(installed.level(), rules.effect(material)));
            });
            SuitItems.improvementsOf(item).levels().forEach((improvement, level) -> {
                double value = rules.value(improvement, material, level);
                if (value > 0) improvements.merge(improvement, value, Double::sum);
            });
        }
        return modules.isEmpty() && improvements.isEmpty()
                ? NOTHING
                : new Worn(Collections.unmodifiableMap(modules), Collections.unmodifiableMap(improvements));
    }

    private static boolean counts(SuitModule module, SuitPiece piece, Installed installed) {
        return installed.isOn() && module.piece() == piece;
    }

    /** 0 if it does not work. */
    int level(SuitModule module) {
        Power power = this.modules.get(module);
        return power == null ? 0 : power.level();
    }

    /** @param full what the level does in a suit of netherite */
    double scaled(SuitModule module, double full) {
        Power power = this.modules.get(module);
        return power == null ? 0 : full * power.effect();
    }

    /** What an improvement brings, in its own unit. */
    double value(Improvement improvement) {
        return this.improvements.getOrDefault(improvement, 0.0);
    }

    boolean isEmpty() {
        return this.modules.isEmpty() && this.improvements.isEmpty();
    }
}
