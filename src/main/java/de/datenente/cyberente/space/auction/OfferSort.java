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

/** How the offers are sorted. */
public enum OfferSort {
    NEWEST("auction.sort.newest", "row.created DESC"),
    CHEAPEST("auction.sort.cheapest", "row.price ASC"),
    /**
     * By the price of a single one. Different items together have none: a diamond with a lot of dirt would look cheap. So they
     * come after all others, by the average of their items.
     */
    CHEAPEST_EACH(
            "auction.sort.cheapest-each",
            "CASE WHEN row.kinds IS NULL THEN 0 ELSE 1 END, row.price * 1.0 / row.amount"),
    DEAREST("auction.sort.dearest", "row.price DESC");

    private final String messageKey;
    /** For an offer with the name {@code row}. */
    private final String order;

    OfferSort(String messageKey, String order) {
        this.messageKey = messageKey;
        this.order = order;
    }

    String messageKey() {
        return this.messageKey;
    }

    /** Always the same order, so nothing is on two pages. */
    String order() {
        return this.order + ", row.id";
    }

    OfferSort next() {
        return values()[(ordinal() + 1) % values().length];
    }
}
