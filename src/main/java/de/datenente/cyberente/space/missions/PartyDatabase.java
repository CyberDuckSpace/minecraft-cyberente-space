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

import de.datenente.cyberente.hibernate.PluginDatabase;
import de.datenente.cyberente.party.Party;
import de.datenente.cyberente.party.PartyMember;
import de.datenente.cyberente.space.storage.RewardStorage;
import de.datenente.cyberente.utils.hibernate.HibernateConnection;
import de.datenente.cyberente.utils.hibernate.HibernateDatabase;
import jakarta.persistence.LockModeType;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import org.hibernate.Session;
import org.jspecify.annotations.Nullable;

/**
 * The missions of parties. Each change is one transaction that locks the row of the party first, so two players who finish
 * a mission at the same moment do it one after the other, and only the first one brings the reward.
 */
public final class PartyDatabase implements HibernateDatabase {

    private final PluginDatabase database;
    private final MissionRules rules;
    private final MissionTables tables;
    private final GrantRows grants;

    private final HandInRows handIns;

    /** Key of the missions of this server or group (ADR-074). */
    private final String scope;

    private final Clock clock;

    /**
     * @param scope key of the missions of this server or group, from {@code DataScopes}
     * @param server the id of this server in the database: its player files get the rewards
     * @param clock its time zone says when a day begins
     * @param storage gets the items of the rewards
     */
    public PartyDatabase(
            PluginDatabase database,
            MissionRules rules,
            String scope,
            String server,
            Clock clock,
            RewardStorage storage) {
        this.database = database;
        this.rules = rules;
        this.tables = new MissionTables(rules, scope);
        this.grants = new GrantRows(scope, server, rules, storage);
        this.handIns = new HandInRows(scope, server);
        this.scope = scope;
        this.clock = clock;
    }

    /**
     * The answer to accepting.
     *
     * @param run the new one; without a new one the present one, null if there is none
     * @param before how the mission stood for the player; null if the party has another mission than the player was shown
     */
    record Acceptance(@Nullable PartyRun run, @Nullable Offer before) {

        boolean isDone() {
            return this.before != null && this.before.isAcceptable();
        }
    }

    /**
     * The answer to sharing an own mission.
     *
     * @param run as it is now, null if there is none
     * @param progress the own missions of the player
     * @param isDone false if the mission or that of the party was another one than the player was shown
     */
    record Sharing(@Nullable PartyRun run, Map<String, MissionProgress> progress, boolean isDone) {}

    /**
     * The answer to counting something.
     *
     * @param run as it is now, null if there is none
     * @param isCounted false if it was for another run or step
     * @param finished who gets a reward for it
     */
    record Advance(@Nullable PartyRun run, boolean isCounted, List<UUID> finished) {}

    /**
     * @param grant everything that was due
     * @param progress the own missions of the player
     */
    record Claim(RewardGrant grant, Map<String, MissionProgress> progress) {}

    @Override
    public HibernateConnection getHibernateConnection() {
        return this.database.getHibernateConnection();
    }

    @Override
    public Executor getExecutor() {
        return this.database.getExecutor();
    }

    // region Runs
    /**
     * What is going on, and how the runs of these parties stand now; without a row there is none any more.
     *
     * @param known by their parties
     */
    CompletableFuture<List<PartyRun>> load(Set<UUID> known) {
        List<String> parties = known.stream().map(UUID::toString).toList();
        return supplyAsync("load the missions of the parties", session -> {
            List<SQLPartyRun> rows = parties.isEmpty()
                    ? session.createSelectionQuery(
                                    "FROM SQLPartyRun run WHERE run.scope = :scope AND run.active", SQLPartyRun.class)
                            .setParameter("scope", this.scope)
                            .list()
                    : session.createSelectionQuery(
                                    "FROM SQLPartyRun run WHERE run.scope = :scope"
                                            + " AND (run.active OR run.partyUuid IN :parties)",
                                    SQLPartyRun.class)
                            .setParameter("scope", this.scope)
                            .setParameter("parties", parties)
                            .list();
            return rows.stream().map(row -> run(session, row)).toList();
        });
    }

