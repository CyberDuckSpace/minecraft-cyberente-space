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
package de.datenente.cyberente.space.missions.gear;

import java.util.Objects;
import java.util.function.Predicate;
import java.util.stream.Stream;
import org.bukkit.Tag;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.InventoryView;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

/** For {@link Gear} that can only be moved around in the own inventory: whether a click would bring it somewhere else. */
public final class OwnInventory {

    private OwnInventory() {}

    /** @param isBound what has to stay */
    public static boolean isLeft(InventoryClickEvent event, Predicate<ItemStack> isBound) {
        return touched(event).anyMatch(isBound) && !staysInOwnInventory(event);
    }

    private static Stream<ItemStack> touched(InventoryClickEvent event) {
        PlayerInventory inventory = event.getWhoClicked().getInventory();
        ItemStack swapped = switch (event.getClick()) {
            case NUMBER_KEY -> inventory.getItem(event.getHotbarButton());
            case SWAP_OFFHAND -> inventory.getItemInOffHand();
            default -> null;
        };
        return Stream.of(event.getCurrentItem(), event.getCursor(), swapped).filter(Objects::nonNull);
    }

    private static boolean staysInOwnInventory(InventoryClickEvent event) {
        InventoryView view = event.getView();
        boolean isCraftingGrid = event.getClickedInventory() == view.getTopInventory();
        // A bundle would take it in
        return hasNoContainer(view)
                && !isCraftingGrid
                && touched(event).noneMatch(item -> Tag.ITEMS_BUNDLES.isTagged(item.getType()));
    }

    private static boolean hasNoContainer(InventoryView view) {
        return view.getTopInventory().getType() == InventoryType.CRAFTING;
    }

    /** @param isBound what has to stay */
    public static boolean isLeft(InventoryDragEvent event, Predicate<ItemStack> isBound) {
        if (!isBound.test(event.getOldCursor())) return false;
        int above = event.getView().getTopInventory().getSize();
        return !hasNoContainer(event.getView()) || event.getRawSlots().stream().anyMatch(slot -> slot < above);
    }
}
