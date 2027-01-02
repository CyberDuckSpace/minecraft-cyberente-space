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

import java.util.UUID;
import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * What a player sees of a page: what the database has said, and while it works on his order, what will most likely come of it.
 * Only for the eye: what he gets is decided by the answer. On the player's thread.
 */
final class ShownPage {

    private volatile ChestView truth;
    private @Nullable ItemStack[] shown;

    /** The order that is shown as done already. */
    private @Nullable UUID expected;

    ShownPage(ChestView truth) {
        this.truth = truth;
        this.shown = truth.items();
    }

    /** Null if nothing is there. */
    @Nullable ItemStack item(int slot) {
        return slot >= 0 && slot < this.shown.length ? this.shown[slot] : null;
    }

    /** From any thread. */
    long version() {
        return this.truth.version();
    }

    boolean isExpecting() {
        return this.expected != null;
    }

    void expect(ChestOrder order) {
        PageContents contents = new PageContents(this.truth.items().clone());
        contents.apply(order);
        this.shown = contents.slots();
        this.expected = order.id();
    }

    /** The order may be part of it or not, so it is not shown before {@link #answered}. */
    void news(ChestView now) {
        this.truth = now;
        if (this.expected == null) this.shown = now.items();
    }

    /** From now on it is the truth again. */
    void answered(UUID order) {
        if (!order.equals(this.expected)) return;
        this.expected = null;
        this.shown = this.truth.items();
    }
}
