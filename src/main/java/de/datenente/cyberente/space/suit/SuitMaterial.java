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

import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.jspecify.annotations.Nullable;

/**
 * The armor a space suit is made from, the weakest first. It keeps the protection of the armor; better armor has room for more
 * modules and makes them stronger, see {@link SuitRules}.
 */
public enum SuitMaterial {
    LEATHER("LEATHER", 1, "suit.material.leather"),
    CHAIN("CHAINMAIL", 1, "suit.material.chain"),
    COPPER("COPPER", 1, "suit.material.copper"),
    IRON("IRON", 1, "suit.material.iron"),
    DIAMOND("DIAMOND", 2, "suit.material.diamond"),
    /** The only one up to 0.2.10, its names are those from before. */
    NETHERITE("NETHERITE", 3, "suit.material.netherite");

    /** How the game calls the armor. */
    private final String armor;

    private final int slots;
    private final String nameKey;

    SuitMaterial(String armor, int slots, String nameKey) {
        this.armor = armor;
        this.slots = slots;
        this.nameKey = nameKey;
    }

    /** How many modules a part can have while there are no combat suits; else {@link SuitRules#slots} knows. */
    int slots() {
        return this.slots;
    }

    public String nameKey() {
        return this.nameKey;
    }

    /** In {@code suit.json}, also part of the names in the resource pack. */
    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** Whether it came with the combat suits: only then there are any, and the space suit has no look for it. */
    public boolean isCombatOnly() {
        return this == CHAIN || this == COPPER;
    }

    Material armor(SuitPiece piece) {
        return this == NETHERITE ? piece.armor() : Material.valueOf(this.armor + "_" + piece.name());
    }

    /** The word for {@code /give cyberente:<id>}, also the name of the recipe and, without a backpack, of the model. */
    public String id(SuitPiece piece) {
        String part = piece.name().toLowerCase(Locale.ROOT);
        return this == NETHERITE ? piece.id() : "suit_" + id() + "_" + part;
    }

    /** The armor texture in the resource pack. */
    NamespacedKey worn(boolean hasBackpack) {
        String name = this == NETHERITE ? "suit" : "suit_" + id();
        return SuitPiece.key(name, hasBackpack);
    }

    /** The armor texture of the combat suit. */
    NamespacedKey combatWorn(boolean hasBackpack) {
        return SuitPiece.key("combat_" + id(), hasBackpack);
    }

    /** The model of a part of the combat suit. */
    NamespacedKey combatModel(SuitPiece piece, boolean hasBackpack) {
        return SuitPiece.key("combat_" + id() + "_" + piece.name().toLowerCase(Locale.ROOT), hasBackpack);
    }

    /** What this part of a suit is made from. */
    static Optional<SuitMaterial> of(SuitPiece piece, @Nullable Material type) {
        return Arrays.stream(values())
                .filter(material -> material.armor(piece) == type)
                .findFirst();
    }
}
