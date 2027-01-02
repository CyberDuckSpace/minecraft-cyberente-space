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

import de.datenente.cyberente.space.storage.Deliveries;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import org.bukkit.inventory.ItemStack;
import org.hibernate.Session;
import org.jspecify.annotations.Nullable;

/** Decides about each {@link OfferChange} once, as part of a transaction that has locked the offer. */
final class OfferChanges {

    private final String scope;
    private final Deliveries deliveries;
    private final AuctionConfig.Offers limits;
    private final Clock clock;

    /** @param scope of the offers */
    OfferChanges(String scope, Deliveries deliveries, AuctionConfig.Offers limits, Clock clock) {
        this.scope = scope;
        this.deliveries = deliveries;
        this.limits = limits;
        this.clock = clock;
    }

    /**
     * @param row locked; null if there is none
     * @return false if the offer stays as it is: then what should be added is in the storage
     */
    boolean decide(Session session, @Nullable SQLOffer row, OfferChange change) {
        String id = change.id().toString();
        SQLOfferChange known = session.find(SQLOfferChange.class, new SQLOfferChange.Key(this.scope, id));
        if (known != null) return known.isAccepted();
        Instant now = this.clock.instant();
        boolean isAccepted = row != null && isAsSeen(row, change, now) && apply(session, row, change);
        if (!isAccepted) deliver(session, change, change.base(), change.added());
        SQLOfferChange done = new SQLOfferChange();
        done.setScope(this.scope);
        done.setId(id);
        done.setOffer(change.offer().toString());
        done.setAccepted(isAccepted);
        done.setCreated(now);
        session.persist(done);
        return isAccepted;
    }

    private static boolean isAsSeen(SQLOffer row, OfferChange change, Instant now) {
        return row.isForSale(now)
                && row.getSeller().equals(change.seller().toString())
                && row.versionNumber() == change.version();
    }

    private boolean apply(Session session, SQLOffer row, OfferChange change) {
        List<ItemStack> items = Goods.read(row.getItem()).items();
        if (!change.isPossibleFor(items)) return false;
        OfferChange.Result result = change.applyTo(items);
        new Goods(result.goods()).writeTo(row);
        row.setPrice(change.price());
        row.setFee(this.limits.fee(change.price()));
        row.setVersion(change.version() + 1);
        row.setState(OfferState.LISTED);
        deliver(session, change, row.getBase(), result.takenOut());
        return true;
    }

    private void deliver(Session session, OfferChange change, String base, List<ItemStack> items) {
        if (items.isEmpty()) return;
        this.deliveries.add(session, change.seller(), base, Goods.bytes(items), "auction:change:" + change.id());
    }
}