    /**
     * Accepts a mission for the party. The one before ends.
     *
     * @param expected the run the player knows about, null for none
     * @param base where the player is, see {@link RewardStorage#baseAt}: everybody gets their reward there
     */
    CompletableFuture<Acceptance> accept(
            Party party,
            UUID player,
            Mission mission,
            Leader leader,
            PartyMode mode,
            @Nullable String expected,
            String base) {
        return supplyAsync("accept a mission of the party " + party.id(), session -> {
            SQLPartyRun present = lock(session, party.id());
            String running = present != null && present.isActive() ? present.getRunUuid() : null;
            if (running != null && !running.equals(expected)) return new Acceptance(run(session, present), null);

            Moment now = Moment.now(this.clock);
            Map<String, SQLMission> rows = this.tables.rows(session, player);
            SQLDailyMission daily =
                    this.tables.daily(session, player, leader, rows, now).orElse(null);
            Offer offer = this.rules.offer(
                    player,
                    mission,
                    MissionTables.progress(rows),
                    daily == null ? null : daily.daily(),
                    now.millis(),
                    MissionRules.UNLIMITED);
            if (!offer.isAcceptable()) {
                return new Acceptance(present == null ? null : run(session, present), offer);
            }
            if (present != null) clear(session, present);
            boolean isDaily = offer.state() == Offer.State.DAILY;
            if (isDaily) daily.store(daily.daily().asTaken());
            int stage = offer.assignment().progress().stage(mission).number();
            SQLPartyRun row = present != null ? present : new SQLPartyRun(this.scope, party.id());
            row.start(mission.id(), stage, mode, isDaily ? player : null, base);
            if (present == null) session.persist(row);
            return new Acceptance(run(session, row), offer);
        });
    }

    private void clear(Session session, SQLPartyRun row) {
        giveUp(session, row);
        workers(session, row).forEach(session::remove);
    }

    /**
     * Makes an accepted mission of a player that of the party. What they have done stays, and it is not their own any more.
     *
     * @param used of the time limit, the database can know less
     * @param expected see {@link #accept}
     */
    CompletableFuture<Sharing> share(
            Party party, Assignment shown, PartyMode mode, long used, @Nullable String expected) {
        UUID player = shown.player();
        Mission mission = shown.mission();
        return supplyAsync("share a mission with the party " + party.id(), session -> {
            SQLPartyRun present = lock(session, party.id());
            Map<String, SQLMission> rows = this.tables.lockedRows(session, player);
            SQLMission row = rows.get(mission.id());
            Assignment own = row == null ? null : Assignment.of(player, mission, row.progress());
            String running = present != null && present.isActive() ? present.getRunUuid() : null;
            boolean isOld = own == null
                    || !own.progress().active()
                    || !own.stageId().equals(shown.stageId())
                    || running != null && !running.equals(expected);
            if (isOld) {
                PartyRun now = present == null ? null : run(session, present);
                return new Sharing(now, MissionTables.progress(rows), false);
            }
            if (present != null) clear(session, present);
            MissionProgress progress = own.progress();
            SQLPartyRun started = present != null ? present : new SQLPartyRun(this.scope, party.id());
            started.start(
                    mission.id(),
                    progress.stage(mission).number(),
                    mode,
                    progress.isDaily() ? player : null,
                    row.getBase());
            started.takeOver(own, used);
            if (present == null) session.persist(started);
            if (mode == PartyMode.ALONE) {
                worker(session, started, player).store(new PartyRun.Worker(progress.delivered(), false));
            }
            row.store(progress.cancel());
            return new Sharing(run(session, started), MissionTables.progress(rows), true);
        });
    }

    /**
     * Counts what a member has done; the last one finishes the stage.
     *
     * @param party with everybody who shares the reward
     * @param shown the run it was done for
     * @param isExact whether it only counts for the step that was shown, for what cannot be done twice
     * @param handIn of the items for it, null if it needed none
     * @param base where a leader gets them, see {@link RewardStorage#baseAt}: the rewards go there. Null if it was done
     *     outside, then they go where the mission was accepted
     */
    CompletableFuture<Advance> advance(
            Party party,
            Assignment shown,
            int amount,
            boolean isExact,
            @Nullable String handIn,
            @Nullable String base) {
        UUID player = shown.player();
        return supplyAsync("save the mission of the party " + party.id(), session -> {
            SQLPartyRun row = lock(session, party.id());
            if (row == null) return new Advance(null, false, List.of());
            PartyRun before = run(session, row);
            Assignment now = before.assignment(player, shown.mission()).orElse(null);
            boolean fits = now != null
                    && before.isRunOf(shown)
                    && (!isExact || now.stepId().equals(shown.stepId()));
            if (!fits) return new Advance(before, false, List.of());

            int delivered = now.progress().delivered() + amount;
            boolean isFinished = amount >= now.missing();
            List<UUID> finished = new ArrayList<>();
            if (before.mode() == PartyMode.TOGETHER) {
                row.deliver(delivered);
                if (isFinished) finished.addAll(sharing(party, player));
            } else {
                worker(session, row, player).store(new PartyRun.Worker(delivered, isFinished));
                row.touch();
                if (isFinished) finished.add(player);
            }
            for (int part = 0; part < finished.size(); part++) {
                reward(
                        session,
                        before,
                        shown.mission(),
                        finished.get(part),
                        new PartyShare(part, finished.size()),
                        base == null ? row.getBase() : base);
            }
            if (isFinished && isOver(run(session, row), party)) row.end();
            if (handIn != null) this.handIns.add(session, player, handIn);
            return new Advance(run(session, row), true, List.copyOf(finished));
        });
    }

