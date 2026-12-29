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

import java.util.ArrayList;
import java.util.List;
import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * What the shop pays for some items: only whole packs, from all slots together, and no more than the player may still earn.
 *
 * @param isLimited whether it would be more on another day
 */
record Quote(List<Line> lines, long total, boolean isLimited) {

    /** So many packs of one thing. */
    record Line(Goods goods, int packs) {

        int amount() {
            return this.goods.offer().amount(this.packs);
        }

        long price() {
            return this.goods.offer().price(this.packs);
        }
    }

    /** @param left what the player may still earn today */
    static Quote of(@Nullable ItemStack[] slots, List<Goods> bought, long left) {
        List<Line> lines = new ArrayList<>();
        long rest = Math.max(0, left);
        boolean isLimited = false;
        for (Goods goods : bought) {
            int packs = count(slots, goods) / goods.offer().amount();
            int paid = (int) Math.min(packs, rest / goods.offer().price());
            isLimited |= paid < packs;
            if (paid == 0) continue;
            Line line = new Line(goods, paid);
            lines.add(line);
            rest -= line.price();
        }
        return new Quote(
                List.copyOf(lines), lines.stream().mapToLong(Line::price).sum(), isLimited);
    }

    private static int count(@Nullable ItemStack[] slots, Goods goods) {
        int count = 0;
        for (ItemStack slot : slots) {
            if (goods.isSame(slot)) count += slot.getAmount();
        }
        return count;
    }

    int amount() {
        return this.lines.stream().mapToInt(Line::amount).sum();
    }

    /** Takes what is sold out of the slots this was made for. */
    List<ItemStack> takeFrom(@Nullable ItemStack[] slots) {
        List<ItemStack> taken = new ArrayList<>();
        for (Line line : this.lines) {
            int missing = line.amount();
            for (int slot = 0; slot < slots.length && missing > 0; slot++) {
                ItemStack item = slots[slot];
                if (!line.goods().isSame(item)) continue;
                int part = Math.min(missing, item.getAmount());
                taken.add(item.asQuantity(part));
                slots[slot] = part == item.getAmount() ? null : item.asQuantity(item.getAmount() - part);
                missing -= part;
            }
            if (missing > 0) throw new IllegalStateException("These are other slots");
        }
        return taken;
    }
}
