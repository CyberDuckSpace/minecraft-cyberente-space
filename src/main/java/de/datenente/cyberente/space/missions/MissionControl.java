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
import de.datenente.cyberente.party.Party;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

/**
 * Starts and ends missions of players from outside: for admins, other plugins and what makes a mission fail. The player can
 * be offline. If the party has the mission it ends for all of them. From any thread.
 */
final class MissionControl {

    private final MissionSteps steps;
    private final Messages messages;
    private final MissionDatabase database;
    private final AdminDatabase admin;
    private final MissionBoard board;
    private final PartyRuns runs;
    private final MissionRewards rewards;
    private final MissionOverview overview;

    /** The seeds of what fails right now: it can have several reasons at once. */
    private final Set<String> failing = ConcurrentHashMap.newKeySet();

    MissionControl(
            MissionSteps steps,
            Messages messages,
            MissionDatabase database,
            AdminDatabase admin,
            MissionBoard board,
            PartyRuns runs,
            MissionRewards rewards,
            MissionOverview overview) {
        this.steps = steps;
        this.messages = messages;
        this.database = database;
        this.admin = admin;
        this.board = board;
        this.runs = runs;
        this.rewards = rewards;
        this.overview = overview;
    }

    // region Missions
    /** Accepts the next stage for the player alone, whatever level, unlocking and break say. It is tracked. */
    CompletableFuture<MissionResult> give(UUID player, Mission mission) {
        return change(player, () -> this.admin.give(player, mission), online -> {
            int goal = progress(player, mission).stage(mission).goal();
            this.messages.send(online, "mission.task.accepted", mission.task().goal(goal));
            this.board
                    .tracked(player)
                    .filter(tracked -> !tracked.isParty())
                    .ifPresentOrElse(
                            tracked -> this.overview.follow(online, tracked),
                            () -> this.messages.send(online, "mission.party.own-rests"));
        });
    }

    CompletableFuture<MissionResult> finish(UUID player, Mission mission) {
        Assignment shared = ofParty(player, mission).orElse(null);
        if (shared != null) {
            return ifOn(() -> this.runs
                    .advance(shared, shared.missing(), false, null)
                    .thenApply(answer -> result(answer.isCounted())));
        }
        return change(player, () -> this.admin.finish(player, mission), online -> {
            this.messages.send(online, "mission.task.finished-outside", mission.name());
            // Otherwise it is told with the reward
            if (mission.task()
                    .receivers(Assignment.of(player, mission, progress(player, mission)))
                    .isEmpty()) {
                this.rewards.tellGain(online, mission);
            }
            this.overview.tellNext(online);
        });
    }

    CompletableFuture<MissionResult> cancel(UUID player, Mission mission) {
        Assignment shared = ofParty(player, mission).orElse(null);
        Party party = this.runs.partyOf(player).orElse(null);
        if (shared != null && party != null) {
            return ifOn(() -> this.runs.cancel(party, shared).thenApply(MissionControl::result));
        }
        return own(
                player,
                mission,
                shown -> end(shown, () -> this.database.cancel(player, shown), online -> {
                    this.messages.send(online, "mission.cancelled", mission.name());
                    this.overview.tellNext(online);
                }));
    }

    CompletableFuture<MissionResult> fail(UUID player, Mission mission, FailReason reason) {
        return ofParty(player, mission)
                .map(shared -> fail(shared, reason))
                .orElseGet(() -> own(player, mission, shown -> fail(shown, reason)));
    }

    /** Only if this stage is still going on. */
    CompletableFuture<MissionResult> fail(Assignment shown, FailReason reason) {
        if (!this.failing.add(shown.seed())) return CompletableFuture.completedFuture(MissionResult.NOT_ACCEPTED);
        CompletableFuture<MissionResult> answer = shown.isParty()
                ? ifOn(() -> this.runs.fail(shown, reason).thenApply(MissionControl::result))
                : end(
                        shown,
                        () -> this.database.fail(shown.player(), shown, reason),
                        online -> this.overview.failed(online, shown.mission(), reason));
        return answer.whenComplete((result, error) -> this.failing.remove(shown.seed()));
    }

    private Optional<Assignment> ofParty(UUID player, Mission mission) {
        return this.runs
                .assignment(player)
                .filter(assignment -> assignment.mission().equals(mission));
    }

    /** Asks the database how it stands: the player can be offline or on another server. */
    private CompletableFuture<MissionResult> own(
            UUID player, Mission mission, Function<Assignment, CompletableFuture<MissionResult>> then) {
        return ifOn(() -> this.database.load(player).thenCompose(all -> {
            Assignment found = Assignment.of(player, mission, MissionRules.progress(all, mission));
            return found.progress().active()
                    ? then.apply(found)
                    : CompletableFuture.completedFuture(MissionResult.NOT_ACCEPTED);
        }));
    }

    private CompletableFuture<MissionResult> end(
            Assignment shown, Supplier<CompletableFuture<MissionDatabase.Change>> work, Consumer<Player> then) {
        return change(
                shown.player(),
                () -> work.get()
                        .thenApply(change -> new AdminDatabase.Answer(result(change.isDone()), change.progress())),
                then);
    }

    private static MissionResult result(boolean isDone) {
        return isDone ? MissionResult.DONE : MissionResult.NOT_ACCEPTED;
    }
    // endregion

    // region Levels, unlocking and breaks
    CompletableFuture<MissionResult> unlock(UUID player, Mission mission, boolean isUnlocked) {
        return change(player, () -> this.admin.unlock(player, mission, isUnlocked), online -> {});
    }

    CompletableFuture<MissionResult> pause(UUID player, Mission mission, long millis) {
        return change(player, () -> this.admin.pause(player, mission, millis), online -> {});
    }

    CompletableFuture<MissionResult> level(UUID player, MissionType type, int level) {
        return change(player, () -> this.admin.level(player, type, level), online -> {});
    }

    /** How everything stands. */
    CompletableFuture<Map<String, MissionProgress>> look(UUID player) {
        return this.database.load(player);
    }
    // endregion

    private MissionProgress progress(UUID player, Mission mission) {
        return MissionRules.progress(this.board.progress(player), mission);
    }

    private CompletableFuture<MissionResult> ifOn(Supplier<CompletableFuture<MissionResult>> work) {
        return this.board.isEnabled() ? work.get() : CompletableFuture.completedFuture(MissionResult.SWITCHED_OFF);
    }

    /**
     * One change of the missions of a player, behind what they do themselves at the moment.
     *
     * @param then if it is done and the player is on this server, on their thread
     */
    private CompletableFuture<MissionResult> change(
            UUID player, Supplier<CompletableFuture<AdminDatabase.Answer>> work, Consumer<Player> then) {
        return ifOn(() -> this.steps.inTurn(player, work).thenApply(answer -> {
            this.board.learn(player, answer.progress());
            Player online = Bukkit.getPlayer(player);
            if (online != null && answer.result() == MissionResult.DONE) {
                this.steps.run(online, () -> {}, () -> then.accept(online));
            }
            return answer.result();
        }));
    }
}
