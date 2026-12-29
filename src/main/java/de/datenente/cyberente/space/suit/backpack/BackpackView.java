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
package de.datenente.cyberente.space.suit.backpack;

import de.datenente.cyberente.menu.OwnWindow;
import de.datenente.cyberente.space.storage.StoredItems;
import java.util.Arrays;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * A backpack while its wearer looks into it. What counts is what the suit has; {@link Backpacks} brings every change there
 * in the same tick.
 */
final class BackpackView implements InventoryHolder {

    private final Inventory inventory;

    /** What the suit has, as items and as it is saved there. */
    private @Nullable ItemStack[] contents;

    private byte @Nullable [] saved;

    BackpackView(@Nullable ItemStack[] items, byte @Nullable [] saved, int slots, Component title) {
        this.inventory = OwnWindow.create(this, slots, title);
        this.inventory.setContents(items);
        this.contents = copy();
        this.saved = saved;
    }

    @Override
    public Inventory getInventory() {
        return this.inventory;
    }

    boolean isShownTo(Player player) {
        return player.getOpenInventory().getTopInventory().getHolder(false) == this;
    }

    /** What is in it now. */
    @Nullable ItemStack[] copy() {
        return Arrays.stream(this.inventory.getContents())
                .map(StoredItems::orNull)
                .map(item -> item == null ? null : item.clone())
                .toArray(ItemStack[]::new);
    }

    @Nullable ItemStack[] contents() {
        return this.contents;
    }

    /** Whether this item has what the view is about: it was not exchanged or emptied in the meantime. */
    boolean belongsTo(@Nullable ItemStack suit) {
        return suit != null && !suit.isEmpty() && Arrays.equals(BackpackContents.saved(suit), this.saved);
    }

    /** The suit has it now. */
    void saved(@Nullable ItemStack[] items, byte @Nullable [] bytes) {
        this.contents = items;
        this.saved = bytes;
    }
}
