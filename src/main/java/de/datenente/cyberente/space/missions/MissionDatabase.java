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
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.function.UnaryOperator;
import org.hibernate.Session;

/** Progress and earned points of the players. Each change is one transaction. */
public final class MissionDatabase implements HibernateDatabase {

    /** All entities, for {@code Databases#openFor}. */
    public static final Class<?>[] ENTITIES = {SQLMission.class, SQLPoints.class};

    /** The only mission so far. */
    private static final String MISSION = "moon_crystal";

    private final PluginDatabase database;

    public MissionDatabase(PluginDatabase database) {
        this.database = database;
    }

    @Override
    public HibernateConnection getHibernateConnection() {
        return this.database.getHibernateConnection();
    }

    @Override
    public Executor getExecutor() {
        return this.database.getExecutor();
    }

    CompletableFuture<MissionProgress> load(UUID player) {
        return supplyAsync(
                "load the mission of " + player,
                session -> find(session, player).map(SQLMission::progress).orElse(MissionProgress.NONE));
    }

    CompletableFuture<MissionProgress> accept(UUID player) {
        return change("accept the mission of " + player, player, MissionProgress::accept);
    }

    /** Hands in crystals; the points of a finished mission are added at once. */
    CompletableFuture<MissionProgress> deliver(UUID player, int crystals) {
        return change("save the delivery of " + player, player, progress -> progress.deliver(crystals));
    }

    /** Remembers whether the items of a reward are still due (0 = no). */
    CompletableFuture<MissionProgress> rewardDue(UUID player, int stage) {
        return change("save the reward of " + player, player, progress -> progress.withRewardDue(stage));
    }

    private CompletableFuture<MissionProgress> change(
            String action, UUID player, UnaryOperator<MissionProgress> change) {
        return supplyAsync(action, session -> {
            SQLMission row = find(session, player).orElseGet(() -> {
                SQLMission created = new SQLMission(player.toString(), MISSION);
                session.persist(created);
                return created;
            });
            MissionProgress before = row.progress();
            MissionProgress after = change.apply(before);
            row.store(after);
            if (after.completed() > before.completed()) {
                addPoints(session, player, before.stage().points());
            }
            return after;
        });
    }

    private static Optional<SQLMission> find(Session session, UUID player) {
        return session.createSelectionQuery(
                        "FROM SQLMission row WHERE row.playerUuid = :player AND row.mission = :mission",
                        SQLMission.class)
                .setParameter("player", player.toString())
                .setParameter("mission", MISSION)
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
