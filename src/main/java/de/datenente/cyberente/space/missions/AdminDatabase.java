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
import java.time.Clock;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.function.Function;
import org.hibernate.Session;

/** What admins and other plugins change for a player, whatever level, unlocking and breaks say. Each is one transaction. */
final class AdminDatabase implements HibernateDatabase {

    /** @param progress of all missions */
    record Answer(MissionResult result, Map<String, MissionProgress> progress) {}

    private final PluginDatabase database;
    private final MissionRules rules;
    private final MissionTables tables;
    private final Clock clock;
    private final MissionEvents events;

    /** @param scope key of the missions of this server or group (ADR-074) */
    AdminDatabase(PluginDatabase database, MissionRules rules, String scope, Clock clock, MissionEvents events) {
        this.database = database;
        this.rules = rules;
        this.tables = new MissionTables(rules, scope);
        this.clock = clock;
        this.events = events;
    }

    @Override
    public HibernateConnection getHibernateConnection() {
        return this.database.getHibernateConnection();
    }

    @Override
    public Executor getExecutor() {
        return this.database.getExecutor();
    }

    /** Accepts the next stage and tracks it. */
    CompletableFuture<Answer> give(UUID player, Mission mission) {
        return change(player, session -> {
                    Map<String, SQLMission> rows = this.tables.lockedRows(session, player);
                    SQLMission row = this.tables.row(session, player, mission.id(), rows.get(mission.id()));
                    rows.put(mission.id(), row);
                    MissionProgress before = row.progress();
                    MissionResult refused = refusal(mission, before);
                    if (refused == MissionResult.DONE) {
                        row.store(before.accept(mission));
                        row.setBase(null);
                        MissionTables.markTracked(rows, mission);
                    }
                    return new Answer(refused, MissionTables.progress(rows));
                })
                .thenApply(answer -> {
                    if (answer.result() == MissionResult.DONE) {
                        this.events.tell(listener -> listener.accepted(player, mission));
                    }
                    return answer;
                });
    }

    private static MissionResult refusal(Mission mission, MissionProgress before) {
        if (before.active()) return MissionResult.ALREADY_ACCEPTED;
        if (before.isFinished(mission)) return MissionResult.NOTHING_LEFT;
        // The next one would replace it
        return before.rewardDue() > 0 ? MissionResult.REWARD_DUE : MissionResult.DONE;
    }

    /** The accepted stage counts as finished; the reward waits at every leader. */
    CompletableFuture<Answer> finish(UUID player, Mission mission) {
        return change(player, session -> {
                    Map<String, SQLMission> rows = this.tables.lockedRows(session, player);
                    SQLMission row = rows.get(mission.id());
                    MissionProgress before = row == null ? MissionProgress.NONE : row.progress();
                    if (!before.active()) return new Answer(MissionResult.NOT_ACCEPTED, MissionTables.progress(rows));
                    row.store(before.deliver(mission, before.missing(mission), this.clock.millis()));
                    this.tables.addEarnings(
                            session,
                            player,
                            mission,
                            before.coins(mission),
                            before.stage(mission).coinItem());
                    return new Answer(MissionResult.DONE, MissionTables.progress(rows));
                })
                .thenApply(answer -> {
                    if (answer.result() == MissionResult.DONE) {
                        int finished = MissionRules.progress(answer.progress(), mission)
                                .rewardDue();
                        this.events.tell(listener -> listener.finished(player, mission, finished));
                    }
                    return answer;
                });
    }

    /** Whether the player may accept it whatever it requires. */
    CompletableFuture<Answer> unlock(UUID player, Mission mission, boolean isUnlocked) {
        return edit(player, mission.id(), progress -> progress.withUnlocked(isUnlocked));
    }

    /** How long the player has to wait for it from now on, 0 for not at all. */
    CompletableFuture<Answer> pause(UUID player, Mission mission, long millis) {
        return edit(player, mission.id(), progress -> progress.withBreak(millis, this.clock.millis()));
    }

    /** Puts the player at the beginning of a level. */
    CompletableFuture<Answer> level(UUID player, MissionType type, int level) {
        return change(player, session -> {
            Map<String, SQLMission> rows = this.tables.lockedRows(session, player);
            String key = MissionRules.bonusKey(type);
            SQLMission row = this.tables.row(session, player, key, rows.get(key));
            rows.put(key, row);
            int bonus = MissionLevel.stages(level) - this.rules.finished(type, MissionTables.progress(rows));
            row.store(row.progress().withCompleted(bonus));
            return new Answer(MissionResult.DONE, MissionTables.progress(rows));
        });
    }

    private CompletableFuture<Answer> edit(UUID player, String key, Function<MissionProgress, MissionProgress> edit) {
        return change(player, session -> {
            Map<String, SQLMission> rows = this.tables.lockedRows(session, player);
            SQLMission row = this.tables.row(session, player, key, rows.get(key));
            rows.put(key, row);
            row.store(edit.apply(row.progress()));
            return new Answer(MissionResult.DONE, MissionTables.progress(rows));
        });
    }

    private CompletableFuture<Answer> change(UUID player, Function<Session, Answer> change) {
        return supplyAsync("change the missions of " + player, change);
    }
}
