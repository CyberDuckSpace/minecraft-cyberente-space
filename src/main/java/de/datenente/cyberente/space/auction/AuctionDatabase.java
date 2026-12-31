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

import de.datenente.cyberente.hibernate.PluginDatabase;
import de.datenente.cyberente.space.payments.Payouts;
import de.datenente.cyberente.space.storage.Deliveries;
import de.datenente.cyberente.space.storage.StoredItems;
import de.datenente.cyberente.utils.hibernate.HibernateConnection;
import de.datenente.cyberente.utils.hibernate.HibernateDatabase;
import jakarta.persistence.LockModeType;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.function.Predicate;
import java.util.logging.Level;
import org.hibernate.Session;
import org.hibernate.query.SelectionQuery;

/**
 * The offers of all players. Every step is one transaction that starts with the state of the offer: an item leaves the offer
 * and enters a storage at once, and of two who want the same offer the second one finds it taken. Any number of servers can
 * use it at the same time.
 */
public final class AuctionDatabase implements HibernateDatabase {

    /** How many offers a page has. */
    static final int PAGE = 14;

    /** As many as a menu has room for. */
    private static final int MAX_KINDS = 30;

    private static final int AT_ONCE = 100;

    private static final List<OfferState> STANDING = List.of(OfferState.OPEN, OfferState.RESERVED);

    private final PluginDatabase database;
    private final Payouts payouts;
    private final Deliveries deliveries;
    private final String server;

    /** Key of the bank of this server or group (ADR-074): the offers are seen where the bank is. */
    private final String scope;

    private final AuctionConfig.Offers limits;
    private final Clock clock;

    /**
     * @param payouts in the same database; its server and key are those of the offers
     * @param deliveries into the storages of this server or group
     */
    public AuctionDatabase(
            PluginDatabase database, Payouts payouts, Deliveries deliveries, AuctionConfig.Offers limits, Clock clock) {
        this.database = database;
        this.payouts = payouts;
        this.deliveries = deliveries;
        this.server = payouts.server();
        this.scope = payouts.scope();
        this.limits = limits;
        this.clock = clock;
    }

    /** @param hasMore whether there is another page */
    public record Page(List<Offer> offers, boolean hasMore) {}

    /** @param id a type of item; {@code offers} of it, the cheapest one for {@code price} */
    record Kind(String id, long offers, long price) {}

    @Override
    public HibernateConnection getHibernateConnection() {
        return this.database.getHibernateConnection();
    }

    @Override
    public Executor getExecutor() {
        return this.database.getExecutor();
    }

    /** Whether the database was there at the last look. */
    boolean isAvailable() {
        return getHibernateConnection().isConnected();
    }

    // region Looking
    public CompletableFuture<Page> page(OfferQuery query) {
        return supplyAsync("look for offers", session -> {
            String hql = "FROM SQLOffer row WHERE row.scope = :scope AND row.state = :open AND row.expires > :now"
                    + (query.kind() == null ? "" : " AND row.kind = :kind")
                    + (query.text() == null ? "" : " AND LOCATE(:text, row.search) > 0")
                    + " ORDER BY " + query.sort().order();
            SelectionQuery<SQLOffer> rows = session.createSelectionQuery(hql, SQLOffer.class)
                    .setParameter("scope", this.scope)
                    .setParameter("open", OfferState.OPEN)
                    .setParameter("now", now())
                    .setFirstResult(query.page() * PAGE)
                    .setMaxResults(PAGE + 1);
            if (query.kind() != null) rows.setParameter("kind", query.kind());
            if (query.text() != null) rows.setParameter("text", query.text());
            List<SQLOffer> found = rows.list();
            return new Page(readable(found.stream().limit(PAGE).toList()), found.size() > PAGE);
        });
    }

    /** What there is, the most frequent first. */
    CompletableFuture<List<Kind>> kinds() {
        return supplyAsync(
                "look for kinds of offers",
                session -> session
                        .createSelectionQuery(
                                "SELECT row.kind, COUNT(*), MIN(row.price) FROM SQLOffer row"
                                        + " WHERE row.scope = :scope AND row.state = :open AND row.expires > :now"
                                        + " GROUP BY row.kind ORDER BY COUNT(*) DESC, row.kind",
                                Object[].class)
                        .setParameter("scope", this.scope)
                        .setParameter("open", OfferState.OPEN)
                        .setParameter("now", now())
                        .setMaxResults(MAX_KINDS)
                        .list()
                        .stream()
                        .map(row -> new Kind((String) row[0], (Long) row[1], (Long) row[2]))
                        .toList());
    }

