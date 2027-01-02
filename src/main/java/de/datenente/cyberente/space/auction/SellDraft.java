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
package de.datenente.cyberente.space.auction;

import java.util.function.Consumer;
import org.bukkit.entity.Player;
import org.jspecify.annotations.Nullable;

/**
 * An offer a player is still working on in the {@link SellWindow}.
 *
 * @param choice null until he has chosen something
 * @param price {@link #NO_PRICE} until he has typed one
 * @param back shows what was there before the window
 */
record SellDraft(@Nullable Choice choice, long price, Consumer<Player> back) {

    static final long NO_PRICE = 0;

    static SellDraft empty(Consumer<Player> back) {
        return new SellDraft(null, NO_PRICE, back);
    }

    SellDraft with(@Nullable Choice other) {
        return new SellDraft(other, this.price, this.back);
    }

    SellDraft withPrice(long other) {
        return new SellDraft(this.choice, other, this.back);
    }

    boolean hasPrice() {
        return this.price != NO_PRICE;
    }
}
