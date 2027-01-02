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
package de.datenente.cyberente.space.missions.combat;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.missions.Assignment;
import de.datenente.cyberente.space.missions.FieldWork;
import de.datenente.cyberente.space.missions.MissionBoard;
import de.datenente.cyberente.space.missions.MissionCounter;
import de.datenente.cyberente.space.missions.site.Sites;
import java.util.Objects;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;

/**
 * The camps of each {@link SquadTask}. The enemies appear when a player comes close, and new ones for those that are
 * still needed. Each death is counted, whoever helped.
 */
public final class DefeatWork implements FieldWork {

    /** The enemies appear when the player is this close. */
    private static final double SIGHT = 40;

    /** At most this many at a time, a stage can have more. */
    private static final int MAX_GROUP = 4;

    private final TaskScheduler scheduler;
    private final Messages messages;
    private final Sites sites;
    private final Enemies enemies;
    private final MissionBoard board;
    private final MissionCounter counter;

    public DefeatWork(
            TaskScheduler scheduler,
            Messages messages,
            Sites sites,
            Enemies enemies,
            MissionBoard board,
            MissionCounter counter) {
        this.scheduler = scheduler;
        this.messages = messages;
        this.sites = sites;
        this.enemies = enemies;
        this.board = board;
        this.counter = counter;
    }

    @Override
    public void look(Player player, Assignment assignment) {
        if (player.isDead() || !(assignment.mission().task() instanceof SquadTask task)) return;
        assignment.place(player.getWorld()).ifPresent(place -> {
            this.sites.show(player, assignment, place, task.squad().camp());
            if (FieldWork.isNear(player, place, SIGHT) && missing(assignment) > 0) {
                this.scheduler.runAt(place, () -> gather(player, assignment, task.squad(), place));
            }
        });
    }

    private int missing(Assignment assignment) {
        return Math.min(assignment.missing(), MAX_GROUP) - this.enemies.present(assignment);
    }

    /** On the region of the place. */
    private void gather(Player player, Assignment assignment, Squad squad, Location place) {
        // Somebody has built there: they wait at the next place
        if (assignment.place(place.getWorld()).filter(place::equals).isEmpty()) return;
        boolean isFirst = this.enemies.present(assignment) == 0;
        int found = this.enemies.spawn(
                player, assignment, squad, place, missing(assignment), counted -> count(assignment, counted));
        if (isFirst && found > 0) this.messages.send(player, "mission.defeat.found");
    }

    /** Who it appeared for can have left: then it counts through somebody else of the party. */
    private void count(Assignment assignment, Runnable counted) {
        Player worker = this.board.workers(assignment.player(), assignment.stageId()).stream()
                .map(Bukkit::getPlayer)
                .filter(Objects::nonNull)
                .findFirst()
                .orElse(null);
        Assignment now =
                worker == null ? null : this.board.tracked(worker.getUniqueId()).orElse(null);
        if (now == null) counted.run();
        else this.counter.countSoon(worker, now, saved -> counted.run());
    }
}
