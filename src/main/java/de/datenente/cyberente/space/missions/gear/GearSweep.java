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

import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.BundleContents;
import io.papermc.paper.datacomponent.item.ItemContainerContents;
import java.util.List;
import java.util.Objects;
import java.util.function.Predicate;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.Nullable;

/** Takes {@link Gear} out of inventories, also out of bundles and shulker boxes in them. */
public final class GearSweep {

    private GearSweep() {}

    /** On the region of the inventory. */
    public static void sweep(Inventory inventory, Predicate<String> isOver) {
        for (int slot = 0; slot < inventory.getSize(); slot++) {
            ItemStack item = inventory.getItem(slot);
            ItemStack rest = without(item, isOver);
            if (rest != item) inventory.setItem(slot, rest);
        }
    }

    /** Everything the player has: also armour, both hands and the ender chest. On the player's thread. */
    public static void sweep(Player player, Predicate<String> isOver) {
        sweep(player.getInventory(), isOver);
        sweep(player.getEnderChest(), isOver);
        ItemStack held = player.getItemOnCursor();
        ItemStack rest = without(held, isOver);
        if (rest != held) player.setItemOnCursor(rest);
    }

    /** For the drops of the dead. */
    public static void sweep(List<ItemStack> items, Predicate<String> isOver) {
        for (int index = items.size() - 1; index >= 0; index--) {
            ItemStack item = items.get(index);
            ItemStack rest = without(item, isOver);
            if (rest == null) items.remove(index);
            else if (rest != item) items.set(index, rest);
        }
    }

    /** The same item if there is nothing to take, null if nothing is left. */
    public static @Nullable ItemStack without(@Nullable ItemStack item, Predicate<String> isOver) {
        if (item == null || item.isEmpty()) return item;
        if (Gear.run(item).filter(isOver).isPresent()) return null;
        ItemStack rest = item;
        BundleContents bundle = item.getData(DataComponentTypes.BUNDLE_CONTENTS);
        if (bundle != null && holds(bundle.contents(), isOver)) {
            rest = rest.clone();
            List<ItemStack> kept = bundle.contents().stream()
                    .map(inside -> without(inside, isOver))
                    .filter(Objects::nonNull)
                    .toList();
            rest.setData(DataComponentTypes.BUNDLE_CONTENTS, BundleContents.bundleContents(kept));
        }
        ItemContainerContents box = item.getData(DataComponentTypes.CONTAINER);
        if (box != null && holds(box.contents(), isOver)) {
            rest = rest.clone();
            // Everything else stays in its slot
            List<ItemStack> kept = box.contents().stream()
                    .map(inside -> Objects.requireNonNullElseGet(without(inside, isOver), ItemStack::empty))
                    .toList();
            rest.setData(DataComponentTypes.CONTAINER, ItemContainerContents.containerContents(kept));
        }
        return rest;
    }

    private static boolean holds(List<ItemStack> contents, Predicate<String> isOver) {
        return contents.stream().anyMatch(inside -> without(inside, isOver) != inside);
    }
}
