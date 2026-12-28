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
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.function.BiConsumer;
import java.util.function.UnaryOperator;
import java.util.stream.Collectors;
import org.hibernate.Session;
import org.jspecify.annotations.Nullable;

/** Progress and earned points of the players. Each change is one transaction. */
public final class MissionDatabase implements HibernateDatabase {

    /** All entities, for {@code Databases#openFor}. */
    public static final Class<?>[] ENTITIES = {SQLMission.class, SQLPoints.class, SQLDailyMission.class};

    private final PluginDatabase database;
    private final MissionRules rules;
    private final Clock clock;

    /** @param clock its time zone says when a day begins */
    public MissionDatabase(PluginDatabase database, MissionRules rules, Clock clock) {
        this.database = database;
        this.rules = rules;
        this.clock = clock;
    }

    /**
     * What a leader has to know.
     *
     * @param progress by the id of the mission
     * @param daily null if there is none today
     * @param now when this was true
     */
    record Visit(
            Map<String, MissionProgress> progress, @Nullable DailyMission daily, long now) {}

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
        return supplyAsync("load the missions of " + player, session -> progress(rows(session, player)));
    }

    /** Everything for the menu of a leader; the first visit of the day chooses the daily mission. */
    CompletableFuture<Visit> visit(UUID player, Leader leader) {
        return supplyAsync("load the missions of " + player, session -> {
            Moment now = Moment.now(this.clock);
            Map<String, SQLMission> rows = rows(session, player);
            DailyMission daily = daily(session, player, leader, rows, now)
                    .map(SQLDailyMission::daily)
                    .orElse(null);
            return new Visit(progress(rows), daily, now.millis());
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
            Map<String, SQLMission> rows = rows(session, player);
            SQLDailyMission daily = daily(session, player, leader, rows, now).orElse(null);
            Offer offer = this.rules.offer(
                    player, mission, progress(rows), daily == null ? null : daily.daily(), now.millis());
            if (!offer.isAcceptable()) return new Acceptance(progress(rows), offer);
            Optional<Mission> before = tracked(player, rows);
            MissionProgress accepted = offer.assignment().progress().accept(mission);
            if (offer.state() == Offer.State.DAILY) {
                accepted = accepted.asDaily();
                daily.store(daily.daily().asTaken());
            }
            SQLMission row = row(session, player, mission.id(), rows.get(mission.id()));
            row.store(accepted);
            rows.put(mission.id(), row);
            markTracked(rows, tracking == Tracking.LATER ? before.orElse(mission) : mission);
            return new Acceptance(progress(rows), offer);
        });
    }

    /** From now on this mission makes progress and the others rest. */
    CompletableFuture<Change> track(UUID player, Assignment shown) {
        return changeAccepted(
                "track a mission of " + player, player, shown, (session, rows) -> markTracked(rows, shown.mission()));
    }

    /** Gives up a mission. That costs nothing, so a daily mission can be done later today. */
    CompletableFuture<Change> cancel(UUID player, Assignment shown) {
        return changeAccepted("cancel a mission of " + player, player, shown, (session, rows) -> {
            SQLMission row = rows.get(shown.mission().id());
            MissionProgress before = row.progress();
            row.store(before.cancel());
            if (before.isDaily()) reopenDaily(session, player, shown.mission());
        });
    }

    /** Only if the stage the player was shown is still accepted. */
    private CompletableFuture<Change> changeAccepted(
            String action, UUID player, Assignment shown, BiConsumer<Session, Map<String, SQLMission>> change) {
        return supplyAsync(action, session -> {
            Map<String, SQLMission> rows = rows(session, player);
            boolean isAccepted = this.rules.accepted(player, progress(rows)).stream()
                    .anyMatch(accepted -> accepted.stageId().equals(shown.stageId()));
            if (isAccepted) change.accept(session, rows);
            return new Change(progress(rows), isAccepted);
        });
    }

    private Optional<Mission> tracked(UUID player, Map<String, SQLMission> rows) {
        return MissionRules.tracked(this.rules.accepted(player, progress(rows))).map(Assignment::mission);
    }

    private static void markTracked(Map<String, SQLMission> rows, Mission tracked) {
        rows.values()
                .forEach(row -> row.store(
                        row.progress().withTracked(row.getMission().equals(tracked.id()))));
    }

    /** If several leaders had it as their daily mission, only one of them has it again: it was given up only once. */
    private static void reopenDaily(Session session, UUID player, Mission mission) {
        session
                .createSelectionQuery(
                        "FROM SQLDailyMission row WHERE row.playerUuid = :player AND row.mission = :mission",
                        SQLDailyMission.class)
                .setParameter("player", player.toString())
                .setParameter("mission", mission.id())
                .list()
                .stream()
                .filter(row -> row.daily().taken())
                .max(Comparator.comparing(row -> row.daily().day()))
                .ifPresent(row -> row.store(row.daily().asOpen()));
    }
    // endregion

    /** Today's mission of a leader. If the player already works on it, that counts from now on. */
    private Optional<SQLDailyMission> daily(
            Session session, UUID player, Leader leader, Map<String, SQLMission> rows, Moment now) {
        SQLDailyMission saved = session.createSelectionQuery(
                        "FROM SQLDailyMission row WHERE row.playerUuid = :player AND row.leader = :leader",
                        SQLDailyMission.class)
                .setParameter("player", player.toString())
                .setParameter("leader", leader.id())
                .uniqueResult();
        boolean isToday = saved != null
                && saved.daily().day().equals(now.day())
                && this.rules.byId(saved.daily().mission()).isPresent();
        if (!isToday) {
            Optional<DailyMission> chosen =
                    DailyMission.choose(this.rules.dailyCandidates(leader, progress(rows)), player, leader, now.day());
            if (chosen.isEmpty()) return Optional.empty();
            SQLDailyMission today = saved == null ? new SQLDailyMission(player.toString(), leader.id()) : saved;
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

    private static Map<String, SQLMission> rows(Session session, UUID player) {
        return session
                .createSelectionQuery("FROM SQLMission row WHERE row.playerUuid = :player", SQLMission.class)
                .setParameter("player", player.toString())
                .list()
                .stream()
                .collect(Collectors.toMap(SQLMission::getMission, row -> row, (one, other) -> one, HashMap::new));
    }

    private static Map<String, MissionProgress> progress(Map<String, SQLMission> rows) {
        return rows.values().stream().collect(Collectors.toMap(SQLMission::getMission, SQLMission::progress));
    }

    private static SQLMission row(Session session, UUID player, String mission, @Nullable SQLMission present) {
        if (present != null) return present;
        SQLMission created = new SQLMission(player.toString(), mission);
        session.persist(created);
        return created;
    }

    /** Hands in items for what the player was shown; the coins of a finished stage are added at once. */
    CompletableFuture<MissionProgress> deliver(UUID player, Assignment shown, int items) {
        Mission mission = shown.mission();
        return work("save the delivery of " + player, player, mission, progress -> {
            // The items were for another step: an old menu
            if (progress.completed() != shown.progress().completed()
                    || progress.delivered() != shown.progress().delivered()) {
                throw new IllegalStateException("the mission has changed");
            }
            return progress.deliver(mission, items, this.clock.millis());
        });
    }

    /** Counts something that was done outside. */
    CompletableFuture<MissionProgress> advance(UUID player, Mission mission) {
        return work(
                "save the mission of " + player,
                player,
                mission,
                progress -> progress.advance(mission, this.clock.millis()));
    }

    /** The items of a finished stage are handed out now. Fails if somebody else was faster, so nobody gets them twice. */
    CompletableFuture<MissionProgress> claimReward(UUID player, Mission mission, int stage) {
        return change("save the reward of " + player, player, mission, progress -> {
            if (progress.rewardDue() != stage) throw new IllegalStateException("the reward is not due any more");
            return progress.withRewardDue(0);
        });
    }

    /** The items could not be handed out after all. */
    CompletableFuture<MissionProgress> returnReward(UUID player, Mission mission, int stage) {
        return change("save the reward of " + player, player, mission, progress -> progress.withRewardDue(stage));
    }

    /** Progress; fails while the mission rests, e.g. because the player chose another one meanwhile. */
    private CompletableFuture<MissionProgress> work(
            String action, UUID player, Mission mission, UnaryOperator<MissionProgress> change) {
        return supplyAsync(action, session -> {
            boolean rests = tracked(player, rows(session, player))
                    .filter(tracked -> !tracked.equals(mission))
                    .isPresent();
            return change(session, player, mission, progress -> {
                if (rests && progress.active()) throw new IllegalStateException("the mission rests");
                return change.apply(progress);
            });
        });
    }

    private CompletableFuture<MissionProgress> change(
            String action, UUID player, Mission mission, UnaryOperator<MissionProgress> change) {
        return supplyAsync(action, session -> change(session, player, mission, change));
    }

    private static MissionProgress change(
            Session session, UUID player, Mission mission, UnaryOperator<MissionProgress> change) {
        SQLMission row = row(
                session, player, mission.id(), find(session, player, mission).orElse(null));
        MissionProgress before = row.progress();
        MissionProgress after = change.apply(before);
        row.store(after);
        if (after.completed() > before.completed()) addPoints(session, player, before.coins(mission));
        return after;
    }

    private static Optional<SQLMission> find(Session session, UUID player, Mission mission) {
        return session.createSelectionQuery(
                        "FROM SQLMission row WHERE row.playerUuid = :player AND row.mission = :mission",
                        SQLMission.class)
                .setParameter("player", player.toString())
                .setParameter("mission", mission.id())
                .uniqueResultOptional();
    }

    /** The money the player still has to get for finished missions. */
    CompletableFuture<Optional<SQLPoints.Payment>> duePayment(UUID player) {
        return supplyAsync(
                "read the mission money of " + player,
                session -> points(session, player).flatMap(SQLPoints::duePayment));
    }

    /** Remembers that this payment has arrived. */
    CompletableFuture<Void> finishPayment(UUID player, String key) {
        return supplyAsync("save the mission money of " + player, session -> {
            points(session, player).ifPresent(row -> row.finishPayment(key));
            return null;
        });
    }

    /** Locked, a payment and a finished mission can come at the same time. */
    private static Optional<SQLPoints> points(Session session, UUID player) {
        return Optional.ofNullable(session.find(SQLPoints.class, player.toString(), LockModeType.PESSIMISTIC_WRITE));
    }

    private static void addPoints(Session session, UUID player, int amount) {
        points(session, player)
                .orElseGet(() -> {
                    SQLPoints created = new SQLPoints(player.toString());
                    session.persist(created);
                    return created;
                })
                .add(amount);
    }
}
