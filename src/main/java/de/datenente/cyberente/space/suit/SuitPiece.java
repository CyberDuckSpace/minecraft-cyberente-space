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

import de.datenente.cyberente.space.SpaceKeys;
import java.util.Locale;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.EquipmentSlotGroup;

/** The four parts of the space suit; each is made from a piece of armor, see {@link SuitMaterial}. */
public enum SuitPiece {
    HELMET(Material.NETHERITE_HELMET, Material.GLASS, EquipmentSlotGroup.HEAD, "suit.piece.helmet"),
    CHESTPLATE(
            Material.NETHERITE_CHESTPLATE, Material.REDSTONE_BLOCK, EquipmentSlotGroup.CHEST, "suit.piece.chestplate"),
    LEGGINGS(Material.NETHERITE_LEGGINGS, Material.IRON_INGOT, EquipmentSlotGroup.LEGS, "suit.piece.leggings"),
    BOOTS(Material.NETHERITE_BOOTS, Material.SLIME_BALL, EquipmentSlotGroup.FEET, "suit.piece.boots");

    /** How much faster the whole suit mines; every piece adds the same share. */
    static final double MINING_BONUS = 0.5;

    private final Material armor;

    /** What only this piece needs. */
    private final Material extra;

    private final EquipmentSlotGroup slot;
    private final String nameKey;

    SuitPiece(Material armor, Material extra, EquipmentSlotGroup slot, String nameKey) {
        this.armor = armor;
        this.extra = extra;
        this.slot = slot;
        this.nameKey = nameKey;
    }

    /** The word for {@code /give cyberente:<id>}, also the name of its model and recipe. */
    public String id() {
        return "suit_" + name().toLowerCase(Locale.ROOT);
    }

    /** Of the bare part, for example "Helm". */
    public String nameKey() {
        return this.nameKey;
    }

    /** Of netherite. */
    Material armor() {
        return this.armor;
    }

    Material extra() {
        return this.extra;
    }

    /** In the resource pack: with a backpack it is another one. */
    static NamespacedKey key(String name, boolean hasBackpack) {
        return SpaceKeys.of(hasBackpack ? name + "_backpack" : name);
    }

    public EquipmentSlot equipmentSlot() {
        return this.armor.getEquipmentSlot();
    }

    /**
     * The shares are added up first (ADD_SCALAR), so the slower mining of moon crystals (MULTIPLY_SCALAR_1) still counts
     * in full. Each piece has its own key, equal keys would replace each other.
     */
    AttributeModifier miningBonus() {
        return new AttributeModifier(
                SpaceKeys.of(id() + "_mining"),
                MINING_BONUS / values().length,
                AttributeModifier.Operation.ADD_SCALAR,
                this.slot);
    }
}
