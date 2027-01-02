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
import de.datenente.cyberente.space.auction.AuctionConfig;
import de.datenente.cyberente.space.storage.StoredItems;
import de.datenente.cyberente.utils.hibernate.HibernateConnection;
import de.datenente.cyberente.utils.hibernate.HibernateDatabase;
import jakarta.persistence.LockModeType;
import java.time.Clock;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.function.Function;
import org.hibernate.Session;
import org.jspecify.annotations.Nullable;

/**
 * Orders whose time is over: their goods arrive by themselves, whether nobody has accepted them or the carrier was too slow.
 * It all happens in the database, so crate, box, ship, customer and carrier can be anywhere or nowhere.
 */
public final class ArrivalDatabase implements HibernateDatabase {

    private final PluginDatabase database;
    private final String server;
    private final FreightRows rows;
    private final AuctionConfig.Orders limits;
    private final Clock clock;
    private final Handover handover;

    /**
     * @param server the id of this server in the database
     * @param boxItem a cargo box as {@link StoredItems#write} makes it: the customer gets it back empty
     */
    public ArrivalDatabase(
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
        this.handover = new Handover(rows, boxItem, clock);
    }

    /**
     * Goods that have just arrived.
     *
     * @param carrier who was too slow; null if nobody was on the way
     * @param refund what the customer gets back of the wage
     */
    public record Arrival(
            UUID crate,
            UUID customer,
            String customerName,
            @Nullable UUID carrier,
            long refund) {}

    /**
     * What a customer has to hear.
     *
     * @param base the station with the goods
     */
    public record News(String base, long refund) {}

    @Override
    public HibernateConnection getHibernateConnection() {
        return this.database.getHibernateConnection();
    }

    @Override
    public Executor getExecutor() {
        return this.database.getExecutor();
    }

    // region Arriving
    /** Orders of this server whose time is over, and those from before the update that have none yet. */
    public CompletableFuture<List<UUID>> due() {
        return supplyAsync(
                "look for orders whose time is over",
                session -> session
                        .createSelectionQuery(
                                "SELECT row.id FROM SQLOrder row WHERE row.scope = :scope AND row.server = :server"
                                        + " AND row.state IN (:open, :accepted)"
                                        + " AND (row.deadline IS NULL OR row.deadline <= :now)",
                                String.class)
                        .setParameter("scope", this.rows.scope())
                        .setParameter("server", this.server)
                        .setParameter("open", OrderState.OPEN)
                        .setParameter("accepted", OrderState.ACCEPTED)
                        .setParameter("now", this.clock.instant())
                        .list()
                        .stream()
                        .map(UUID::fromString)
                        .toList());
    }

    /**
     * The goods go into the storage of the customer, with a part of the wage. The order is looked at again with its lock: if
     * a carrier was faster, or another server, nothing happens. The time of an order from before the update begins.
     */
    public CompletableFuture<Optional<Arrival>> arrive(UUID order) {
        return supplyRepeatedly("let the goods of an order arrive", session -> {
            SQLCargoBox box = this.rows.boxes().lockOf(session, order).orElse(null);
            SQLOrder row = this.rows
                    .orders()
                    .lock(session, order)
                    .filter(found -> found.getState() == OrderState.OPEN || found.getState() == OrderState.ACCEPTED)
                    .orElse(null);
            if (row == null) return Optional.empty();
            if (row.getDeadline() == null) {
                row.setDeadline(this.clock.instant().plus(this.limits.duration(row.getHours())));
                return Optional.empty();
            }
            if (!Orders.isOver(row, this.clock.instant()) || !this.handover.bring(session, row, box)) {
                return Optional.empty();
            }
            return Optional.of(end(session, row));
        });
    }

    private Arrival end(Session session, SQLOrder row) {
        long refund = refund(row);
        UUID carrier = row.getState() == OrderState.ACCEPTED ? UUID.fromString(row.getCarrier()) : null;
        this.rows.orders().refund(session, row, refund);
        Orders.end(row, OrderState.DELIVERED);
        // Nobody has brought them: that is how the row tells it
        row.setCarrier(null);
        row.setUnheardBy(row.getOwner());
        return new Arrival(
                UUID.fromString(row.getCrate()), UUID.fromString(row.getOwner()), row.getOwnerName(), carrier, refund);
    }

    private long refund(SQLOrder row) {
        return row.getRefund() == null ? this.limits.refund(row.getHours(), row.getWage()) : row.getRefund();
    }
    // endregion

    /** What the customer has not heard yet, on whichever server it happened. It is given out only once. */
    public CompletableFuture<List<News>> news(UUID customer) {
        return supplyRepeatedly("look for news for " + customer, session -> {
            List<SQLOrder> unheard = session.createSelectionQuery(
                            "FROM SQLOrder row WHERE row.scope = :scope AND row.unheardBy = :customer", SQLOrder.class)
                    .setParameter("scope", this.rows.scope())
                    .setParameter("customer", customer.toString())
                    .setLockMode(LockModeType.PESSIMISTIC_WRITE)
                    .list();
            unheard.forEach(row -> row.setUnheardBy(null));
            return unheard.stream()
                    .map(row -> new News(row.getBase(), refund(row)))
                    .toList();
        });
    }
}
