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
package de.datenente.cyberente.space.vehicles.controls;

import de.datenente.cyberente.hibernate.PluginDatabase;
import de.datenente.cyberente.utils.hibernate.HibernateConnection;
import de.datenente.cyberente.utils.hibernate.HibernateDatabase;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

/** Keeps the {@link OwnControls} in the database that all servers share, per server or group (ADR-074). */
public final class ControlStorage implements HibernateDatabase {

    private final PluginDatabase database;

    /** Key of the Space data of this server or group. */
    private final String scope;

    /** @param scope from {@code DataScopes}, for {@code space} */
    public ControlStorage(PluginDatabase database, String scope) {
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

    public CompletableFuture<OwnControls> load(UUID player) {
        return supplyAsync("read the vehicle controls of " + player, session -> {
            SQLVehicleControls row =
                    session.find(SQLVehicleControls.class, new SQLVehicleControls.Key(this.scope, player.toString()));
            return row == null ? OwnControls.USUAL : OwnControls.read(row.getControls());
        });
    }

    public CompletableFuture<Void> save(UUID player, OwnControls controls) {
        return supplyAsync("save the vehicle controls of " + player, session -> {
            session.merge(new SQLVehicleControls(this.scope, player.toString(), controls.write()));
            return null;
        });
    }

    public void close() {
        this.database.close();
    }
}