    /** Those that stand, oldest first. */
    public CompletableFuture<List<Offer>> of(UUID seller) {
        return supplyAsync(
                "look for the offers of " + seller,
                session -> readable(session.createSelectionQuery(
                                "FROM SQLOffer row WHERE row.scope = :scope AND row.seller = :seller"
                                        + " AND row.state IN :standing ORDER BY row.created",
                                SQLOffer.class)
                        .setParameter("scope", this.scope)
                        .setParameter("seller", seller.toString())
                        .setParameterList("standing", STANDING)
                        .list()));
    }

    private List<Offer> readable(List<SQLOffer> rows) {
        List<Offer> offers = new ArrayList<>();
        for (SQLOffer row : rows) {
            try {
                offers.add(Offer.of(row));
            } catch (StoredItems.UnreadableException problem) {
                getHibernateConnection()
                        .getLogger()
                        .log(Level.WARNING, "Cannot read the item of offer " + row.getId(), problem);
            }
        }
        return offers;
    }
    // endregion

    // region Selling
    /**
     * Puts an item up. It can be done again with the same consignment, on every server and also long after the offer is over.
     *
     * @return false if the seller has too many offers: then the item is in the storage
     */
    public CompletableFuture<Boolean> put(Consignment consignment) {
        return supplyAsync("put up an offer of " + consignment.seller(), session -> {
            SQLOffer known = session.find(
                    SQLOffer.class,
                    new SQLOffer.Key(this.scope, consignment.id().toString()));
            if (known != null) return known.getState() != OfferState.REFUSED;
            SQLOffer row = consignment.toRow();
            row.setScope(this.scope);
            row.setFee(this.limits.fee(row.getPrice()));
            row.setCreated(now());
            row.setExpires(now().plus(this.limits.duration()));
            row.setServer(this.server);
            row.setState(OfferState.OPEN);
            boolean isAccepted = standing(session, row.getSeller()) < this.limits.maxPerPlayer();
            if (!isAccepted) giveBack(session, row, OfferState.REFUSED);
            session.persist(row);
            return isAccepted;
        });
    }

    private long standing(Session session, String seller) {
        return session.createSelectionQuery(
                        "SELECT COUNT(*) FROM SQLOffer row WHERE row.scope = :scope AND row.seller = :seller"
                                + " AND row.state IN :standing",
                        Long.class)
                .setParameter("scope", this.scope)
                .setParameter("seller", seller)
                .setParameterList("standing", STANDING)
                .getSingleResult();
    }

    /** @return false if it is not there any more or somebody is paying for it */
    public CompletableFuture<Boolean> withdraw(UUID offer, UUID seller) {
        return end(offer, row -> row.getSeller().equals(seller.toString()), OfferState.WITHDRAWN);
    }

    /** By an admin; otherwise like {@link #withdraw}. */
    public CompletableFuture<Boolean> remove(UUID offer) {
        return end(offer, row -> true, OfferState.REMOVED);
    }

    private CompletableFuture<Boolean> end(UUID offer, Predicate<SQLOffer> isAllowed, OfferState state) {
        return supplyAsync("end the offer " + offer, session -> {
            Optional<SQLOffer> row = lock(session, offer)
                    .filter(found -> found.getState() == OfferState.OPEN)
                    .filter(isAllowed);
            row.ifPresent(found -> giveBack(session, found, state));
            return row.isPresent();
        });
    }

    /**
     * Gives back what nobody has bought in time, of the offers from this server: the item goes back to the storage it came
     * from, which other servers of the bank may not have. @return how many
     */
    public CompletableFuture<Integer> expire() {
        return supplyAsync("end old offers", session -> {
            List<String> old = session.createSelectionQuery(
                            "SELECT row.id FROM SQLOffer row WHERE row.scope = :scope AND row.server = :server"
                                    + " AND row.state = :open AND row.expires <= :now",
                            String.class)
                    .setParameter("scope", this.scope)
                    .setParameter("server", this.server)
                    .setParameter("open", OfferState.OPEN)
                    .setParameter("now", now())
                    .setMaxResults(AT_ONCE)
                    .list();
            int ended = 0;
            // Sorted: two servers that lock several rows must take them in the same order
            for (String id : old.stream().sorted().toList()) {
                SQLOffer row = lock(session, UUID.fromString(id))
                        .filter(found -> found.getState() == OfferState.OPEN)
                        .orElse(null);
                if (row == null) continue;
                giveBack(session, row, OfferState.EXPIRED);
                ended++;
            }
            return ended;
        });
    }

