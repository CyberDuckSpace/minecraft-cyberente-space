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
package de.datenente.cyberente.space.suit.improvements;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.suit.SuitConfig;
import de.datenente.cyberente.space.suit.SuitItems;
import de.datenente.cyberente.space.suit.SuitMaterial;
import de.datenente.cyberente.space.suit.SuitPiece;
import de.datenente.cyberente.space.upgrades.Upgrade;
import java.nio.file.Path;
import java.util.Optional;
import java.util.logging.Logger;
import net.kyori.adventure.text.Component;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.MockedStatic;

/** How far a part goes depends on its material. */
class SuitUpgradesTest {

    @TempDir
    private Path folder;

    private final Messages messages = mock();
    private final ItemStack item = mock();
    private final MockedStatic<SuitItems> suitItems = mockStatic(SuitItems.class);
    private SuitUpgrades upgrades;

    @BeforeEach
    void prepare() {
        when(this.messages.text(any(), any(Object[].class))).thenReturn(Component.empty());
        this.suitItems.when(() -> SuitItems.pieceOf(this.item)).thenReturn(SuitPiece.BOOTS);
        this.upgrades = new SuitUpgrades(
                this.messages,
                mock(),
                SuitConfig.load(this.folder, mock(Logger.class)).rules(() -> true));
    }

    @AfterEach
    void close() {
        this.suitItems.close();
    }

    /** @param level it has already */
    private Upgrade jump(SuitMaterial material, int level) {
        this.suitItems.when(() -> SuitItems.materialOf(this.item)).thenReturn(Optional.of(material));
        this.suitItems
                .when(() -> SuitItems.improvementsOf(this.item))
                .thenReturn(ImprovementSet.NONE.with(Improvement.JUMP, level));
        return this.upgrades.upgrades(this.item).stream()
                .filter(upgrade -> upgrade.id().equals("suit_jump"))
                .findFirst()
                .orElseThrow();
    }

    @Test
    void leatherNeedsIronForMore() {
        Upgrade jump = jump(SuitMaterial.LEATHER, 3);
        assertEquals(3, jump.maxLevel());
        assertTrue(this.upgrades.limit(this.item, jump).isPresent());
        verify(this.messages).text("suit.material.iron");
    }

    @Test
    void afterTheSmithingTableItGoesOn() {
        assertEquals(5, jump(SuitMaterial.DIAMOND, 5).maxLevel());
        Upgrade jump = jump(SuitMaterial.NETHERITE, 5);
        assertEquals(7, jump.maxLevel());
        assertEquals(5, this.upgrades.level(this.item, jump));
        assertTrue(this.upgrades.limit(this.item, jump).isEmpty(), "nothing is better");
    }

    @Test
    void whoHasMoreKeepsIt() {
        assertEquals(5, jump(SuitMaterial.LEATHER, 5).maxLevel(), "and gets no more");
        assertEquals(5, SuitItems.improvementsOf(this.item).level(Improvement.JUMP));
    }
}
