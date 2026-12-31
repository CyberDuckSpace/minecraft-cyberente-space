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
import de.datenente.cyberente.utils.hibernate.HibernateConnection;
import de.datenente.cyberente.utils.hibernate.HibernateDatabase;
import jakarta.persistence.LockModeType;
import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.function.BiConsumer;
import java.util.function.UnaryOperator;
import org.hibernate.Session;
import org.jspecify.annotations.Nullable;

/** Progress and earned points of the players. Each change is one transaction. */
public final class MissionDatabase implements HibernateDatabase {

    /** All entities, for {@code Databases#openFor}. */
    public static final Class<?>[] ENTITIES = {
        SQLMission.class,
        SQLPoints.class,
        SQLDailyMission.class,
        SQLPartyRun.class,
        SQLPartyWorker.class,
        SQLPartyReward.class,
        SQLCoinReward.class,
        SQLRewardGrant.class,
        SQLHandIn.class
    };

    private final PluginDatabase database;
    private final MissionRules rules;
    private final MissionTables tables;
    private final GrantRows grants;

    private final HandInRows handIns;
    private final Clock clock;
    private final MissionEvents events;

    /**
     * @param scope key of the missions of this server or group (ADR-074)
     * @param server the id of this server in the database: its player files get the rewards
     * @param clock its time zone says when a day begins
     */
    MissionDatabase(
            PluginDatabase database,
            MissionRules rules,
            String scope,
            String server,
            Clock clock,
            MissionEvents events) {
        this.database = database;
        this.rules = rules;
        this.tables = new MissionTables(rules, scope);
        this.grants = new GrantRows(scope, server);
        this.handIns = new HandInRows(scope, server);
        this.clock = clock;
        this.events = events;
    }

    /**
     * What a leader has to know.
     *
     * @param progress by the id of the mission
     * @param daily null if there is none today
     * @param now when this was true
     * @param isPartyRewardDue whether a mission of a party still brings something
     */
    record Visit(
            Map<String, MissionProgress> progress, @Nullable DailyMission daily, long now, boolean isPartyRewardDue) {}

    /**
     * The answer to accepting.
     *
     * @param progress of all missions, unchanged if it was refused
     * @param before how the mission stood: only {@link Offer#isAcceptable} ones are accepted
     */
    record Acceptance(Map<String, MissionProgress> progress, Offer before) {

        boolean isRefused() {
            return !this.before.isAcceptable();
        }
    }

    /**
     * The answer to changing an accepted mission.
     *
     * @param progress of all missions
     * @param isDone false if that stage was not accepted any more
     */
    record Change(Map<String, MissionProgress> progress, boolean isDone) {}

    /**
     * The answer to claiming a reward.
     *
     * @param progress of the mission afterwards
     * @param grant what the player gets for it
     */
    record Claim(MissionProgress progress, RewardGrant grant) {}

    @Override
    public HibernateConnection getHibernateConnection() {
        return this.database.getHibernateConnection();
    }

    @Override
    public Executor getExecutor() {
        return this.database.getExecutor();
    }

    /** By the id of the mission; those the player never accepted are not in it. */
    CompletableFuture<Map<String, MissionProgress>> load(UUID player) {
        return supplyAsync(
                "load the missions of " + player, session -> MissionTables.progress(this.tables.rows(session, player)));
    }

    /** Everything for the menu of a leader; the first visit of the day chooses the daily mission. */
    CompletableFuture<Visit> visit(UUID player, Leader leader) {
        return supplyAsync("load the missions of " + player, session -> {
            Moment now = Moment.now(this.clock);
            Map<String, SQLMission> rows = this.tables.rows(session, player);
            DailyMission daily = this.tables
                    .daily(session, player, leader, rows, now)
                    .map(SQLDailyMission::daily)
                    .orElse(null);
            return new Visit(
                    MissionTables.progress(rows),
                    daily,
                    now.millis(),
                    !this.tables
                            .partyRewards(session, player, LockModeType.NONE)
                            .isEmpty());
        });
    }

