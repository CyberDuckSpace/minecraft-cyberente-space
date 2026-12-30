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
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.payments.Cashier;
import de.datenente.cyberente.space.payments.Cashier.Charge;
import de.datenente.cyberente.space.payments.Cashier.Outcome;
import de.datenente.cyberente.space.payments.Cashier.Receipt;
import de.datenente.cyberente.space.payments.Cashier.Reservation;
import de.datenente.cyberente.space.stationchest.SQLChestPayment.State;
import de.datenente.cyberente.utils.hibernate.HibernateConnection;
import de.datenente.cyberente.utils.hibernate.HibernateDatabase;
import jakarta.persistence.LockModeType;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.logging.Logger;
import org.hibernate.Session;
import org.hibernate.query.SelectionQuery;

/**
 * Gives back what players were paying for more room while a crash or an update came in between: nothing is sold any more. What
 * a station had got before stays recorded in {@link SQLStationChest}.
 */
public final class ChestRefunds implements HibernateDatabase {

    /** Of the bookings, also of those before. */
    private static final String REASON = "space station chest";

    private static final String BACK = ":back";
    private static final Duration PERIOD = Duration.ofSeconds(30);

    private final Logger logger;
    private final PluginDatabase database;
    private final String server;
    private final Cashier cashier;

    /**
     * @param server the id of this server in the database: each one cares for its own payments. The table is not per
     *     server or group (ADR-074): it is only read to give back what is left from before.
     */
    public ChestRefunds(Logger logger, PluginDatabase database, String server, Cashier cashier) {
        this.logger = logger;
        this.database = database;
        this.server = server;
        this.cashier = cashier;
    }

    @Override
    public HibernateConnection getHibernateConnection() {
        return this.database.getHibernateConnection();
    }

    @Override
    public Executor getExecutor() {
        return this.database.getExecutor();
    }

    /** Also while the chest is switched off. Ends once nothing is open: nobody pays any more. */
    void start(TaskScheduler scheduler) {
        scheduler.runAsyncTimer(
                task -> goOn().thenAccept(isDone -> {
                    if (isDone) task.cancel();
                }),
                Duration.ofSeconds(1),
                PERIOD);
    }

    /** Never fails. @return whether nothing was open any more */
    public CompletableFuture<Boolean> goOn() {
        if (!getHibernateConnection().isConnected()) return CompletableFuture.completedFuture(false);
        return open().thenCompose(open -> CompletableFuture.allOf(
                                open.stream().map(this::giveBack).toArray(CompletableFuture<?>[]::new))
                        .thenApply(ignored -> open.isEmpty()))
                .exceptionally(error -> false);
    }

    /**
     * Nobody knows whether the money was taken. Asking for it once more with the same key takes it at most once, so afterwards
     * it is certain: then all of it goes back. Whoever has too little by now has not paid.
     */
    private CompletableFuture<Receipt> giveBack(Charge charge) {
        return this.cashier
                .charge(charge, new Reservation() {
                    @Override
                    public CompletableFuture<Boolean> reserve() {
                        return isOpen(charge);
                    }

                    @Override
                    public CompletableFuture<?> finish() {
                        return end(charge, charge.amount());
                    }

                    @Override
                    public CompletableFuture<?> takeBack() {
                        return end(charge, 0);
                    }
                })
                .thenApply(receipt -> {
                    if (receipt.outcome() == Outcome.PAID) {
                        this.logger.info("Gave back " + charge.amount() + " that " + charge.player()
                                + " was paying for a station chest: its room is free now");
                        this.cashier.payOut();
                    }
                    return receipt;
                });
    }

    // region Database
    private CompletableFuture<List<Charge>> open() {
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
                        .map(row -> new Charge(
                                UUID.fromString(row.getPlayerUuid()), row.getAmount(), REASON, row.getPayKey()))
                        .toList());
    }

    private CompletableFuture<Boolean> isOpen(Charge charge) {
        return supplyAsync(
                "look at a payment for a station chest",
                session -> query(session, charge).getSingleResult().getState() == State.OPEN);
    }

    /** @param back what the player gets */
    private CompletableFuture<Void> end(Charge charge, long back) {
        return supplyAsync("give back a payment for a station chest", session -> {
            SQLChestPayment row = query(session, charge)
                    .setLockMode(LockModeType.PESSIMISTIC_WRITE)
                    .getSingleResult();
            if (row.getState() != State.OPEN) return null;
            row.setState(State.REFUSED);
            this.cashier.payouts().add(session, charge.player(), back, REASON, charge.key() + BACK);
            return null;
        });
    }

    private static SelectionQuery<SQLChestPayment> query(Session session, Charge charge) {
        return session.createSelectionQuery("FROM SQLChestPayment row WHERE row.payKey = :key", SQLChestPayment.class)
                .setParameter("key", charge.key());
    }
    // endregion
}
