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
package de.datenente.cyberente.space.vehicles.backup;

import de.datenente.cyberente.hibernate.PluginDatabase;
import de.datenente.cyberente.utils.hibernate.HibernateConnection;
import de.datenente.cyberente.utils.hibernate.HibernateDatabase;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.function.LongSupplier;

/** The {@link VehicleBackup}s of this server. */
public final class BackupDatabase implements HibernateDatabase {

    private final PluginDatabase database;

    /** Key of the Space data of this server or group (ADR-074). */
    private final String scope;

    private final String server;
    private final LongSupplier clock;

    /**
     * @param scope from {@code DataScopes}, for {@code space}
     * @param server the id of this server in the database
     */
    public BackupDatabase(PluginDatabase database, String scope, String server, LongSupplier clock) {
        this.database = database;
        this.scope = scope;
        this.server = server;
        this.clock = clock;
    }

    @Override
    public HibernateConnection getHibernateConnection() {
        return this.database.getHibernateConnection();
    }

    @Override
    public Executor getExecutor() {
        return this.database.getExecutor();
    }

    CompletableFuture<Void> add(VehicleBackup backup) {
        return supplyAsync("save the backup of a vehicle", session -> {
            session.persist(new SQLVehicleBackup(this.scope, this.server, backup, this.clock.getAsLong()));
            return null;
        });
    }

    CompletableFuture<Void> remove(UUID backup) {
        return supplyAsync("remove the backup of a vehicle", session -> {
            session.createMutationQuery(
                            "DELETE FROM SQLVehicleBackup row WHERE row.scope = :scope" + " AND row.backupId = :backup")
                    .setParameter("scope", this.scope)
                    .setParameter("backup", backup.toString())
                    .executeUpdate();
            return null;
        });
    }

    /** All of this server. */
    CompletableFuture<List<VehicleBackup>> all() {
        return supplyAsync(
                "read the backups of the vehicles",
                session -> session
                        .createSelectionQuery(
                                "FROM SQLVehicleBackup row WHERE row.scope = :scope AND row.server = :server",
                                SQLVehicleBackup.class)
                        .setParameter("scope", this.scope)
                        .setParameter("server", this.server)
                        .list()
                        .stream()
                        .map(SQLVehicleBackup::backup)
                        .toList());
    }

    /** Those of these that are still there. */
    CompletableFuture<Set<String>> existing(Collection<String> backups) {
        if (backups.isEmpty()) return CompletableFuture.completedFuture(Set.of());
        return supplyAsync(
                "read the backups of the vehicles",
                session -> new HashSet<>(session.createSelectionQuery(
                                "SELECT row.backupId FROM SQLVehicleBackup row WHERE row.scope = :scope"
                                        + " AND row.backupId IN (:backups)",
                                String.class)
                        .setParameter("scope", this.scope)
                        .setParameterList("backups", backups)
                        .list()));
    }

    void close() {
        this.database.close();
    }
}
