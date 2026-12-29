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

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import org.bukkit.Material;
import org.junit.jupiter.api.Test;

class SuitMaterialTest {

    @Test
    void betterArmorHasRoomForMoreModules() {
        assertEquals(
                List.of(1, 1, 1, 1, 2, 3),
                Arrays.stream(SuitMaterial.values()).map(SuitMaterial::slots).toList());
    }

    @Test
    void everyMaterialIsFoundByItsArmor() {
        for (SuitPiece piece : SuitPiece.values()) {
            for (SuitMaterial material : SuitMaterial.values()) {
                assertEquals(Optional.of(material), SuitMaterial.of(piece, material.armor(piece)));
            }
        }
        assertEquals(Optional.empty(), SuitMaterial.of(SuitPiece.HELMET, Material.IRON_BOOTS));
        assertEquals(Optional.empty(), SuitMaterial.of(SuitPiece.HELMET, Material.GOLDEN_HELMET));
    }

    /** Suits from before are of netherite and keep their names. */
    @Test
    void onlyNetheriteIsNotNamed() {
        assertEquals("suit_helmet", SuitMaterial.NETHERITE.id(SuitPiece.HELMET));
        assertEquals("suit_iron_boots", SuitMaterial.IRON.id(SuitPiece.BOOTS));
        assertEquals("suit_chain_boots", SuitMaterial.CHAIN.id(SuitPiece.BOOTS));
        assertEquals(
                "cyberente:combat_netherite_chestplate_backpack",
                SuitMaterial.NETHERITE.combatModel(SuitPiece.CHESTPLATE, true).toString());
        assertEquals("cyberente:suit", SuitMaterial.NETHERITE.worn(false).toString());
        assertEquals(
                "cyberente:suit_leather_backpack",
                SuitMaterial.LEATHER.worn(true).toString());
    }
}
