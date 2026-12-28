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

import java.util.Locale;
import org.jspecify.annotations.Nullable;

/**
 * Which offers a player wants to see.
 *
 * @param kind only this type of item, e.g. {@code minecraft:diamond}; {@code null} for all
 * @param text part of the name; {@code null} for all
 * @param page from 0
 */
public record OfferQuery(@Nullable String kind, @Nullable String text, OfferSort sort, int page) {

    /** Everything, newest first. */
    public static final OfferQuery ALL = new OfferQuery(null, null, OfferSort.NEWEST, 0);

    public static OfferQuery ofKind(String kind) {
        return new OfferQuery(kind, null, OfferSort.CHEAPEST_EACH, 0);
    }

    public static OfferQuery search(String text) {
        return new OfferQuery(null, text.strip().toLowerCase(Locale.ROOT), OfferSort.CHEAPEST, 0);
    }

    OfferQuery at(int other) {
        return new OfferQuery(this.kind, this.text, this.sort, other);
    }

    /** From the first page. */
    OfferQuery by(OfferSort other) {
        return new OfferQuery(this.kind, this.text, other, 0);
    }
}
