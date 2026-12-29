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

import de.datenente.cyberente.space.SpaceKeys;
import de.datenente.cyberente.space.storage.StoredItems;
import de.datenente.cyberente.space.suit.SuitItems;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.BundleContents;
import io.papermc.paper.datacomponent.item.ItemContainerContents;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Predicate;
import java.util.function.ToIntFunction;
import org.bukkit.NamespacedKey;
import org.bukkit.Tag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.jspecify.annotations.Nullable;

/** What is in a backpack. It is saved in the suit it belongs to and nowhere else, so it goes wherever the suit goes. */
public final class BackpackContents {

    /** Bytes. The client gets them with every look at the suit, as with a packed ship. */
    static final int MAX_SIZE = 32 * 1024;

    static final int ROW = 9;

    private static final NamespacedKey KEY = SpaceKeys.of("suit_backpack");

    private BackpackContents() {}

    /** The places in a backpack of this level. */
    public static int slots(int level) {
        return level * ROW;
    }

    // region In the suit
    /** Whether there is something in it, also if nobody can read it. */
    public static boolean isLoaded(@Nullable ItemStack suit) {
        return suit != null
                && !suit.isEmpty()
                && suit.getPersistentDataContainer().has(KEY);
    }

    static byte @Nullable [] saved(ItemStack suit) {
        return suit.getPersistentDataContainer().get(KEY, PersistentDataType.BYTE_ARRAY);
    }

    /** @param items {@code null} if it is empty */
    static void save(ItemStack suit, byte @Nullable [] items) {
        suit.editPersistentDataContainer(data -> {
            if (items == null) data.remove(KEY);
            else data.set(KEY, PersistentDataType.BYTE_ARRAY, items);
        });
    }

    /** @return {@code null} if there are none */
    static byte @Nullable [] write(@Nullable ItemStack[] items) {
        return StoredItems.stacks(items) == 0 ? null : StoredItems.write(items);
    }

    static int size(@Nullable ItemStack[] items) {
        byte[] bytes = write(items);
        return bytes == null ? 0 : bytes.length;
    }

    /** Whether everything still has a place in a backpack of this level. False if it cannot be read. */
    public static boolean fitsInto(ItemStack suit, int level) {
        try {
            @Nullable ItemStack[] items = StoredItems.read(saved(suit), 0);
            return Arrays.stream(items).skip(slots(level)).allMatch(item -> item == null);
        } catch (StoredItems.UnreadableException problem) {
            return false;
        }
    }
    // endregion

    // region What may go in
    /** Nothing that has a content of its own: backpacks in backpacks would grow without end. */
    public static boolean isAllowed(ItemStack item) {
        if (Tag.SHULKER_BOXES.isTagged(item.getType())) return false;
        ItemContainerContents container = item.getData(DataComponentTypes.CONTAINER);
        if (container != null && !container.contents().isEmpty()) return false;
        BundleContents bundle = item.getData(DataComponentTypes.BUNDLE_CONTENTS);
        if (bundle != null && !bundle.contents().isEmpty()) return false;
        return !isLoaded(item) || !SuitItems.isSuit(item);
    }

    /**
     * Takes out what does not belong here, and then new things until the rest is small enough.
     *
     * @param before what was in it: that stays as long as possible
     * @param size of a content in bytes
     * @return what was taken out
     */
    static List<ItemStack> evict(
            @Nullable ItemStack[] items,
            @Nullable ItemStack[] before,
            Predicate<ItemStack> allowed,
            ToIntFunction<@Nullable ItemStack[]> size) {
        List<ItemStack> evicted = new ArrayList<>();
        for (int slot = 0; slot < items.length; slot++) {
            if (items[slot] == null || allowed.test(items[slot])) continue;
            evicted.add(items[slot]);
            items[slot] = null;
        }
        for (int slot = 0; slot < items.length && size.applyAsInt(items) > MAX_SIZE; slot++) {
            if (items[slot] == null || items[slot].equals(before[slot])) continue;
            evicted.add(items[slot]);
            items[slot] = null;
        }
        return evicted;
    }
    // endregion

    /** How much more of each item there is in {@code after}. */
    static List<ItemStack> added(@Nullable ItemStack[] before, @Nullable ItemStack[] after) {
        List<ItemStack> added = new ArrayList<>();
        int[] left = Arrays.stream(before)
                .mapToInt(item -> item == null ? 0 : item.getAmount())
                .toArray();
        for (ItemStack item : after) {
            int more = item == null ? 0 : item.getAmount();
            for (int slot = 0; slot < before.length && more > 0; slot++) {
                if (left[slot] == 0 || !item.isSimilar(before[slot])) continue;
                int same = Math.min(more, left[slot]);
                left[slot] -= same;
                more -= same;
            }
            if (more > 0) added.add(item.asQuantity(more));
        }
        return added;
    }
}