    // region Accepted missions
    /**
     * Accepts a mission if the player may do that now: checked here again, the menu can be old. Without another one it is
     * tracked in any case.
     */
    CompletableFuture<Acceptance> accept(UUID player, Mission mission, Leader leader, Tracking tracking) {
        return supplyAsync("accept a mission of " + player, session -> {
                    Moment now = Moment.now(this.clock);
                    Map<String, SQLMission> rows = this.tables.rows(session, player);
                    SQLDailyMission daily = this.tables
                            .daily(session, player, leader, rows, now)
                            .orElse(null);
                    Offer offer = this.rules.offer(
                            player,
                            mission,
                            MissionTables.progress(rows),
                            daily == null ? null : daily.daily(),
                            now.millis(),
                            MissionRules.MAX_ACCEPTED);
                    if (!offer.isAcceptable()) return new Acceptance(MissionTables.progress(rows), offer);
                    Optional<Mission> before = tracked(player, rows);
                    MissionProgress accepted = offer.assignment().progress().accept(mission);
                    if (offer.state() == Offer.State.DAILY) {
                        accepted = accepted.asDaily();
                        daily.store(daily.daily().asTaken());
                    }
                    SQLMission row = this.tables.row(session, player, mission.id(), rows.get(mission.id()));
                    row.store(accepted);
                    rows.put(mission.id(), row);
                    MissionTables.markTracked(rows, tracking == Tracking.LATER ? before.orElse(mission) : mission);
                    return new Acceptance(MissionTables.progress(rows), offer);
                })
                .thenApply(answer -> {
                    if (!answer.isRefused()) this.events.tell(listener -> listener.accepted(player, mission));
                    return answer;
                });
    }

    /** From now on this mission makes progress and the others rest. */
    CompletableFuture<Change> track(UUID player, Assignment shown) {
        return changeAccepted(
                "track a mission of " + player,
                player,
                shown,
                (session, rows) -> MissionTables.markTracked(rows, shown.mission()));
    }

    /** Gives up a mission. That costs nothing, so a daily mission can be done later today. */
    CompletableFuture<Change> cancel(UUID player, Assignment shown) {
        return changeAccepted("cancel a mission of " + player, player, shown, (session, rows) -> {
                    SQLMission row = rows.get(shown.mission().id());
                    MissionProgress before = row.progress();
                    row.store(before.cancel());
                    if (before.isDaily()) this.tables.reopenDaily(session, player, shown.mission());
                })
                .thenApply(change -> {
                    if (change.isDone()) this.events.tell(listener -> listener.cancelled(player, shown.mission()));
                    return change;
                });
    }

    /** The mission is over without a reward, and has a break. */
    CompletableFuture<Change> fail(UUID player, Assignment shown, FailReason reason) {
        return changeAccepted("fail a mission of " + player, player, shown, (session, rows) -> {
                    SQLMission row = rows.get(shown.mission().id());
                    row.store(row.progress().fail(this.clock.millis()));
                })
                .thenApply(change -> {
                    if (change.isDone()) {
                        this.events.tell(listener -> listener.failed(player, shown.mission(), reason));
                    }
                    return change;
                });
    }

    /** Saves how much of the time limit is used. */
    CompletableFuture<Change> use(UUID player, Assignment shown, long millis) {
        return changeAccepted("save the time of " + player, player, shown, (session, rows) -> {
            SQLMission row = rows.get(shown.mission().id());
            row.store(row.progress().withUsedMillis(millis));
        });
    }

    /** Only if the stage the player was shown is still accepted. */
    private CompletableFuture<Change> changeAccepted(
            String action, UUID player, Assignment shown, BiConsumer<Session, Map<String, SQLMission>> change) {
        return supplyAsync(action, session -> {
            Map<String, SQLMission> rows = this.tables.lockedRows(session, player);
            boolean isAccepted = this.rules.accepted(player, MissionTables.progress(rows)).stream()
                    .anyMatch(accepted -> accepted.stageId().equals(shown.stageId()));
            if (isAccepted) change.accept(session, rows);
            return new Change(MissionTables.progress(rows), isAccepted);
        });
    }

    private Optional<Mission> tracked(UUID player, Map<String, SQLMission> rows) {
        return MissionRules.tracked(this.rules.accepted(player, MissionTables.progress(rows)))
                .map(Assignment::mission);
    }

    // endregion

    /**
     * Hands in items for what the player was shown; the coins of a finished stage are added at once.
     *
     * @param handIn see {@link HandIns#hold}
     */
    CompletableFuture<MissionProgress> deliver(UUID player, Assignment shown, int items, String handIn) {
        Mission mission = shown.mission();
        return work("save the delivery of " + player, player, mission, handIn, progress -> {
            // The items were for another step: an old menu
            if (progress.completed() != shown.progress().completed()
                    || progress.delivered() != shown.progress().delivered()) {
                throw new IllegalStateException("the mission has changed");
            }
            return progress.deliver(mission, items, this.clock.millis());
        });
    }

    /**
     * Counts something that was done outside.
     *
     * @param handIn of the material for it, null if it needed none
     */
    CompletableFuture<MissionProgress> advance(UUID player, Mission mission, @Nullable String handIn) {
        return work(
                "save the mission of " + player,
                player,
                mission,
                handIn,
                progress -> progress.advance(mission, this.clock.millis()));
    }

