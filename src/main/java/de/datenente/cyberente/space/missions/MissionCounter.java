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

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.TaskScheduler;
import java.util.UUID;
import java.util.function.Consumer;
import org.bukkit.entity.Player;

/** Counts what players do outside, for themselves or for their party. From any thread. */
public final class MissionCounter {

    private final MissionSteps steps;
    private final TaskScheduler scheduler;
    private final Messages messages;
    private final MissionDatabase database;
    private final MissionBoard board;
    private final PartyRuns runs;
    private final MissionRewards rewards;
    private final MissionOverview overview;
    private final MissionControl control;

    MissionCounter(
            MissionSteps steps,
            TaskScheduler scheduler,
            Messages messages,
            MissionDatabase database,
            MissionBoard board,
            PartyRuns runs,
            MissionRewards rewards,
            MissionOverview overview,
            MissionControl control) {
        this.steps = steps;
        this.scheduler = scheduler;
        this.messages = messages;
        this.database = database;
        this.board = board;
        this.runs = runs;
        this.rewards = rewards;
        this.overview = overview;
        this.control = control;
    }

    /**
     * Counts one more for the stage.
     *
     * @param done whether it is saved
     * @return false if the player is in the middle of another step: try again later
     */
    public boolean count(Player player, Assignment shown, Consumer<Boolean> done) {
        return shown.isParty() ? countForParty(player, shown, false, done) : countOwn(player, shown.mission(), done);
    }

    /** The same for what is there once for each step: the second one of a party who does it at the same moment is too late. */
    public boolean countStep(Player player, Assignment shown, Consumer<Boolean> done) {
        return shown.isParty() ? countForParty(player, shown, true, done) : countOwn(player, shown.mission(), done);
    }

    /** Like {@link #count} for things that cannot be done again: waits for the other step. */
    public void countSoon(Player player, Assignment shown, Consumer<Boolean> done) {
        if (count(player, shown, done)) return;
        Runnable gone = () -> done.accept(false);
        // The other step can have shared the mission with the party
        Runnable again = () -> countSoon(
                player,
                this.board
                        .tracked(player.getUniqueId())
                        .filter(now -> now.stageId().equals(shown.stageId()))
                        .orElse(shown),
                done);
        if (this.scheduler.runOnLater(player, again, gone, MissionSteps.RETRY_TICKS) == null) {
            gone.run();
        }
    }

    /**
     * Something went wrong: the mission fails if it says so in {@code missions.json}.
     *
     * @return whether it does
     */
    public boolean report(Assignment shown, FailReason reason) {
        if (!shown.mission().failing().isOn(reason)) return false;
        this.control.fail(shown, reason);
        return true;
    }

    /** The news tell the party. */
    private boolean countForParty(Player player, Assignment shown, boolean isExact, Consumer<Boolean> done) {
        UUID uuid = player.getUniqueId();
        if (!this.steps.begin(uuid)) return false;
        this.runs.advance(shown, 1, isExact, null).whenComplete((answer, error) -> {
            this.steps.end(uuid);
            done.accept(error == null && answer.isCounted());
        });
        return true;
    }

    private boolean countOwn(Player player, Mission mission, Consumer<Boolean> done) {
        UUID uuid = player.getUniqueId();
        if (!this.steps.begin(uuid)) return false;
        this.database.advance(uuid, mission).whenComplete((progress, error) -> {
            this.steps.end(uuid);
            if (error == null) this.board.update(uuid, mission, progress);
            done.accept(error == null);
            if (error != null) return;
            this.steps.run(player, () -> {}, () -> {
                if (progress.active()) {
                    this.overview.tellProgress(player, Assignment.of(uuid, mission, progress));
                } else if (progress.reward(mission).isPresent()) {
                    this.messages.send(player, "mission.task.finished-outside", mission.name());
                    this.rewards.tellGain(player, mission);
                    this.overview.tellNext(player);
                }
            });
        });
        return true;
    }
}
