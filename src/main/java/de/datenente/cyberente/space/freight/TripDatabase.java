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
package de.datenente.cyberente.space.freight;

import de.datenente.cyberente.hibernate.PluginDatabase;
import de.datenente.cyberente.hibernate.Transactions;
import de.datenente.cyberente.space.auction.AuctionConfig;
import de.datenente.cyberente.space.payments.Payouts;
import de.datenente.cyberente.space.storage.CrateStorage;
import de.datenente.cyberente.utils.hibernate.DatabaseUnavailableException;
import de.datenente.cyberente.utils.hibernate.HibernateConnection;
import de.datenente.cyberente.utils.hibernate.HibernateDatabase;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.concurrent.RejectedExecutionException;
import java.util.function.Function;
import java.util.logging.Level;
import org.hibernate.Session;

/**
 * Accepting orders and bringing the goods. The goods stay in the sealed crate in the database the whole way, the ship only
 * has its name in the order: so nothing can be lost, stolen or mixed up on the way, whatever happens to ship, carrier or
 * server.
 */
public final class TripDatabase implements HibernateDatabase {

    /** How many orders a page has. */
    static final int PAGE = 14;

    private final PluginDatabase database;
    private final String server;
    private final AuctionConfig.Orders limits;
    private final Clock clock;

    /** @param server the name of this server in the database */
    public TripDatabase(PluginDatabase database, String server, AuctionConfig.Orders limits, Clock clock) {
        this.database = database;
        this.server = server;
        this.limits = limits;
        this.clock = clock;
    }

    /** What came of accepting an order. */
    public enum Acceptance {
        ACCEPTED,
        /** The player has another one. */
        BUSY,
        GONE
    }

    /** @param hasMore whether there is another page */
    public record Page(List<Order> orders, boolean hasMore) {}

    @Override
    public HibernateConnection getHibernateConnection() {
        return this.database.getHibernateConnection();
    }

    @Override
    public Executor getExecutor() {
        return this.database.getExecutor();
    }

    // region Looking
    /** Those that can be accepted on this server, the best paid first. */
    public CompletableFuture<Page> page(int page) {
        return supplyAsync("look for orders", session -> {
            List<Order> found = session
                    .createSelectionQuery(
                            "FROM SQLOrder row WHERE row.server = :server AND row.state = :open"
                                    + " ORDER BY row.wage DESC, row.id",
                            SQLOrder.class)
                    .setParameter("server", this.server)
                    .setParameter("open", OrderState.OPEN)
                    .setFirstResult(page * PAGE)
                    .setMaxResults(PAGE + 1)
                    .list()
                    .stream()
                    .flatMap(row -> order(session, row).stream())
                    .toList();
            return new Page(found.stream().limit(PAGE).toList(), found.size() > PAGE);
        });
    }

    /** The order this player has accepted on this server. */
    public CompletableFuture<Optional<Order>> of(UUID carrier) {
        return supplyAsync(
                "look for the order of " + carrier,
                session -> session.createSelectionQuery(
                                "FROM SQLOrder row WHERE row.activeCarrier = :carrier AND row.server = :server",
                                SQLOrder.class)
                        .setParameter("carrier", carrier.toString())
                        .setParameter("server", this.server)
                        .uniqueResultOptional()
                        .flatMap(row -> order(session, row)));
    }

    /** Empty if it has just ended together with its crate. */
    private static Optional<Order> order(Session session, SQLOrder row) {
        return Optional.ofNullable(session.find(SQLCrate.class, row.getCrate()))
                .map(crate -> Order.of(row, Crate.of(crate)));
    }
    // endregion

    // region Accepting
    /**
     * Of many who want the same order one gets it. The database allows each carrier one order, over all servers; the update
     * leaves it at that instead of failing.
     */
    public CompletableFuture<Acceptance> accept(UUID order, UUID carrier, String name) {
        return supplyRepeatedly("accept an order for " + carrier, session -> {
            session.createNativeMutationQuery("UPDATE IGNORE " + SQLOrder.TABLE
                            + " SET state = 'ACCEPTED', carrier = :carrier, activeCarrier = :carrier,"
                            + " carrierName = :name, deadline = :deadline, ship = NULL"
                            + " WHERE id = :id AND state = 'OPEN' AND owner <> :carrier AND server = :server")
                    .setParameter("carrier", carrier.toString())
                    .setParameter("name", name)
                    .setParameter("deadline", this.clock.instant().plus(this.limits.duration()), Instant.class)
                    .setParameter("id", order.toString())
                    .setParameter("server", this.server)
                    .executeUpdate();
            SQLOrder row = Orders.lock(session, order).orElse(null);
            if (row == null) return Acceptance.GONE;
            if (carrier.toString().equals(row.getActiveCarrier())) return Acceptance.ACCEPTED;
            boolean isStillOpen =
                    row.getState() == OrderState.OPEN && !row.getOwner().equals(carrier.toString());
            return isStillOpen ? Acceptance.BUSY : Acceptance.GONE;
        });
    }