    /** Who has finished it comes first. */
    private static List<UUID> sharing(Party party, UUID first) {
        List<UUID> players = new ArrayList<>(List.of(first));
        party.members().stream()
                .map(PartyMember::id)
                .filter(id -> !id.equals(first))
                .forEach(players::add);
        return players;
    }

    /** Money at once, the rest once the player claims it. For the levels it counts if it was unlocked. */
    private void reward(
            Session session, PartyRun run, Mission mission, UUID player, PartyShare share, @Nullable String base) {
        MissionStage stage = mission.stageAfter(run.stage() - 1);
        boolean isDaily = run.isDailyOf(player);
        Map<String, SQLMission> rows = this.tables.lockedRows(session, player);
        Map<String, MissionProgress> all = MissionTables.progress(rows);
        MissionProgress own = MissionRules.progress(all, mission);
        boolean isCounted = this.rules.missing(mission, all).isEmpty() && !own.isFinished(mission);
        if (isCounted) {
            this.tables
                    .row(session, player, mission.id(), rows.get(mission.id()))
                    .store(own.finishedInParty(isDaily, this.clock.millis()));
        }
        int coins = share.of(stage.coins()) * (isDaily ? DailyMission.COIN_FACTOR : 1);
        this.tables.addEarnings(session, player, mission, coins, share.of(stage.coinItem()));
        session.persist(new SQLPartyReward(
                this.scope, player, new PartyReward(mission.id(), stage.number(), share, coins, isCounted, base)));
    }

    /** Gives the mission up for all. The answer is the run as it is now; empty if it was another one. */
    CompletableFuture<Optional<PartyRun>> cancel(UUID party, Assignment shown) {
        return supplyAsync("cancel the mission of the party " + party, session -> {
            SQLPartyRun row = lock(session, party);
            if (row == null || !row.isActive() || !run(session, row).isRunOf(shown)) return Optional.empty();
            giveUp(session, row);
            return Optional.of(run(session, row));
        });
    }

    /**
     * The mission is over for all, without a reward. The answer is the run as it is now; empty if it was another one.
     *
     * @param party everybody has the break
     */
    CompletableFuture<Optional<PartyRun>> fail(Party party, Assignment shown, FailReason reason) {
        return supplyAsync("fail the mission of the party " + party.id(), session -> {
            SQLPartyRun row = lock(session, party.id());
            if (row == null || !row.isActive()) return Optional.empty();
            PartyRun before = run(session, row);
            if (!before.isRunOf(shown)) return Optional.empty();
            long now = this.clock.millis();
            for (PartyMember member : party.members()) {
                if (!before.isOpenFor(member.id())) continue;
                Map<String, SQLMission> rows = this.tables.lockedRows(session, member.id());
                String mission = shown.mission().id();
                SQLMission own = this.tables.row(session, member.id(), mission, rows.get(mission));
                // What they have accepted themselves only rests
                if (!own.isActive()) own.store(own.progress().withFinishedAt(now));
            }
            row.fail(reason);
            return Optional.of(run(session, row));
        });
    }

    /** Saves how much of the time limit is used. The answer is the run as it is now; empty if it was another one. */
    CompletableFuture<Optional<PartyRun>> use(UUID party, Assignment shown, long millis) {
        return supplyAsync("save the time of the party " + party, session -> {
            SQLPartyRun row = lock(session, party);
            if (row == null || !row.isActive() || !run(session, row).isRunOf(shown)) return Optional.empty();
            row.use(millis);
            return Optional.of(run(session, row));
        });
    }

    /**
     * Players have left the party: they lose the mission.
     *
     * @param rest who is still in it
     * @return the run as it is now, empty if there is none
     */
    CompletableFuture<Optional<PartyRun>> settle(Party rest) {
        return supplyAsync("take the mission of the party from those who have left " + rest.id(), session -> {
            SQLPartyRun row = lock(session, rest.id());
            if (row == null) return Optional.empty();
            PartyRun before = run(session, row);
            if (before.active() && isUnsettled(before, rest)) settle(session, row, before, rest);
            return Optional.of(run(session, row));
        });
    }

