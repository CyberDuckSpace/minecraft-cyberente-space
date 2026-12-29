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
import java.util.EnumMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.entity.Player;

/** Looks after the players who are on their way for a mission. */
public final class MissionField {

    static final long PERIOD_TICKS = 40L;

    private final TaskScheduler scheduler;
    private final MissionBoard board;
    private final MissionCompass compass;

    /** @param ways where the player had to go for this step */
    private record Seen(String step, World world, Map<MissionCompass.End, Way> ways) {}

    private final Map<UUID, Seen> seen = new ConcurrentHashMap<>();

    MissionField(TaskScheduler scheduler, MissionBoard board, MissionCompass compass) {
        this.scheduler = scheduler;
        this.board = board;
        this.compass = compass;
    }

    public void start() {
        this.scheduler.runGlobalTimer(
                task -> {
                    this.seen.keySet().removeIf(player -> Bukkit.getPlayer(player) == null);
                    for (Player player : Bukkit.getOnlinePlayers()) {
                        this.scheduler.runOn(player, () -> look(player), null);
                    }
                },
                PERIOD_TICKS,
                PERIOD_TICKS);
    }

    private void look(Player player) {
        this.board.tracked(player.getUniqueId()).ifPresent(assignment -> {
            Mission mission = assignment.mission();
            if (!mission.task().isOpen()) return;
            tellMoved(player, assignment);
            mission.work().look(player, assignment);
        });
    }

    /** A place can move while the player is on the way, see {@link MissionPlaces}. */
    private void tellMoved(Player player, Assignment assignment) {
        Map<MissionCompass.End, Way> ways = new EnumMap<>(MissionCompass.End.class);
        for (MissionCompass.End end : MissionCompass.End.values()) {
            end.way(assignment, player).ifPresent(way -> ways.put(end, way));
        }
        Seen now = new Seen(assignment.stepId(), player.getWorld(), ways);
        Seen before = this.seen.put(player.getUniqueId(), now);
        if (before == null
                || !before.step().equals(now.step())
                || !before.world().equals(now.world())) return;
        ways.forEach((end, way) -> {
            if (before.ways().get(end) instanceof Way.At from && way instanceof Way.At to && !from.equals(to)) {
                this.compass.moved(player, assignment, end, from, to);
            }
        });
    }
}
