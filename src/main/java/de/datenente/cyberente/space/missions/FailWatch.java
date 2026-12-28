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

import de.datenente.cyberente.scheduler.TaskScheduler;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiConsumer;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerQuitEvent;

/**
 * Lets missions fail when their time is over or somebody dies at their place, see {@link Failing}. The time runs while
 * somebody on the server works on the mission. What else can go wrong is reported by the kinds of missions, see {@link
 * MissionCounter#report}.
 */
public final class FailWatch implements MissionListener, Listener {

    private static final long PERIOD_TICKS = 20L;

    /** A crash costs at most this much of the counted time (periods). */
    private static final int SAVE_PERIODS = 10;

    private static final long NANOS_PER_MILLI = 1_000_000;

    /** A server that hangs does not use up the time of the players. */
    private static final long MAX_STEP_MILLIS = 3000;

    /** Who dies this close to the target has died for the mission (blocks). */
    private static final double BATTLEFIELD = 64;

    private final TaskScheduler scheduler;
    private final MissionBoard board;
    private final MissionTimers timers;
    private final MissionControl control;
    private final BiConsumer<Assignment, Long> save;
    private long countedAt = System.nanoTime();
    private int periods;

    /** @param save remembers how many milliseconds are used */
    FailWatch(TaskScheduler scheduler, MissionBoard board, MissionControl control, BiConsumer<Assignment, Long> save) {
        this.scheduler = scheduler;
        this.board = board;
        this.timers = board.timers();
        this.control = control;
        this.save = save;
    }

    void start() {
        this.scheduler.runGlobalTimer(task -> tick(), PERIOD_TICKS, PERIOD_TICKS);
    }

    // region Time
    private void tick() {
        long now = System.nanoTime();
        long passed = Math.min((now - this.countedAt) / NANOS_PER_MILLI, MAX_STEP_MILLIS);
        this.countedAt = now;
        Set<String> counted = new HashSet<>();
        for (Player player : Bukkit.getOnlinePlayers()) {
            Assignment assignment = this.board.tracked(player.getUniqueId()).orElse(null);
            if (assignment == null || this.timers.left(assignment).isEmpty()) continue;
            // Once for the whole party
            if (counted.add(assignment.seed())) count(assignment, passed);
        }
        if (++this.periods % SAVE_PERIODS != 0) return;
        save();
        // The database knows the time of the parties, they can go on at another server
        this.timers.forget(assignment -> assignment.isParty() && !counted.contains(assignment.seed()));
    }

    private void count(Assignment assignment, long millis) {
        this.timers.count(assignment, millis);
        if (this.timers.left(assignment).orElse(1) == 0) this.control.fail(assignment, FailReason.TIME);
    }

    /** Also when the server stops. */
    void save() {
        this.timers.save(assignment -> true, this.save);
    }

    /** The time of a mission of their own goes on when they are back. */
    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        UUID player = event.getPlayer().getUniqueId();
        this.timers.save(assignment -> isOwn(assignment, player), this.save);
        this.timers.forget(assignment -> isOwn(assignment, player));
    }

    private static boolean isOwn(Assignment assignment, UUID player) {
        return !assignment.isParty() && assignment.player().equals(player);
    }

    private void restart(UUID player, Mission mission) {
        this.timers.forget(
                assignment -> isOwn(assignment, player) && assignment.mission().equals(mission));
    }

    @Override
    public void accepted(UUID player, Mission mission) {
        restart(player, mission);
    }

    @Override
    public void finished(UUID player, Mission mission, int stage) {
        restart(player, mission);
    }

    @Override
    public void failed(UUID player, Mission mission, FailReason reason) {
        restart(player, mission);
    }

    @Override
    public void cancelled(UUID player, Mission mission) {
        restart(player, mission);
    }
    // endregion

    /** On the player's thread. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDeath(PlayerDeathEvent event) {
        Player player = event.getEntity();
        this.board
                .tracked(player.getUniqueId())
                .filter(assignment -> assignment.mission().failing().isOn(FailReason.PLAYER_DIED))
                .filter(assignment -> assignment
                        .place(player.getWorld())
                        .map(place -> FieldWork.isNear(player, place, BATTLEFIELD))
                        // It can be done anywhere
                        .orElse(true))
                .ifPresent(assignment -> this.control.fail(assignment, FailReason.PLAYER_DIED));
    }
}
