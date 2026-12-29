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

import de.datenente.cyberente.items.ExtraItems;
import de.datenente.cyberente.menu.MenuIcon;
import de.datenente.cyberente.space.suit.SuitItems;
import java.util.Optional;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

/** Finds items by their id: first those of the CyberEnte plugins, then those of Minecraft. */
final class ShopItems {

    private final ExtraItems extraItems;

    ShopItems(ExtraItems extraItems) {
        this.extraItems = extraItems;
    }

    /** One of it; empty if there is no such item or its feature is off. */
    Optional<ItemStack> create(String id) {
        if (this.extraItems.ids().contains(id)) return this.extraItems.create(id);
        return material(id).map(ItemStack::of);
    }

    /** Its picture for a button; parts of the suit get their look only in the inventory of somebody with the pack. */
    static MenuIcon icon(ItemStack item, boolean packLook) {
        ItemStack shown = item.clone();
        SuitItems.dress(shown, packLook);
        return MenuIcon.of(shown);
    }

    boolean isKnown(String id) {
        return this.extraItems.ids().contains(id) || material(id).isPresent();
    }

    static Optional<Material> material(String name) {
        return Optional.ofNullable(Material.matchMaterial(name))
                .filter(material -> material.isItem() && !material.isAir());
    }
}