    /**
     * The items of a finished stage are handed out now: in the same transaction they become a {@link RewardGrant} of this
     * server. Fails if somebody else was faster, so nobody gets them twice.
     */
    CompletableFuture<Claim> claimReward(UUID player, Mission mission, int stage) {
        return supplyAsync("save the reward of " + player, session -> {
            int[] coins = new int[1];
            Step step = change(session, player, mission, progress -> {
                if (progress.rewardDue() != stage) throw new IllegalStateException("the reward is not due any more");
                coins[0] = progress.rewardCoins(mission);
                return progress.withRewardDue(0);
            });
            this.tables.fetchCoinItems(session, player, List.of(mission.id()));
            RewardGrant grant = this.grants.add(
                    session, player, List.of(new PartyReward(mission.id(), stage, PartyShare.WHOLE, coins[0], true)));
            return new Claim(step.after(), grant);
        });
    }

    /** The rewards this server has given away and the player may not have yet. */
    CompletableFuture<List<RewardGrant>> openGrants(UUID player) {
        return supplyAsync("read the rewards of " + player, session -> this.grants.open(session, player));
    }

    /** The player file has the grant now. */
    CompletableFuture<Void> finishGrant(UUID player, String grant) {
        return supplyAsync("save the rewards of " + player, session -> {
            this.grants.finish(session, player, grant);
            return null;
        });
    }

    /** Progress; fails while the mission rests, e.g. because the player chose another one meanwhile. */
    private CompletableFuture<MissionProgress> work(
            String action,
            UUID player,
            Mission mission,
            @Nullable String handIn,
            UnaryOperator<MissionProgress> change) {
        return supplyAsync(action, session -> {
                    boolean rests = tracked(player, this.tables.lockedRows(session, player))
                            .filter(tracked -> !tracked.equals(mission))
                            .isPresent();
                    Step step = change(session, player, mission, progress -> {
                        if (rests && progress.active()) throw new IllegalStateException("the mission rests");
                        // Then nothing changes, and the items must not be gone
                        if (handIn != null && !progress.active())
                            throw new IllegalStateException("the mission is over");
                        return change.apply(progress);
                    });
                    if (handIn != null) this.handIns.add(session, player, handIn);
                    return step;
                })
                .thenApply(step -> {
                    this.events.stepped(player, mission, step.before(), step.after());
                    return step.after();
                });
    }

    /** Which of these hand-ins are counted. */
    CompletableFuture<Set<String>> countedHandIns(UUID player, Set<String> handIns) {
        return supplyAsync(
                "read what " + player + " has handed in", session -> this.handIns.counted(session, player, handIns));
    }

    /** The same, and nobody will ask for the others any more. */
    CompletableFuture<Set<String>> forgetHandIns(UUID player, Set<String> asked) {
        return supplyAsync("read what " + player + " has handed in", session -> {
            this.handIns.keepOnly(session, player, asked);
            return this.handIns.counted(session, player, asked);
        });
    }

    private record Step(MissionProgress before, MissionProgress after) {}

    /** Locked: the mission can be shared with a party at the same moment, and must not count for both. */
    private Step change(Session session, UUID player, Mission mission, UnaryOperator<MissionProgress> change) {
        SQLMission row = this.tables.row(
                session,
                player,
                mission.id(),
                this.tables.lockedRows(session, player).get(mission.id()));
        MissionProgress before = row.progress();
        MissionProgress after = change.apply(before);
        row.store(after);
        if (after.completed() > before.completed()) {
            this.tables.addEarnings(
                    session,
                    player,
                    mission,
                    before.coins(mission),
                    before.stage(mission).coinItem());
        }
        return new Step(before, after);
    }

    /** The money the player still has to get for finished missions. */
    CompletableFuture<Optional<SQLPoints.Payment>> duePayment(UUID player) {
        return supplyAsync(
                "read the mission money of " + player,
                session -> this.tables.points(session, player).flatMap(SQLPoints::duePayment));
    }

    /** The items with money the player still has to get, once the other rewards of the stage are fetched. */
    CompletableFuture<List<CoinReward>> dueCoinItems(UUID player) {
        return supplyAsync("read the coin items of " + player, session -> this.tables.dueCoinItems(session, player));
    }

    /** The player has this one, or its money. */
    CompletableFuture<Void> finishCoinItem(UUID player, String key) {
        return supplyAsync("save the coin items of " + player, session -> {
            this.tables.finishCoinItem(session, key);
            return null;
        });
    }

    /** Remembers that this payment has arrived. */
    CompletableFuture<Void> finishPayment(UUID player, String key) {
        return supplyAsync("save the mission money of " + player, session -> {
            this.tables.points(session, player).ifPresent(row -> row.finishPayment(key));
            return null;
        });
    }
}
