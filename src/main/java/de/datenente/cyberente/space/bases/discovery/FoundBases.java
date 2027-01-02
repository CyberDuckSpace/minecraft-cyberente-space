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
package de.datenente.cyberente.space.bases.discovery;

import de.datenente.cyberente.hibernate.PluginDatabase;
import de.datenente.cyberente.utils.hibernate.HibernateConnection;
import de.datenente.cyberente.utils.hibernate.HibernateDatabase;
import java.time.Instant;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.stream.Collectors;

/** Which bases the players have found, in the database. */
public final class FoundBases implements HibernateDatabase {

    private final PluginDatabase database;
    /** Key of the Space data of this server or group. */
    private final String scope;

    /** @param scope from {@code DataScopes}, for {@code space} */
    public FoundBases(PluginDatabase database, String scope) {
        this.database = database;
        this.scope = scope;
    }

    @Override
    public HibernateConnection getHibernateConnection() {
        return this.database.getHibernateConnection();
    }

    @Override
    public Executor getExecutor() {
        return this.database.getExecutor();
    }

    /** The ids of all that a player has found. */
    CompletableFuture<Set<String>> of(UUID player) {
        return supplyAsync(
                "read the bases " + player + " has found",
                session -> session.createSelectionQuery(
                                "SELECT row.baseId FROM SQLFoundBase row"
                                        + " WHERE row.scope = :scope AND row.playerUuid = :player",
                                String.class)
                        .setParameter("scope", this.scope)
                        .setParameter("player", player.toString())
                        .getResultStream()
                        .collect(Collectors.toUnmodifiableSet()));
    }

    /** Once is enough: the time of the first visit stays. */
    CompletableFuture<Void> add(UUID player, String base) {
        return supplyAsync("save that " + player + " has found " + base, session -> {
            // The other server may save the same one at the same moment
            session.createNativeMutationQuery("INSERT IGNORE INTO " + SQLFoundBase.TABLE
                            + " (scope, playerUuid, baseId, foundAt) VALUES (:scope, :player, :base, :now)")
                    .setParameter("scope", this.scope)
                    .setParameter("player", player.toString())
                    .setParameter("base", base)
                    .setParameter("now", Instant.now())
                    .executeUpdate();
            return null;
        });
    }

    void close() {
        this.database.close();
    }
}
