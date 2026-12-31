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
import de.datenente.cyberente.space.storage.StoredItems;
import de.datenente.cyberente.utils.hibernate.DatabaseUnavailableException;
import de.datenente.cyberente.utils.hibernate.HibernateConnection;
import de.datenente.cyberente.utils.hibernate.HibernateDatabase;
import java.time.Clock;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.concurrent.RejectedExecutionException;
import java.util.function.Function;
import java.util.logging.Level;
import org.hibernate.Session;
import org.jspecify.annotations.Nullable;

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
    private final FreightRows rows;
    private final AuctionConfig.Orders limits;
    private final Clock clock;
    private final Function<BoxSize, byte[]> boxItem;

    /**
     * @param server the id of this server in the database
     * @param boxItem a cargo box as {@link StoredItems#write} makes it: the customer gets it back empty
     */
    public TripDatabase(
            PluginDatabase database,
            String server,
            FreightRows rows,
            AuctionConfig.Orders limits,
            Clock clock,
            Function<BoxSize, byte[]> boxItem) {
        this.database = database;
        this.server = server;
        this.rows = rows;
        this.limits = limits;
        this.clock = clock;
        this.boxItem = boxItem;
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
                            "FROM SQLOrder row WHERE row.scope = :scope AND row.server = :server"
                                    + " AND row.state = :open ORDER BY row.wage DESC, row.id",
                            SQLOrder.class)
                    .setParameter("scope", this.rows.scope())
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
                                "FROM SQLOrder row WHERE row.scope = :scope AND row.activeCarrier = :carrier"
                                        + " AND row.server = :server",
                                SQLOrder.class)
                        .setParameter("scope", this.rows.scope())
                        .setParameter("carrier", carrier.toString())
                        .setParameter("server", this.server)
                        .uniqueResultOptional()
                        .flatMap(row -> order(session, row)));
    }

    /** Empty if it has just ended together with its crate. */
    private Optional<Order> order(Session session, SQLOrder row) {
        return Optional.ofNullable(this.rows.crates().find(session, row.getCrate()))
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
            int accepted = session.createNativeMutationQuery("UPDATE IGNORE " + SQLOrder.TABLE
                            + " SET state = 'ACCEPTED', carrier = :carrier, activeCarrier = :carrier,"
                            + " carrierName = :name, ship = NULL"
                            + " WHERE scope = :scope AND id = :id AND state = 'OPEN' AND owner <> :carrier"
                            + " AND server = :server")
                    .setParameter("scope", this.rows.scope())
                    .setParameter("carrier", carrier.toString())
                    .setParameter("name", name)
                    .setParameter("id", order.toString())
                    .setParameter("server", this.server)
                    .executeUpdate();
            SQLOrder row = this.rows.orders().lock(session, order).orElse(null);
            if (row == null) return Acceptance.GONE;
            if (carrier.toString().equals(row.getActiveCarrier())) {
                // Asked again there is not more time
                if (accepted > 0) row.setDeadline(this.clock.instant().plus(this.limits.duration(row.getHours())));
                return Acceptance.ACCEPTED;
            }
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

    /**
     * Others can accept it again. If the player has taken a cargo box away already, the order has failed: the customer gets
     * wage and box back.
     *
     * @return false if the player does not have it (any more)
     */
    public CompletableFuture<Boolean> giveUp(UUID order, UUID carrier) {
        return supplyAsync("give up an order of " + carrier, session -> {
            Optional<SQLCargoBox> box = this.rows.boxes().lockOf(session, order);
            Optional<SQLOrder> row = accepted(session, order, carrier);
            row.ifPresent(found -> box.filter(taken -> taken.getHome() != null)
                    .ifPresentOrElse(taken -> fail(session, found, taken), () -> Orders.free(found)));
            return row.isPresent();
        });
    }

    private void fail(Session session, SQLOrder row, SQLCargoBox box) {
        this.rows.orders().refund(session, row);
        this.rows.boxes().bringBack(session, box, row, this.clock.instant());
    }

    /** @param box the cargo box that is back at its customer; null if it was a loading crate */
    public record Late(UUID carrier, @Nullable UUID box) {}

    /** Orders on this server whose time is over: with a cargo box they have failed, others can be accepted again. */
    public CompletableFuture<List<Late>> freeLate() {
        return supplyAsync(
                "free late orders",
                session -> session
                        .createSelectionQuery(
                                "SELECT row.id FROM SQLOrder row WHERE row.scope = :scope AND row.server = :server"
                                        + " AND row.state = :accepted AND row.deadline <= :now",
                                String.class)
                        .setParameter("scope", this.rows.scope())
                        .setParameter("server", this.server)
                        .setParameter("accepted", OrderState.ACCEPTED)
                        .setParameter("now", this.clock.instant())
                        .list()
                        .stream()
                        // Two that lock several rows must take them in the same order
                        .sorted()
                        .flatMap(id -> freeLate(session, UUID.fromString(id)).stream())
                        .toList());
    }

    private Optional<Late> freeLate(Session session, UUID order) {
        SQLCargoBox box = this.rows.boxes().lockOf(session, order).orElse(null);
        SQLOrder row = this.rows
                .orders()
                .lock(session, order)
                .filter(found -> found.getState() == OrderState.ACCEPTED && isLate(found))
                .orElse(null);
        if (row == null) return Optional.empty();
        UUID carrier = UUID.fromString(row.getCarrier());
        if (box == null) Orders.free(row);
        else fail(session, row, box);
        return Optional.of(new Late(carrier, box == null ? null : UUID.fromString(box.getId())));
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
     * @param ship null if the carrier has brought a cargo box without one
     * @return false if the player does not have the order or it is not in this freighter (any more)
     */
    public CompletableFuture<Boolean> deliver(UUID order, UUID carrier, @Nullable UUID ship) {
        String wanted = ship == null ? null : ship.toString();
        return supplyAsync("deliver the goods of an order for " + carrier, session -> {
            SQLCargoBox box = this.rows.boxes().lockOf(session, order).orElse(null);
            SQLOrder row = accepted(session, order, carrier)
                    .filter(found -> !isLate(found) && Objects.equals(wanted, found.getShip()))
                    .orElse(null);
            if (row == null || box == null && ship == null) return false;
            UUID owner = UUID.fromString(row.getOwner());
            boolean isMoved = this.rows
                    .storage()
                    .moveOut(
                            session,
                            owner,
                            UUID.fromString(row.getCrate()),
                            row.getBase(),
                            "freight:delivered:" + row.getId());
            if (!isMoved) return false;
            if (box != null) {
                this.rows
                        .deliveries()
                        .add(
                                session,
                                owner,
                                row.getBase(),
                                this.boxItem.apply(box.getSize()),
                                "freight:delivered-box:" + row.getId());
                this.rows.boxes().end(session, box, null, this.clock.instant());
            }
            this.rows
                    .orders()
                    .pay(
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

    private Optional<SQLOrder> accepted(Session session, UUID order, UUID carrier) {
        return this.rows
                .orders()
                .lock(session, order)
                .filter(row -> row.getState() == OrderState.ACCEPTED)
                .filter(row -> carrier.toString().equals(row.getCarrier()));
    }
    // endregion
}
