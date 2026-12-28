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
import java.util.Map;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

/** Looks after the players who are on their way for a mission. */
public final class MissionField {

    static final long PERIOD_TICKS = 40L;

    private final TaskScheduler scheduler;
    private final MissionBoard board;
    private final Map<Class<? extends MissionTask>, FieldWork> work;

    /** @param work by the class of the tasks that need something in the world */
    public MissionField(
            TaskScheduler scheduler, MissionBoard board, Map<Class<? extends MissionTask>, FieldWork> work) {
        this.scheduler = scheduler;
        this.board = board;
        this.work = Map.copyOf(work);
    }

    public void start() {
        this.scheduler.runGlobalTimer(
                task -> {
                    for (Player player : Bukkit.getOnlinePlayers()) {
                        this.scheduler.runOn(player, () -> look(player), null);
                    }
                },
                PERIOD_TICKS,
                PERIOD_TICKS);
    }

    private void look(Player player) {
        for (Assignment assignment : this.board.assignments(player.getUniqueId())) {
            MissionTask task = assignment.mission().task();
            FieldWork here = this.work.get(task.getClass());
            if (here != null && task.isOpen()) here.look(player, assignment);
        }
    }
}
