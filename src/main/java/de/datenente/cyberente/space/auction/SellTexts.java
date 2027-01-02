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

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.money.MoneyService;
import java.util.Optional;
import net.kyori.adventure.text.Component;

/** What sellers read about the limits, in the {@link SellWindow} and in the question after it. */
record SellTexts(Messages messages, AuctionConfig.Offers limits) {

    Component text(String key, Object... values) {
        return this.messages.text(key, values);
    }

    Component range(MoneyService service) {
        return text("auction.sell.range", service.text(this.limits.minPrice()), service.text(this.limits.maxPrice()));
    }

    Component price(MoneyService service, long price) {
        return text("auction.confirm.price", service.text(price));
    }

    /** With what is left for the seller; empty if selling is free. */
    Optional<Component> fee(MoneyService service, long price) {
        long fee = this.limits.fee(price);
        if (fee == 0) return Optional.empty();
        return Optional.of(text("auction.sell.fee", service.text(fee), service.text(price - fee)));
    }

    Component duration() {
        return text("auction.sell.duration", this.limits.duration().toHours());
    }
}
