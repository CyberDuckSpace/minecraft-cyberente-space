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

import de.datenente.cyberente.space.storage.StoredItems;
import java.time.Instant;
import java.util.UUID;
import org.bukkit.inventory.ItemStack;

/**
 * An offer as players see it. It never changes, so whoever has seen its price pays that.
 *
 * @param item the whole stack that is for sale
 * @param fee what the seller does not get of the price
 * @param base the station where the item goes if nobody buys it
 * @param isReserved whether somebody is paying for it
 */
public record Offer(
        UUID id,
        UUID seller,
        String sellerName,
        ItemStack item,
        long price,
        long fee,
        String base,
        Instant expires,
        boolean isReserved) {

    /** @throws StoredItems.UnreadableException if the item cannot be read; the row stays as it is */
    static Offer of(SQLOffer row) {
        return new Offer(
                UUID.fromString(row.getId()),
                UUID.fromString(row.getSeller()),
                row.getSellerName(),
                StoredItems.list(row.getItem()).getFirst(),
                row.getPrice(),
                row.getFee(),
                row.getBase(),
                row.getExpires(),
                row.getState() == OfferState.RESERVED);
    }
}
