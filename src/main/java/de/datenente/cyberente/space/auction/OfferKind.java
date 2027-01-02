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

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.jspecify.annotations.Nullable;

/**
 * A type of item that is for sale. A package counts for each type in it.
 *
 * @param id e.g. {@code minecraft:diamond}
 * @param offers how many have it
 * @param price of the cheapest of them
 */
record OfferKind(String id, long offers, long price) {

    /** As many as a menu has room for. */
    private static final int MAX = 30;

    private static final Comparator<OfferKind> ORDER =
            Comparator.comparingLong(OfferKind::offers).reversed().thenComparing(OfferKind::id);

    /** Offers with the same types, see {@link Goods#kinds}. */
    record Group(String kind, @Nullable String kinds, long offers, long price) {}

    /** The most frequent first. */
    static List<OfferKind> of(List<Group> groups) {
        Map<String, OfferKind> all = new HashMap<>();
        for (Group group : groups) {
            for (String id : Goods.kinds(group.kind(), group.kinds())) {
                all.merge(id, new OfferKind(id, group.offers(), group.price()), OfferKind::and);
            }
        }
        return all.values().stream().sorted(ORDER).limit(MAX).toList();
    }

    private OfferKind and(OfferKind other) {
        return new OfferKind(this.id, this.offers + other.offers, Math.min(this.price, other.price));
    }
}
