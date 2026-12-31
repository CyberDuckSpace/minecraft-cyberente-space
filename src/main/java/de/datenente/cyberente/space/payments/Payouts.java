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
package de.datenente.cyberente.space.payments;

import de.datenente.cyberente.hibernate.PluginDatabase;
import de.datenente.cyberente.utils.hibernate.HibernateConnection;
import de.datenente.cyberente.utils.hibernate.HibernateDatabase;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import org.hibernate.Session;

/**
 * Money that players have earned but do not have on their account yet. It is written down in the transaction that ends the
 * sale or the order; the {@link Cashier} pays it right after that, or later if something goes wrong. The accounts can be in
 * another database, so both cannot happen in one transaction.
 */
public final class Payouts implements HibernateDatabase {

    /**
     * One that is not paid.
     *
     * @param key also of the booking, so it is paid only once
     */
    record Payout(long id, UUID player, long amount, String reason, String key) {}

    private static final int AT_ONCE = 100;

    private final PluginDatabase database;
    private final String server;

    /** Key of the bank of this server or group (ADR-074). */
    private final String scope;

    /**
     * @param server the id of this server in the database
     * @param scope from {@code DataScopes}, for {@code bank}
     */
    public Payouts(PluginDatabase database, String server, String scope) {
        this.database = database;
        this.server = server;
        this.scope = scope;
    }

    /** The id of this server: it pays what it writes down. */
    public String server() {
        return this.server;
    }

    /** Key of the bank of this server or group, for everything with money of Space. */
    public String scope() {
        return this.scope;
    }

    @Override
    public HibernateConnection getHibernateConnection() {
        return this.database.getHibernateConnection();
    }

    @Override
    public Executor getExecutor() {
        return this.database.getExecutor();
    }

    /**
     * Part of the transaction of the caller. Nothing happens for an amount of 0 or if the key was used.
     *
     * @param reason for the log of the money
     * @param key see {@code MoneyService#deposit}
     */
    public void add(Session session, UUID player, long amount, String reason, String key) {
        add(session, player, amount, reason, key, this.server);
    }

    /** Like {@link #add(Session, UUID, long, String, String)}, paid by another server. */
    public void add(Session session, UUID player, long amount, String reason, String key, String server) {
        if (amount <= 0) return;
        session.createNativeMutationQuery("INSERT INTO " + SQLPayout.TABLE
                        + " (scope, payoutKey, playerUuid, amount, reason, server, isPaid)"
                        + " VALUES (:scope, :key, :player, :amount, :reason, :server, 0)"
                        + " ON DUPLICATE KEY UPDATE payoutKey = payoutKey")
                .setParameter("scope", this.scope)
                .setParameter("key", key)
                .setParameter("player", player.toString())
                .setParameter("amount", amount)
                .setParameter("reason", reason)
                .setParameter("server", server)
                .executeUpdate();
    }

    /** Those this server has to pay, oldest first. */
    CompletableFuture<List<Payout>> open() {
        return supplyAsync(
                "look for open payouts",
                session -> session
                        .createSelectionQuery(
                                "FROM SQLPayout row WHERE row.scope = :scope AND row.server = :server"
                                        + " AND row.isPaid = FALSE ORDER BY row.id",
                                SQLPayout.class)
                        .setParameter("scope", this.scope)
                        .setParameter("server", this.server)
                        .setMaxResults(AT_ONCE)
                        .list()
                        .stream()
                        .map(row -> new Payout(
                                row.getId(),
                                UUID.fromString(row.getPlayerUuid()),
                                row.getAmount(),
                                row.getReason(),
                                row.getPayoutKey()))
                        .toList());
    }

    /** The money is on the account. */
    CompletableFuture<Void> paid(Payout payout) {
        return supplyAsync("note the payout " + payout.key(), session -> {
            session.createMutationQuery(
                            "UPDATE SQLPayout row SET row.isPaid = TRUE WHERE row.scope = :scope AND row.id = :id")
                    .setParameter("scope", this.scope)
                    .setParameter("id", payout.id())
                    .executeUpdate();
            return null;
        });
    }
}
