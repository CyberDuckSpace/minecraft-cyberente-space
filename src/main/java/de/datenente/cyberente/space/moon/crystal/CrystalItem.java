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
package de.datenente.cyberente.space.moon.crystal;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.SpaceKeys;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.persistence.PersistentDataType;
import org.jspecify.annotations.Nullable;

/** The moon crystal as item: paper with a mark and the look from the resource pack. Only this class knows the key. */
public final class CrystalItem {

    private static final Material MATERIAL = Material.PAPER;

    private final Messages messages;
    private final NamespacedKey key;

    public CrystalItem(Messages messages) {
        this.messages = messages;
        this.key = SpaceKeys.of("moon_crystal");
    }

    public ItemStack create(int amount) {
        ItemStack item = ItemStack.of(MATERIAL, amount);
        item.editMeta(meta -> {
            meta.displayName(this.messages.text("crystal.item.name").decoration(TextDecoration.ITALIC, false));
            meta.lore(this.messages.lines("crystal.item.lore").stream()
                    .map(line -> line.decoration(TextDecoration.ITALIC, false))
                    .toList());
            // The model has the same name
            meta.setItemModel(this.key);
            meta.getPersistentDataContainer().set(this.key, PersistentDataType.BOOLEAN, true);
        });
        return item;
    }

    private boolean isCrystal(@Nullable ItemStack item) {
        return item != null
                && item.getType() == MATERIAL
                && item.getPersistentDataContainer().has(this.key);
    }

    public int count(PlayerInventory inventory) {
        int count = 0;
        for (ItemStack item : inventory.getContents()) {
            if (isCrystal(item)) count += item.getAmount();
        }
        return count;
    }

    /** Takes up to {@code amount} crystals and tells how many it were. */
    public int take(PlayerInventory inventory, int amount) {
        int missing = amount;
        for (int slot = 0; slot < inventory.getSize() && missing > 0; slot++) {
            ItemStack item = inventory.getItem(slot);
            if (!isCrystal(item)) continue;
            int taken = Math.min(missing, item.getAmount());
            missing -= taken;
            inventory.setItem(slot, taken == item.getAmount() ? null : item.asQuantity(item.getAmount() - taken));
        }
        return amount - missing;
    }
}
