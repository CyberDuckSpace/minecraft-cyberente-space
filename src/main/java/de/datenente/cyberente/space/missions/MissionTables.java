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

import jakarta.persistence.LockModeType;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import org.hibernate.Session;
import org.hibernate.query.SelectionQuery;
import org.jspecify.annotations.Nullable;

/**
 * The rows of the players, for everything that happens in one transaction: missions, points and daily missions. For
 * {@link MissionDatabase} and {@link PartyDatabase}.
 */
final class MissionTables {

    private final MissionRules rules;

    /** Key of the missions of this server or group (ADR-074). */
    private final String scope;

    /** @param scope from {@code DataScopes}, for {@code missions} */
    MissionTables(MissionRules rules, String scope) {
        this.rules = rules;
        this.scope = scope;
    }

    Map<String, SQLMission> rows(Session session, UUID player) {
        return byMission(query(session, player));
    }

    /** The same, and nobody else changes them until the end of the transaction. */
    Map<String, SQLMission> lockedRows(Session session, UUID player) {
        return byMission(query(session, player).setLockMode(LockModeType.PESSIMISTIC_WRITE));
    }

    private SelectionQuery<SQLMission> query(Session session, UUID player) {
        return session.createSelectionQuery(
                        "FROM SQLMission row WHERE row.scope = :scope AND row.playerUuid = :player", SQLMission.class)
                .setParameter("scope", this.scope)
                .setParameter("player", player.toString());
    }

    private static Map<String, SQLMission> byMission(SelectionQuery<SQLMission> query) {
        return query.list().stream()
                .collect(Collectors.toMap(SQLMission::getMission, row -> row, (one, other) -> one, HashMap::new));
    }

    static Map<String, MissionProgress> progress(Map<String, SQLMission> rows) {
        return rows.values().stream().collect(Collectors.toMap(SQLMission::getMission, SQLMission::progress));
    }

    SQLMission row(Session session, UUID player, String mission, @Nullable SQLMission present) {
        if (present != null) return present;
        SQLMission created = new SQLMission(this.scope, player.toString(), mission);
        session.persist(created);
        return created;
    }

    /** From now on this mission makes progress and the others rest. */
    static void markTracked(Map<String, SQLMission> rows, Mission tracked) {
        rows.values()
                .forEach(row ->
                        row.store(row.progress().withTracked(row.getMission().equals(tracked.id()))));
    }

    /** Today's mission of a leader. If the player already works on it, that counts from now on. */
    Optional<SQLDailyMission> daily(
            Session session, UUID player, Leader leader, Map<String, SQLMission> rows, Moment now) {
        SQLDailyMission saved = session.createSelectionQuery(
                        "FROM SQLDailyMission row WHERE row.scope = :scope AND row.playerUuid = :player"
                                + " AND row.leader = :leader",
                        SQLDailyMission.class)
                .setParameter("scope", this.scope)
                .setParameter("player", player.toString())
                .setParameter("leader", leader.id())
                .uniqueResult();
        boolean isToday = saved != null
                && saved.daily().day().equals(now.day())
                && this.rules.byId(saved.daily().mission()).isPresent();
        if (!isToday) {
            Optional<DailyMission> chosen = DailyMission.choose(
                    this.rules.dailyCandidates(player, leader, progress(rows)), player, leader, now.day());
            if (chosen.isEmpty()) return Optional.empty();
            SQLDailyMission today =
                    saved == null ? new SQLDailyMission(this.scope, player.toString(), leader.id()) : saved;
            today.store(chosen.get());
            if (saved == null) session.persist(today);
            saved = today;
        }
        SQLMission working = rows.get(saved.daily().mission());
        if (!saved.daily().taken()
                && working != null
                && working.progress().active()
                && !working.progress().isDaily()) {
            working.store(working.progress().asDaily());
            saved.store(saved.daily().asTaken());
        }
        return Optional.of(saved);
    }

    /** If several leaders had it as their daily mission, only one of them has it again: it was given up only once. */
    void reopenDaily(Session session, UUID player, Mission mission) {
        session
                .createSelectionQuery(
                        "FROM SQLDailyMission row WHERE row.scope = :scope AND row.playerUuid = :player"
                                + " AND row.mission = :mission",
                        SQLDailyMission.class)
                .setParameter("scope", this.scope)
                .setParameter("player", player.toString())
                .setParameter("mission", mission.id())
                .list()
                .stream()
                .filter(row -> row.daily().taken())
                .max(Comparator.comparing(row -> row.daily().day()))
                .ifPresent(row -> row.store(row.daily().asOpen()));
    }

    /** Locked, a payment and a finished mission can come at the same time. */
    Optional<SQLPoints> points(Session session, UUID player) {
        return Optional.ofNullable(session.find(
                SQLPoints.class, new SQLPoints.Key(this.scope, player.toString()), LockModeType.PESSIMISTIC_WRITE));
    }

    private void addPoints(Session session, UUID player, int amount) {
        points(session, player)
                .orElseGet(() -> {
                    SQLPoints created = new SQLPoints(this.scope, player.toString());
                    session.persist(created);
                    return created;
                })
                .add(amount);
    }

    /** What a finished stage brings: the money at once, the item with money once the player comes to a leader. */
    void addEarnings(Session session, UUID player, Mission mission, int coins, int coinItem) {
        addPoints(session, player, coins);
        if (coinItem > 0) session.persist(new SQLCoinReward(this.scope, player, mission.id(), coinItem));
    }

    /** The player gets the rewards of these missions now, so the items with money are due as well. */
    void fetchCoinItems(Session session, UUID player, Collection<String> missions) {
        if (missions.isEmpty()) return;
        session.createSelectionQuery(
                        "FROM SQLCoinReward row WHERE row.scope = :scope AND row.playerUuid = :player"
                                + " AND row.mission IN :missions",
                        SQLCoinReward.class)
                .setParameter("scope", this.scope)
                .setParameter("player", player.toString())
                .setParameter("missions", missions)
                .list()
                .forEach(SQLCoinReward::fetch);
    }

    List<CoinReward> dueCoinItems(Session session, UUID player) {
        return session
                .createSelectionQuery(
                        "FROM SQLCoinReward row WHERE row.scope = :scope AND row.playerUuid = :player AND row.fetched"
                                + " ORDER BY row.id",
                        SQLCoinReward.class)
                .setParameter("scope", this.scope)
                .setParameter("player", player.toString())
                .list()
                .stream()
                .map(SQLCoinReward::reward)
                .toList();
    }

    void finishCoinItem(Session session, String key) {
        session.createMutationQuery("DELETE FROM SQLCoinReward row WHERE row.scope = :scope AND row.rewardKey = :key")
                .setParameter("scope", this.scope)
                .setParameter("key", key)
                .executeUpdate();
    }

    /** What a player still gets for the missions of a party. Those of a mission that is not in the file at the moment stay. */
    List<SQLPartyReward> partyRewards(Session session, UUID player, LockModeType lock) {
        return session
                .createSelectionQuery(
                        "FROM SQLPartyReward reward WHERE reward.scope = :scope AND reward.playerUuid = :player"
                                + " ORDER BY reward.id",
                        SQLPartyReward.class)
                .setParameter("scope", this.scope)
                .setParameter("player", player.toString())
                .setLockMode(lock)
                .list()
                .stream()
                .filter(row -> this.rules.byId(row.reward().mission()).isPresent())
                .toList();
    }
}
