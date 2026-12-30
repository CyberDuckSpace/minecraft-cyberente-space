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
package de.datenente.cyberente.space.shop;

import de.datenente.cyberente.hibernate.PluginDatabase;
import de.datenente.cyberente.utils.hibernate.HibernateConnection;
import de.datenente.cyberente.utils.hibernate.HibernateDatabase;
import jakarta.persistence.LockModeType;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.function.Supplier;
import org.hibernate.Session;

/** The {@link SalesBook} in the database. The row of the day is locked first, so two servers never pass the limit. */
public final class SalesDatabase implements HibernateDatabase, SalesBook {

    /** For {@code Databases#openFor}. */
    public static final List<Class<?>> ENTITIES = List.of(SQLSale.class, SQLSaleDay.class);

    private final Supplier<PluginDatabase> database;

    /** Key of the missions of this server or group, the shop counts to them (ADR-074). */
    private final String scope;

    /**
     * @param database with {@link #ENTITIES}; asked when it is needed
     * @param scope from {@code DataScopes}, for {@code missions}
     */
    public SalesDatabase(Supplier<PluginDatabase> database, String scope) {
        this.database = database;
        this.scope = scope;
    }

    @Override
    public HibernateConnection getHibernateConnection() {
        return this.database.get().getHibernateConnection();
    }

    @Override
    public Executor getExecutor() {
        return this.database.get().getExecutor();
    }

    @Override
    public boolean isAvailable() {
        return getHibernateConnection().isConnected();
    }

    @Override
    public CompletableFuture<Long> earned(UUID player, LocalDate day) {
        return supplyAsync(
                "read what " + player + " has sold",
                session -> session.createSelectionQuery(
                                "SELECT row.earned FROM SQLSaleDay row"
                                        + " WHERE row.scope = :scope AND row.playerUuid = :player"
                                        + " AND row.saleDay = :day",
                                Long.class)
                        .setParameter("scope", this.scope)
                        .setParameter("player", player.toString())
                        .setParameter("day", day.toString())
                        .uniqueResultOptional()
                        .orElse(0L));
    }

    @Override
    public CompletableFuture<Entry> reserve(UUID player, LocalDate day, long price, String key, long limit) {
        return supplyAsync("write down a sale of " + player, session -> {
            session.createNativeMutationQuery(
                            "INSERT INTO " + SQLSaleDay.TABLE + " (scope, playerUuid, saleDay, earned)"
                                    + " VALUES (:scope, :player, :day, 0) ON DUPLICATE KEY UPDATE earned = earned")
                    .setParameter("scope", this.scope)
                    .setParameter("player", player.toString())
                    .setParameter("day", day.toString())
                    .executeUpdate();
            SQLSaleDay row = lock(session, player.toString(), day.toString());
            SQLSale known = find(session, key).orElse(null);
            if (known != null) return new Entry(!known.isTakenBack(), row.getEarned());
            if (row.getEarned() + price > limit) return new Entry(false, row.getEarned());
            session.persist(new SQLSale(this.scope, key, player, day, price));
            row.setEarned(row.getEarned() + price);
            return new Entry(true, row.getEarned());
        });
    }

    @Override
    public CompletableFuture<Long> takeBack(String key) {
        return supplyAsync("take back the sale " + key, session -> {
            SQLSale sale = find(session, key).orElseThrow();
            SQLSaleDay row = lock(session, sale.getPlayerUuid(), sale.getSaleDay());
            // Another try can have been faster
            session.refresh(sale, LockModeType.PESSIMISTIC_WRITE);
            if (!sale.isTakenBack()) {
                sale.setTakenBack(true);
                row.setEarned(row.getEarned() - sale.getPrice());
            }
            return row.getEarned();
        });
    }

    /** Until the end of the transaction. */
    private SQLSaleDay lock(Session session, String player, String day) {
        return session.createSelectionQuery(
                        "FROM SQLSaleDay row WHERE row.scope = :scope AND row.playerUuid = :player"
                                + " AND row.saleDay = :day",
                        SQLSaleDay.class)
                .setParameter("scope", this.scope)
                .setParameter("player", player)
                .setParameter("day", day)
                .setLockMode(LockModeType.PESSIMISTIC_WRITE)
                .getSingleResult();
    }

    private Optional<SQLSale> find(Session session, String key) {
        return session.createSelectionQuery(
                        "FROM SQLSale row WHERE row.scope = :scope AND row.saleKey = :key", SQLSale.class)
                .setParameter("scope", this.scope)
                .setParameter("key", key)
                .uniqueResultOptional();
    }
}
