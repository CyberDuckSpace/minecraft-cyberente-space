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
package de.datenente.cyberente.space.storage;

import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.Nullable;

/** What a click could put into the upper window. */
public final class IncomingItems {

    private IncomingItems() {}

    public static List<ItemStack> of(InventoryClickEvent click) {
        boolean isInside = Objects.equals(click.getClickedInventory(), click.getInventory());
        if (!isInside) {
            boolean moves = click.getAction() == InventoryAction.MOVE_TO_OTHER_INVENTORY;
            return present(moves ? click.getCurrentItem() : null);
        }
        ItemStack swapped = null;
        if (click.getClick() == ClickType.NUMBER_KEY) {
            swapped = click.getWhoClicked().getInventory().getItem(click.getHotbarButton());
        } else if (click.getClick() == ClickType.SWAP_OFFHAND) {
            swapped = click.getWhoClicked().getInventory().getItemInOffHand();
        }
        // Taking everything of a kind to the cursor puts nothing in
        boolean collects = click.getAction() == InventoryAction.COLLECT_TO_CURSOR;
        return present(collects ? null : click.getCursor(), swapped);
    }

    private static List<ItemStack> present(@Nullable ItemStack... items) {
        return Stream.of(items).filter(item -> item != null && !item.isEmpty()).toList();
    }
}
