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
package de.datenente.cyberente.space.guards;

import de.datenente.cyberente.scheduler.TaskScheduler;
import java.util.Comparator;
import java.util.function.Predicate;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;

/** Looks for monsters around the players at the stations. Where nobody is, nothing happens. */
final class GuardPatrol {

    private static final long PERIOD_TICKS = 20;

    /** Around a player (blocks). */
    static final double WIDE = 40;

    private static final double HIGH = 24;

    /** A guard stays while a player is this close; further than the ones it comes for. */
    private static final double WATCHED = 56;

    /** Searching a place takes some work. */
    private static final int MAX_AT_ONCE = GuardRoster.PER_STATION;

    private final TaskScheduler scheduler;
    private final Guards guards;

    /** Whether a zone can be close; from any thread. */
    private final Predicate<Location> isNearZone;

    GuardPatrol(TaskScheduler scheduler, Guards guards, Predicate<Location> isNearZone) {
        this.scheduler = scheduler;
        this.guards = guards;
        this.isNearZone = isNearZone;
    }

    void start() {
        this.scheduler.runGlobalTimer(task -> lookAround(), PERIOD_TICKS, PERIOD_TICKS);
    }

    private void lookAround() {
        if (!this.guards.isEnabled()) return;
        for (Player player : Bukkit.getOnlinePlayers()) {
            this.scheduler.runOn(player, () -> lookAround(player), null);
        }
    }

    /** On the thread of the player. */
    private void lookAround(Player player) {
        if (!isPresent(player) || !this.isNearZone.test(player.getLocation())) return;
        Location here = player.getLocation();
        player.getNearbyEntities(WIDE, HIGH, WIDE).stream()
                .filter(this.guards::isThreat)
                .map(Mob.class::cast)
                .sorted(Comparator.comparingDouble(mob -> mob.getLocation().distanceSquared(here)))
                .limit(MAX_AT_ONCE)
                .forEach(this.guards::send);
    }

    private static boolean isPresent(Player player) {
        return !player.isDead() && player.getGameMode() != GameMode.SPECTATOR;
    }

    /** On the region of the place. */
    static boolean isWatched(Location place) {
        return !place.getNearbyPlayers(WATCHED, GuardPatrol::isPresent).isEmpty();
    }
}