    private void settle(Session session, SQLPartyRun row, PartyRun before, Party rest) {
        if (before.daily() != null && !rest.contains(before.daily())) {
            reopenDaily(session, before);
            row.loseDaily();
        }
        if (hasLostOwner(before, rest)) row.loseOwner();
        for (SQLPartyWorker worker : workers(session, row)) {
            if (rest.contains(worker.player()) || worker.worker().done()) continue;
            session.remove(worker);
            row.touch();
        }
        if (before.mode() == PartyMode.ALONE && isOver(run(session, row), rest)) row.end();
    }

    /** Whether something is left of players who are not in the party any more, or of a run that is over. */
    static boolean isUnsettled(PartyRun run, Party party) {
        return run.daily() != null && !party.contains(run.daily())
                || hasLostOwner(run, party)
                || run.workers().entrySet().stream()
                        .anyMatch(worker -> !worker.getValue().done() && !party.contains(worker.getKey()))
                || run.mode() == PartyMode.ALONE && isOver(run, party);
    }

    private static boolean hasLostOwner(PartyRun run, Party party) {
        PartyRun.Origin origin = run.origin();
        return origin != null && origin.owner() != null && !party.contains(origin.owner());
    }

    /** Together it is over with the last item, otherwise when nobody has anything left to do. */
    private static boolean isOver(PartyRun run, Party party) {
        return run.mode() == PartyMode.TOGETHER
                || party.members().stream().noneMatch(member -> run.isOpenFor(member.id()));
    }

    /** The party does not exist any more. */
    CompletableFuture<Void> dissolve(UUID party) {
        return supplyAsync("end the mission of the party " + party, session -> {
            SQLPartyRun row = lock(session, party);
            if (row == null) return null;
            clear(session, row);
            session.remove(row);
            return null;
        });
    }

    /** Ends a run that is not finished: whose daily mission it was can do that again today. */
    private void giveUp(Session session, SQLPartyRun row) {
        if (!row.isActive()) return;
        reopenDaily(session, run(session, row));
        row.end();
    }

    private void reopenDaily(Session session, PartyRun run) {
        UUID player = run.daily();
        if (player == null || run.worker(player).done()) return;
        this.rules.byId(run.mission()).ifPresent(mission -> this.tables.reopenDaily(session, player, mission));
    }
    // endregion

    // region Rewards
    /** Whether a leader has something for the player. */
    CompletableFuture<Boolean> hasRewards(UUID player) {
        return supplyAsync(
                "look for the party rewards of " + player,
                session -> !this.tables
                        .partyRewards(session, player, LockModeType.NONE)
                        .isEmpty());
    }

    /** Everything that is due is handed out now, as one {@link RewardGrant} of this server: nobody gets it a second time. */
    CompletableFuture<Claim> claimRewards(UUID player) {
        return supplyAsync("save the party rewards of " + player, session -> {
            List<SQLPartyReward> due = this.tables.partyRewards(session, player, LockModeType.PESSIMISTIC_WRITE);
            due.forEach(session::remove);
            List<PartyReward> rewards = due.stream().map(SQLPartyReward::reward).toList();
            this.tables.fetchCoinItems(
                    session, player, rewards.stream().map(PartyReward::mission).toList());
            RewardGrant grant = this.grants.add(session, player, rewards);
            return new Claim(grant, MissionTables.progress(this.tables.rows(session, player)));
        });
    }
    // endregion

    // region Rows
    private @Nullable SQLPartyRun lock(Session session, UUID party) {
        return session.find(
                SQLPartyRun.class, new SQLPartyRun.Key(this.scope, party.toString()), LockModeType.PESSIMISTIC_WRITE);
    }

    private PartyRun run(Session session, SQLPartyRun row) {
        return row.run(workers(session, row));
    }

    private List<SQLPartyWorker> workers(Session session, SQLPartyRun row) {
        return session.createSelectionQuery(
                        "FROM SQLPartyWorker worker WHERE worker.scope = :scope AND worker.runUuid = :run",
                        SQLPartyWorker.class)
                .setParameter("scope", this.scope)
                .setParameter("run", row.getRunUuid())
                .list();
    }

    private SQLPartyWorker worker(Session session, SQLPartyRun row, UUID player) {
        return workers(session, row).stream()
                .filter(worker -> worker.player().equals(player))
                .findFirst()
                .orElseGet(() -> {
                    SQLPartyWorker created = new SQLPartyWorker(this.scope, row.getRunUuid(), player);
                    session.persist(created);
                    return created;
                });
    }
    // endregion
}
