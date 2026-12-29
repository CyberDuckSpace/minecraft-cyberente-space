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
package de.datenente.cyberente.space.shop;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import de.datenente.cyberente.space.suit.SuitMaterial;
import io.papermc.paper.persistence.PersistentDataContainerView;
import java.util.List;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.junit.jupiter.api.Test;

class ShelfTest {

    private static final Shelf SHELF =
            Shelf.of(new ShopGroup("Raumanzug", "suit_helmet", List.of(), ShopGroup.EVERYWHERE));

    private final Goods netherite = goods(Material.NETHERITE_HELMET, "HELMET");
    private final Goods leather = goods(Material.LEATHER_HELMET, "HELMET");
    private final Goods leatherBoots = goods(Material.LEATHER_BOOTS, "BOOTS");
    private final Goods bread = goods(Material.BREAD, null);

    private static Goods goods(Material type, String piece) {
        PersistentDataContainerView data = mock();
        when(data.get(any(), any(PersistentDataType.class))).thenReturn(piece);
        ItemStack item = mock();
        when(item.getType()).thenReturn(type);
        when(item.getPersistentDataContainer()).thenReturn(data);
        return new Goods(new ShopOffer(type.name().toLowerCase(), 1, 10), item);
    }

    @Test
    void suitsAreSortedByMaterial() {
        List<Goods> all = List.of(this.netherite, this.bread, this.leather, this.leatherBoots);
        assertEquals(List.of(SuitMaterial.LEATHER, SuitMaterial.NETHERITE), SHELF.materials(all));
        assertEquals(List.of(this.bread), SHELF.goods(all));
        Shelf only = SHELF.of(SuitMaterial.LEATHER);
        assertEquals(List.of(), only.materials(all));
        assertEquals(List.of(this.leather, this.leatherBoots), only.goods(all));
    }

    @Test
    void oneMaterialNeedsNoChoice() {
        List<Goods> all = List.of(this.leather, this.bread, this.leatherBoots);
        assertEquals(List.of(), SHELF.materials(all));
        assertEquals(all, SHELF.goods(all));
    }
}
