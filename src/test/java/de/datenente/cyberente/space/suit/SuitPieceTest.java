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
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.inventory.EquipmentSlotGroup;
import org.junit.jupiter.api.Test;

class SuitPieceTest {

    static final List<AttributeModifier> BONUSES =
            Arrays.stream(SuitPiece.values()).map(SuitPiece::miningBonus).toList();

    @Test
    void theWholeSuitMinesHalfAsFastAgain() {
        assertEquals(0.5, SuitPiece.MINING_BONUS);
        assertEquals(
                SuitPiece.MINING_BONUS,
                BONUSES.stream().mapToDouble(AttributeModifier::getAmount).sum(),
                1e-9);
    }

    /** Shares are added up before the slower mining of moon crystals is multiplied. */
    @Test
    void thePiecesAddUpAndDoNotReplaceEachOther() {
        assertEquals(
                4, BONUSES.stream().map(AttributeModifier::getKey).distinct().count());
        BONUSES.forEach(bonus -> assertEquals(AttributeModifier.Operation.ADD_SCALAR, bonus.getOperation()));
    }

    /** Only while it is worn: in the hand or in the wrong place it does nothing. */
    @Test
    void aPieceCountsOnlyInItsOwnSlot() {
        assertEquals(
                List.of(
                        EquipmentSlotGroup.HEAD,
                        EquipmentSlotGroup.CHEST,
                        EquipmentSlotGroup.LEGS,
                        EquipmentSlotGroup.FEET),
                BONUSES.stream().map(AttributeModifier::getSlotGroup).toList());
    }

    @Test
    void theModelsAreNamedAsInTheResourcePack() {
        assertEquals(
                List.of(
                        "cyberente:suit_helmet",
                        "cyberente:suit_chestplate",
                        "cyberente:suit_leggings",
                        "cyberente:suit_boots"),
                Arrays.stream(SuitPiece.values())
                        .map(piece -> SuitPiece.key(SuitMaterial.NETHERITE.id(piece), false)
                                .toString())
                        .toList());
    }
}
