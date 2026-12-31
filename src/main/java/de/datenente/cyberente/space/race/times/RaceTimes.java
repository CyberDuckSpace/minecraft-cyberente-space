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
package de.datenente.cyberente.space.race.times;

import de.datenente.cyberente.hibernate.PluginDatabase;
import de.datenente.cyberente.utils.hibernate.HibernateConnection;
import de.datenente.cyberente.utils.hibernate.HibernateDatabase;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

/** The best laps on courses that stay the same, in the database that all servers share, per server or group (ADR-074). */
public final class RaceTimes implements HibernateDatabase {

    /** So many are shown for each course. */
    static final int TOP = 5;

    public record BestTime(String player, long millis) {}

    private final PluginDatabase database;

    /** Key of the Space data of this server or group. */
    private final String scope;

    /** @param scope from {@code DataScopes}, for {@code space} */
    public RaceTimes(PluginDatabase database, String scope) {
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

    /** Whether the database was there at the last look. */
    boolean isAvailable() {
        return getHibernateConnection().isConnected();
    }

    /**
     * Saves a lap if it is their fastest one there.
     *
     * @return whether it is
     */
    public CompletableFuture<Boolean> add(TimedCourse course, UUID player, String name, long millis) {
        return supplyAsync("save a race time of " + player, session -> {
            Long before = session.createSelectionQuery(
                            "SELECT row.millis FROM SQLRaceTime row"
                                    + " WHERE row.scope = :scope AND row.course = :course AND row.playerUuid = :player",
                            Long.class)
                    .setParameter("scope", this.scope)
                    .setParameter("course", course.id())
                    .setParameter("player", player.toString())
                    .uniqueResult();
            if (before != null && before <= millis) return false;
            // The other server may have a time of the same player at the same moment
            session.createNativeMutationQuery("INSERT INTO " + SQLRaceTime.TABLE
                            + " (scope, course, playerUuid, playerName, millis)"
                            + " VALUES (:scope, :course, :player, :name, :millis)"
                            + " ON DUPLICATE KEY UPDATE playerName = :name, millis = LEAST(millis, :millis)")
                    .setParameter("scope", this.scope)
                    .setParameter("course", course.id())
                    .setParameter("player", player.toString())
                    .setParameter("name", name)
                    .setParameter("millis", millis)
                    .executeUpdate();
            return true;
        });
    }

    /** The fastest players of these courses, the best first. */
    public CompletableFuture<Map<TimedCourse, List<BestTime>>> best(Collection<? extends TimedCourse> courses) {
        return supplyAsync("read the best race times", session -> {
            Map<TimedCourse, List<BestTime>> best = new HashMap<>();
            for (TimedCourse course : courses) {
                List<BestTime> times = session
                        .createSelectionQuery(
                                "FROM SQLRaceTime row WHERE row.scope = :scope AND row.course = :course"
                                        + " ORDER BY row.millis, row.id",
                                SQLRaceTime.class)
                        .setParameter("scope", this.scope)
                        .setParameter("course", course.id())
                        .setMaxResults(TOP)
                        .list()
                        .stream()
                        .map(row -> new BestTime(row.getPlayerName(), row.getMillis()))
                        .toList();
                best.put(course, times);
            }
            return best;
        });
    }

    public void close() {
        this.database.close();
    }
}
