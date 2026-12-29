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

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.Nullable;

/** Items as bytes, and how more of them fit in. Empty slots are {@code null}. From any thread. */
public final class StoredItems {

    /** What is saved cannot be read, e.g. because it comes from a newer Minecraft. It stays as it is. */
    public static final class UnreadableException extends RuntimeException {
        UnreadableException(String message, Throwable cause) {
            super(message, cause);
        }
    }

    private StoredItems() {}

    public static byte[] write(@Nullable ItemStack[] items) {
        return ItemStack.serializeItemsAsBytes(items);
    }

    /** @param items {@code null} if nothing was ever saved */
    public static @Nullable ItemStack[] read(byte @Nullable [] items, int slots) {
        if (items == null) return new ItemStack[slots];
        try {
            ItemStack[] read = ItemStack.deserializeItemsFromBytes(items);
            for (int i = 0; i < read.length; i++) read[i] = orNull(read[i]);
            return read.length < slots ? Arrays.copyOf(read, slots) : read;
        } catch (RuntimeException problem) {
            throw new UnreadableException("Cannot read stored items", problem);
        }
    }

    public static List<ItemStack> list(byte @Nullable [] items) {
        return Arrays.stream(read(items, 0)).filter(item -> item != null).toList();
    }

    public static @Nullable ItemStack orNull(@Nullable ItemStack item) {
        return item == null || item.isEmpty() ? null : item;
    }

    public static int stacks(@Nullable ItemStack[] items) {
        return (int) Arrays.stream(items).filter(item -> orNull(item) != null).count();
    }

    /**
     * Puts items into the slots, first onto stacks of the same.
     *
     * @return what does not fit
     */
    public static List<ItemStack> fill(@Nullable ItemStack[] slots, List<ItemStack> items) {
        List<ItemStack> rest = new ArrayList<>();
        for (ItemStack item : items) {
            int left = topUp(slots, item, item.getAmount());
            for (int i = 0; i < slots.length && left > 0; i++) {
                if (orNull(slots[i]) != null) continue;
                int amount = Math.min(left, item.getMaxStackSize());
                slots[i] = item.asQuantity(amount);
                left -= amount;
            }
            if (left > 0) rest.add(item.asQuantity(left));
        }
        return rest;
    }

    private static int topUp(@Nullable ItemStack[] slots, ItemStack item, int amount) {
        int left = amount;
        for (int i = 0; i < slots.length && left > 0; i++) {
            ItemStack slot = orNull(slots[i]);
            if (slot == null || !slot.isSimilar(item)) continue;
            int more = Math.min(left, slot.getMaxStackSize() - slot.getAmount());
            // Admins can have stacks that are larger than allowed
            if (more <= 0) continue;
            slots[i] = slot.asQuantity(slot.getAmount() + more);
            left -= more;
        }
        return left;
    }
}