    private void giveBack(Session session, SQLOffer row, OfferState state) {
        this.deliveries.add(
                session, UUID.fromString(row.getSeller()), row.getBase(), row.getItem(), "auction:back:" + row.getId());
        row.setItem(null);
        row.setState(state);
    }
    // endregion

    // region Buying
    /**
     * Holds an offer for a buyer until it is paid.
     *
     * @return false if it is not there any more
     */
    public CompletableFuture<Boolean> reserve(Purchase purchase) {
        return supplyAsync("reserve an offer for " + purchase.buyer(), session -> {
            SQLOffer row = lock(session, purchase.offer()).orElse(null);
            if (row == null
                    || row.getState() != OfferState.OPEN
                    || !row.getExpires().isAfter(now())
                    || row.getSeller().equals(purchase.buyer().toString())
                    || row.getPrice() != purchase.price()) {
                return false;
            }
            row.setState(OfferState.RESERVED);
            row.setPurchase(purchase.id().toString());
            row.setBuyer(purchase.buyer().toString());
            row.setBuyerName(purchase.buyerName());
            row.setBuyerBase(purchase.base());
            row.setBuyerServer(this.server);
            return true;
        });
    }

    /** Whether the offer is still held for this purchase. */
    CompletableFuture<Boolean> isReserved(Purchase purchase) {
        return supplyAsync(
                "look for a purchase", session -> find(session, purchase).isPresent());
    }

    /** It is paid: the item goes to the buyer and the money to the seller. */
    public CompletableFuture<Void> finish(Purchase purchase) {
        return change("finish a purchase", purchase, (session, row) -> {
            this.deliveries.add(
                    session, purchase.buyer(), purchase.base(), row.getItem(), "auction:sold:" + row.getId());
            this.payouts.add(
                    session,
                    UUID.fromString(row.getSeller()),
                    row.getPrice() - row.getFee(),
                    "auction sale",
                    "space:auction:sale:" + row.getId(),
                    row.getServer());
            row.setItem(null);
            row.setState(OfferState.SOLD);
        });
    }

    /** It is not paid: everybody can buy the offer again. */
    public CompletableFuture<Void> release(Purchase purchase) {
        return change("release an offer", purchase, (session, row) -> {
            row.setState(OfferState.OPEN);
            row.setPurchase(null);
            row.setBuyer(null);
            row.setBuyerName(null);
            row.setBuyerBase(null);
            row.setBuyerServer(null);
        });
    }

    /** Purchases on this server that nobody has finished yet, with their offers. */
    public CompletableFuture<List<Purchase>> unfinished() {
        return supplyAsync(
                "look for unfinished purchases",
                session -> session
                        .createSelectionQuery(
                                "FROM SQLOffer row WHERE row.scope = :scope AND row.state = :reserved"
                                        + " AND row.buyerServer = :server",
                                SQLOffer.class)
                        .setParameter("scope", this.scope)
                        .setParameter("reserved", OfferState.RESERVED)
                        .setParameter("server", this.server)
                        .setMaxResults(AT_ONCE)
                        .list()
                        .stream()
                        .map(row -> new Purchase(
                                UUID.fromString(row.getPurchase()),
                                UUID.fromString(row.getId()),
                                UUID.fromString(row.getBuyer()),
                                row.getBuyerName(),
                                row.getBuyerBase(),
                                row.getPrice()))
                        .toList());
    }

    private interface Change {
        void apply(Session session, SQLOffer row);
    }

    /** Nothing happens if it was done before. */
    private CompletableFuture<Void> change(String action, Purchase purchase, Change change) {
        return supplyAsync(action, session -> {
            find(session, purchase).ifPresent(row -> change.apply(session, row));
            return null;
        });
    }

    private Optional<SQLOffer> find(Session session, Purchase purchase) {
        return lock(session, purchase.offer())
                .filter(row -> row.getState() == OfferState.RESERVED)
                .filter(row -> purchase.id().toString().equals(row.getPurchase()));
    }
    // endregion

    /**
     * Until the end of the transaction. Always by the id: rows that are found and locked by another index can lead to
     * deadlocks.
     */
    private Optional<SQLOffer> lock(Session session, UUID offer) {
        return session.createSelectionQuery(
                        "FROM SQLOffer row WHERE row.scope = :scope AND row.id = :id", SQLOffer.class)
                .setParameter("scope", this.scope)
                .setParameter("id", offer.toString())
                .setLockMode(LockModeType.PESSIMISTIC_WRITE)
                .uniqueResultOptional();
    }

    private Instant now() {
        return this.clock.instant();
    }
}
