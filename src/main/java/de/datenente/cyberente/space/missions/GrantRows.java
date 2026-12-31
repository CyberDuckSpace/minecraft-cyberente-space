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

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.hibernate.Session;

/** The rows of the {@link RewardGrant}s this server hands out. In the transaction of the caller. */
final class GrantRows {

    /** Key of the missions of this server or group (ADR-074). */
    private final String scope;

    private final String server;

    /** @param server the id of this server in the database */
    GrantRows(String scope, String server) {
        this.scope = scope;
        this.server = server;
    }

    /** Writes the rewards down for this server; an empty grant needs no row. */
    RewardGrant add(Session session, UUID player, List<PartyReward> rewards) {
        RewardGrant grant = new RewardGrant(UUID.randomUUID().toString(), rewards);
        for (PartyReward reward : grant.rewards()) {
            session.persist(new SQLRewardGrant(this.scope, this.server, player, grant.id(), reward));
        }
        return grant;
    }

    /** What the player may not have yet, oldest first. */
    List<RewardGrant> open(Session session, UUID player) {
        Map<String, List<PartyReward>> byGrant = new LinkedHashMap<>();
        session.createSelectionQuery(
                        "FROM SQLRewardGrant row WHERE row.scope = :scope AND row.playerUuid = :player"
                                + " AND row.server = :server ORDER BY row.id",
                        SQLRewardGrant.class)
                .setParameter("scope", this.scope)
                .setParameter("player", player.toString())
                .setParameter("server", this.server)
                .list()
                .forEach(row -> byGrant.computeIfAbsent(row.getGrantId(), id -> new ArrayList<>())
                        .add(row.reward()));
        return byGrant.entrySet().stream()
                .map(entry -> new RewardGrant(entry.getKey(), entry.getValue()))
                .toList();
    }

    /** The player has it. */
    void finish(Session session, UUID player, String grant) {
        session.createMutationQuery("DELETE FROM SQLRewardGrant row WHERE row.scope = :scope"
                        + " AND row.playerUuid = :player AND row.grantId = :grant")
                .setParameter("scope", this.scope)
                .setParameter("player", player.toString())
                .setParameter("grant", grant)
                .executeUpdate();
    }
}
