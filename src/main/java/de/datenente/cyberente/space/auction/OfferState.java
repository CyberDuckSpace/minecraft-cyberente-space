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

import java.util.List;

/**
 * What happens with an offer. Only in the first four the items belong to it. The names are in the database.
 *
 * <p>Versions before packages know only one item for each offer and can be on another server with the same database. They
 * look for {@link #OPEN} and {@link #RESERVED}, so only what they understand is in these: one stack that was never changed.
 * Everything else is {@link #LISTED} and {@link #HELD}, which they neither show nor sell.
 */
enum OfferState {
    /** Everybody can buy it. */
    OPEN,
    /** Somebody is paying for it. */
    RESERVED,
    /** Like {@link #OPEN}, for packages and for everything the seller has changed. */
    LISTED,
    /** Like {@link #RESERVED}, for what was {@link #LISTED}. */
    HELD,
    /** The buyer has the items in the storage. In all others below the seller has them back in the storage. */
    SOLD,
    EXPIRED,
    /** The seller did not want to sell it any more. */
    WITHDRAWN,
    /** An admin has removed it. */
    REMOVED,
    /** The seller had too many. */
    REFUSED;

    static final List<OfferState> FOR_SALE = List.of(OPEN, LISTED);
    static final List<OfferState> BEING_PAID = List.of(RESERVED, HELD);
    static final List<OfferState> STANDING = List.of(OPEN, LISTED, RESERVED, HELD);

    boolean isForSale() {
        return FOR_SALE.contains(this);
    }

    boolean isBeingPaid() {
        return BEING_PAID.contains(this);
    }

    /** Somebody wants to pay for it. */
    OfferState reserved() {
        return this == OPEN ? RESERVED : HELD;
    }

    /** He has not paid. */
    OfferState released() {
        return this == RESERVED ? OPEN : LISTED;
    }
}
