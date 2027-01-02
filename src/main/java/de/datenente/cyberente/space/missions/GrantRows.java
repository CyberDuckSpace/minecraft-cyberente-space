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

import de.datenente.cyberente.space.storage.RewardStorage;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.bukkit.inventory.ItemStack;
import org.hibernate.Session;

/**
 * The rows of the {@link RewardGrant}s this server hands out. In the transaction of the caller, also the items that go into
 * a storage: a reward is always either due, in there or in an open grant.
 */
final class GrantRows {

    /** Key of the missions of this server or group (ADR-074). */
    private final String scope;

    private final String server;

    private final MissionRules rules;
    private final RewardStorage storage;

    /** @param server the id of this server in the database */
    GrantRows(String scope, String server, MissionRules rules, RewardStorage storage) {
        this.scope = scope;
        this.server = server;
        this.rules = rules;
        this.storage = storage;
    }

    /** Writes the rewards down for this server; an empty grant needs no row. */
    RewardGrant add(Session session, UUID player, List<PartyReward> rewards) {
        String id = UUID.randomUUID().toString();
        List<PartyReward> given = new ArrayList<>();
        for (PartyReward reward : rewards) {
            String key = "mission:" + id + ":" + given.size();
            boolean isStored = store(session, player, reward, key);
            given.add(isStored ? reward : reward.inHands());
        }
        for (PartyReward reward : given) {
            session.persist(new SQLRewardGrant(this.scope, this.server, player, id, reward));
        }
        return new RewardGrant(id, given);
    }

    /** @return false if there is nothing for a storage, or no storage */
    private boolean store(Session session, UUID player, PartyReward reward, String key) {
        List<ItemStack> items =
                reward.stage(this.rules).map(MissionStage::stacks).orElse(List.of());
        if (items.isEmpty() || !this.storage.isOpen(reward.base())) return false;
        this.storage.add(session, player, reward.base(), items, key);
        return true;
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
