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
package de.datenente.cyberente.space.stationchest;

import de.datenente.cyberente.space.stationchest.ChestResult.Answer;
import de.datenente.cyberente.space.storage.StoredItems;
import java.util.List;
import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.Nullable;

/** The slots of a page while an order changes them. What goes in is gone for the player, what goes out is gone here. */
final class PageContents {

    private final @Nullable ItemStack[] slots;

    PageContents(@Nullable ItemStack[] slots) {
        this.slots = slots;
    }

    /**
     * @param moved how many items have changed their place
     * @param items for the player, see {@link ChestResult}
     */
    record Change(Answer answer, int moved, List<ItemStack> items) {}

    Change apply(ChestOrder order) {
        return switch (order.kind()) {
            case PUT -> put(order.item());
            case TAKE -> take(order.slot(), order.item());
        };
    }

    private Change put(ItemStack item) {
        List<ItemStack> rest = StoredItems.fill(this.slots, List.of(item));
        int moved =
                item.getAmount() - rest.stream().mapToInt(ItemStack::getAmount).sum();
        return new Change(moved == 0 ? Answer.FULL : Answer.DONE, moved, rest);
    }

    private Change take(int slot, ItemStack wanted) {
        ItemStack there = slot >= 0 && slot < this.slots.length ? StoredItems.orNull(this.slots[slot]) : null;
        if (there == null || !there.isSimilar(wanted)) return new Change(Answer.CHANGED, 0, List.of());
        int amount = Math.min(wanted.getAmount(), there.getAmount());
        int left = there.getAmount() - amount;
        this.slots[slot] = left == 0 ? null : there.asQuantity(left);
        return new Change(Answer.DONE, amount, List.of(there.asQuantity(amount)));
    }

    @Nullable ItemStack[] slots() {
        return this.slots;
    }
}
