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
import de.datenente.cyberente.space.suit.SuitPiece;
import de.datenente.cyberente.space.suit.modules.ModuleSet.Installed;
import de.datenente.cyberente.space.suit.modules.SuitModule;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/** The modules that work for a player right now, with their level. */
public record Worn(Map<SuitModule, Integer> levels) {

    static final Worn NOTHING = new Worn(Map.of());

    /** What the player has on. Modules that are switched off or in a worn out suit do not count. */
    static Worn by(Player player) {
        Map<SuitModule, Integer> levels = new EnumMap<>(SuitModule.class);
        for (SuitPiece piece : SuitPiece.values()) {
            ItemStack item = player.getInventory().getItem(piece.equipmentSlot());
            if (SuitItems.pieceOf(item) != piece || SuitItems.isWornOut(item)) continue;
            SuitItems.modulesOf(item).modules().forEach((module, installed) -> {
                if (counts(module, piece, installed)) levels.merge(module, installed.level(), Math::max);
            });
        }
        return levels.isEmpty() ? NOTHING : new Worn(Collections.unmodifiableMap(levels));
    }

    private static boolean counts(SuitModule module, SuitPiece piece, Installed installed) {
        return installed.isOn() && module.fits(piece);
    }

    /** 0 if it does not work. */
    int level(SuitModule module) {
        return this.levels.getOrDefault(module, 0);
    }

    boolean isEmpty() {
        return this.levels.isEmpty();
    }
}
