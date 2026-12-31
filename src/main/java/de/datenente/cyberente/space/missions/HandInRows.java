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
package de.datenente.cyberente.space.missions;

import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.hibernate.Session;

/** The rows of the counted {@link HandIn}s of this server. In the transaction of the caller. */
final class HandInRows {

    /** Key of the missions of this server or group (ADR-074). */
    private final String scope;

    private final String server;

    /** @param server the id of this server in the database */
    HandInRows(String scope, String server) {
        this.scope = scope;
        this.server = server;
    }

    /** It is counted if this transaction is. */
    void add(Session session, UUID player, String id) {
        session.persist(new SQLHandIn(id, this.scope, this.server, player));
    }

    /** Which of these are counted. */
    Set<String> counted(Session session, UUID player, Set<String> ids) {
        if (ids.isEmpty()) return Set.of();
        return session
                .createSelectionQuery(
                        "FROM SQLHandIn row WHERE row.scope = :scope AND row.playerUuid = :player"
                                + " AND row.server = :server AND row.id IN :ids",
                        SQLHandIn.class)
                .setParameter("scope", this.scope)
                .setParameter("player", player.toString())
                .setParameter("server", this.server)
                .setParameter("ids", ids)
                .list()
                .stream()
                .map(SQLHandIn::getId)
                .collect(Collectors.toUnmodifiableSet());
    }

    /** Only these can still be asked for. */
    void keepOnly(Session session, UUID player, Set<String> ids) {
        String others = "DELETE FROM SQLHandIn row WHERE row.scope = :scope AND row.playerUuid = :player"
                + " AND row.server = :server";
        var delete = session.createMutationQuery(ids.isEmpty() ? others : others + " AND row.id NOT IN :ids")
                .setParameter("scope", this.scope)
                .setParameter("player", player.toString())
                .setParameter("server", this.server);
        if (!ids.isEmpty()) delete.setParameter("ids", ids);
        delete.executeUpdate();
    }
}
