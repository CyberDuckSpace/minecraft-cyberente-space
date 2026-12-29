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
package de.datenente.cyberente.space.stationchest;

import de.datenente.cyberente.hibernate.PluginDatabase;
import de.datenente.cyberente.space.payments.Payouts;
import de.datenente.cyberente.space.stationchest.SQLChestPayment.State;
import de.datenente.cyberente.space.storage.Growth;
import de.datenente.cyberente.utils.hibernate.HibernateConnection;
import de.datenente.cyberente.utils.hibernate.HibernateDatabase;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import org.hibernate.Session;
import org.hibernate.query.SelectionQuery;

/** What was paid for the chests of the stations, in the database. The three steps of {@code Cashier}. */
public final class ChestFunds implements HibernateDatabase {

    private final PluginDatabase database;
    private final String server;
    private final Growth growth;

    /** @param server the name of this server in the database */
    public ChestFunds(PluginDatabase database, String server, Growth growth) {
        this.database = database;
        this.server = server;
        this.growth = growth;
    }

    @Override
    public HibernateConnection getHibernateConnection() {
        return this.database.getHibernateConnection();
    }

    @Override
    public Executor getExecutor() {
        return this.database.getExecutor();
    }

    boolean isAvailable() {
        return getHibernateConnection().isConnected();
    }

    /** @return false if it is over already */
    public CompletableFuture<Boolean> reserve(ChestPayment payment) {
        return supplyAsync("write down a payment for the chest of " + payment.base(), session -> {
            Optional<SQLChestPayment> known = query(session, payment).uniqueResultOptional();
            if (known.isPresent()) return known.get().getState() == State.OPEN;
            session.persist(new SQLChestPayment(payment, this.server));
            return true;
        });
    }

    /** The money is there: the station gets what it is enough for. */
    CompletableFuture<Void> finish(ChestPayment payment) {
        return supplyAsync("count a payment for the chest of " + payment.base(), session -> {
            PageKey first = new PageKey(payment.base(), ChestDatabase.FIRST_PAGE);
            ChestDatabase.create(session, first);
            // All payments for a station wait here
            SQLStationChest chest = ChestDatabase.lock(session, first).orElseThrow();
            SQLChestPayment row = lock(session, payment);
            if (row.getState() != State.OPEN) return null;
            row.setState(State.PAID);
            Funding.Paid paid =
                    new Funding(sizes(session, payment.base()), chest.getPaid()).pay(this.growth, payment.amount());
            chest.setPaid(paid.now().paid());
            grow(session, payment.base(), paid.now().sizes());
            Payouts.add(
                    session,
                    payment.player(),
                    paid.refund(),
                    ChestPayment.REASON,
                    payment.key() + ":back",
                    this.server);
            return null;
        });
    }

    CompletableFuture<Void> takeBack(ChestPayment payment) {
        return supplyAsync("take back a payment for the chest of " + payment.base(), session -> {
            SQLChestPayment row = lock(session, payment);
            if (row.getState() == State.OPEN) row.setState(State.REFUSED);
            return null;
        });
    }

    /** Payments of this server that a crash or a lost database has interrupted. */
    public CompletableFuture<List<ChestPayment>> unfinished() {
        return supplyAsync(
                "look for open payments for station chests",
                session -> session
                        .createSelectionQuery(
                                "FROM SQLChestPayment row WHERE row.server = :server AND row.state = :open",
                                SQLChestPayment.class)
                        .setParameter("server", this.server)
                        .setParameter("open", State.OPEN)
                        .list()
                        .stream()
                        .map(SQLChestPayment::payment)
                        .toList());
    }

    private static SortedMap<Integer, Integer> sizes(Session session, String base) {
        SortedMap<Integer, Integer> sizes = new TreeMap<>();
        session.createSelectionQuery("FROM SQLStationChest row WHERE row.base = :base", SQLStationChest.class)
                .setParameter("base", base)
                .setLockMode(LockModeType.PESSIMISTIC_WRITE)
                .list()
                .forEach(row -> sizes.put(row.getPageNumber(), row.getSlots()));
        return sizes;
    }

    private static void grow(Session session, String base, SortedMap<Integer, Integer> sizes) {
        sizes.forEach((number, slots) -> {
            PageKey key = new PageKey(base, number);
            ChestDatabase.insert(session, key);
            SQLStationChest row = ChestDatabase.lock(session, key).orElseThrow();
            if (row.getSlots() >= slots) return;
            row.setSlots(slots);
            // Those who look into it see it
            row.setVersion(row.getVersion() + 1);
        });
    }

    private static SelectionQuery<SQLChestPayment> query(Session session, ChestPayment payment) {
        return session.createSelectionQuery("FROM SQLChestPayment row WHERE row.payKey = :key", SQLChestPayment.class)
                .setParameter("key", payment.key());
    }

    private static SQLChestPayment lock(Session session, ChestPayment payment) {
        return query(session, payment)
                .setLockMode(LockModeType.PESSIMISTIC_WRITE)
                .getSingleResult();
    }
}
