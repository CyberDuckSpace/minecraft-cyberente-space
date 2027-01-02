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

import java.util.ArrayDeque;
import java.util.Deque;
import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * Clicks in a window that wait until the order before them is over. Until then nothing of them has happened: the items are
 * still where they were, and nothing is lost if the clicks are forgotten.
 */
final class ClickQueue {

    /** Whoever is that much faster than the database has to click again. */
    static final int LIMIT = 10;

    /**
     * @param isOwn whether the slot is one of the inventory of the player
     * @param isPart only half of a stack in the chest, or one of the own items
     * @param seen what was in the slot
     */
    record Click(int slot, boolean isOwn, boolean isPart, ItemStack seen) {

        /**
         * How many to move.
         *
         * @param now what is in the slot when it is the turn of this click
         * @return 0 if that is something else
         */
        int amount(@Nullable ItemStack now) {
            if (now == null || !now.isSimilar(this.seen)) return 0;
            int all = Math.min(now.getAmount(), this.seen.getAmount());
            if (!this.isPart) return all;
            return this.isOwn ? 1 : (all + 1) / 2;
        }
    }

    private final Deque<Click> clicks = new ArrayDeque<>();

    void add(Click click) {
        if (this.clicks.size() < LIMIT) this.clicks.add(click);
    }

    /** Null if there is none. */
    @Nullable Click next() {
        return this.clicks.poll();
    }

    void clear() {
        this.clicks.clear();
    }
}