    /** Several who accept at the same moment can block each other in the database; it then stops one, who tries again. */
    private <T> CompletableFuture<T> supplyRepeatedly(String action, Function<Session, T> work) {
        Transactions transactions = new Transactions(getHibernateConnection());
        try {
            return CompletableFuture.supplyAsync(() -> transactions.run(work), getExecutor())
                    .whenComplete((result, failure) -> {
                        if (failure == null) return;
                        getHibernateConnection()
                                .getLogger()
                                .log(Level.WARNING, "Could not " + action, HibernateDatabase.unwrap(failure));
                    });
        } catch (RejectedExecutionException ex) {
            return CompletableFuture.failedFuture(new DatabaseUnavailableException("Database is closed.", ex));
        }
    }

    /** @return false if the player does not have it (any more) */
    public CompletableFuture<Boolean> giveUp(UUID order, UUID carrier) {
        return supplyAsync("give up an order of " + carrier, session -> {
            Optional<SQLOrder> row = accepted(session, order, carrier);
            row.ifPresent(Orders::free);
            return row.isPresent();
        });
    }

    /** Orders on this server whose time is over can be accepted by others. @return who had them */
    public CompletableFuture<List<UUID>> freeLate() {
        return supplyAsync(
                "free late orders",
                session -> session
                        .createSelectionQuery(
                                "SELECT row.id FROM SQLOrder row WHERE row.server = :server AND row.state = :accepted"
                                        + " AND row.deadline <= :now",
                                String.class)
                        .setParameter("server", this.server)
                        .setParameter("accepted", OrderState.ACCEPTED)
                        .setParameter("now", this.clock.instant())
                        .list()
                        .stream()
                        // Two that lock several rows must take them in the same order
                        .sorted()
                        .flatMap(id -> Orders.lock(session, UUID.fromString(id)).stream())
                        .filter(row -> row.getState() == OrderState.ACCEPTED && isLate(row))
                        .map(row -> {
                            UUID carrier = UUID.fromString(row.getCarrier());
                            Orders.free(row);
                            return carrier;
                        })
                        .toList());
    }

    private boolean isLate(SQLOrder row) {
        return !row.getDeadline().isAfter(this.clock.instant());
    }
    // endregion

    // region Transport
    /** The goods are in this freighter from now on. @return false if the player does not have the order (any more) */
    public CompletableFuture<Boolean> load(UUID order, UUID carrier, UUID ship) {
        return supplyAsync("load the goods of an order for " + carrier, session -> {
            Optional<SQLOrder> row = accepted(session, order, carrier).filter(found -> !isLate(found));
            row.ifPresent(found -> found.setShip(ship.toString()));
            return row.isPresent();
        });
    }

    /**
     * The goods go into the storage of the customer and the wage to the carrier.
     *
     * @return false if the player does not have the order or it is not in this freighter (any more)
     */
    public CompletableFuture<Boolean> deliver(UUID order, UUID carrier, UUID ship) {
        return supplyAsync("deliver the goods of an order for " + carrier, session -> {
            SQLOrder row = accepted(session, order, carrier)
                    .filter(found -> !isLate(found) && ship.toString().equals(found.getShip()))
                    .orElse(null);
            if (row == null) return false;
            boolean isMoved = CrateStorage.moveOut(
                    session,
                    UUID.fromString(row.getOwner()),
                    UUID.fromString(row.getCrate()),
                    row.getBase(),
                    "freight:delivered:" + row.getId());
            if (!isMoved) return false;
            Payouts.add(
                    session,
                    carrier,
                    row.getWage(),
                    "pickup order wage",
                    "space:freight:wage:" + row.getId(),
                    row.getServer());
            Orders.end(row, OrderState.DELIVERED);
            return true;
        });
    }

    private static Optional<SQLOrder> accepted(Session session, UUID order, UUID carrier) {
        return Orders.lock(session, order)
                .filter(row -> row.getState() == OrderState.ACCEPTED)
                .filter(row -> carrier.toString().equals(row.getCarrier()));
    }
    // endregion
}
