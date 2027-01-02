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
import de.datenente.cyberente.party.PartyMember;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Function;
import org.bukkit.entity.Player;
import org.jspecify.annotations.Nullable;

/** Tells the players of a party what happens to its mission: each step once, wherever it was made. */
final class PartyNews implements PartyRuns.Listener {

    private final MissionEvents events;
    private final MissionSteps steps;
    private final Messages messages;
    private final MissionRules rules;
    private final MissionBoard board;
    private final PartyRuns runs;
    private final MissionRewards rewards;
    private final MissionOverview overview;
    private final Function<UUID, @Nullable Player> online;

    /** @param online the player with this id, null if they are not on this server */
    PartyNews(
            MissionEvents events,
            MissionSteps steps,
            Messages messages,
            MissionRules rules,
            MissionBoard board,
            PartyRuns runs,
            MissionRewards rewards,
            MissionOverview overview,
            Function<UUID, @Nullable Player> online) {
        this.events = events;
        this.steps = steps;
        this.messages = messages;
        this.rules = rules;
        this.board = board;
        this.runs = runs;
        this.rewards = rewards;
        this.overview = overview;
        this.online = online;
    }

    // region Steps of a run
    @Override
    public void changed(Party party, @Nullable PartyRun before, PartyRun after, @Nullable UUID informed) {
        Mission mission = this.rules.byId(after.mission()).orElse(null);
        if (mission == null || !this.board.isEnabled()) return;
        boolean isNew = before == null || !before.id().equals(after.id());
        for (PartyMember member : party.members()) {
            UUID player = member.id();
            if (this.online.apply(player) != null) {
                if (isNew && before != null) replaced(player, before);
                tellListeners(player, mission, isNew ? null : before, after);
            }
            if (player.equals(informed)) continue;
            if (isNew) {
                if (after.active()) tell(player, online -> started(online, mission, after));
            } else {
                tellStep(player, mission, before, after);
            }
        }
    }

    /** The party has another mission now. */
    private void replaced(UUID player, PartyRun before) {
        if (!before.isOpenFor(player)) return;
        this.rules
                .byId(before.mission())
                .ifPresent(mission -> this.events.tell(listener -> listener.cancelled(player, mission)));
    }

    private void tellListeners(UUID player, Mission mission, @Nullable PartyRun before, PartyRun after) {
        if (before == null) {
            // Who has shared it goes on with it
            if (after.active() && !after.isSharedBy(player))
                this.events.tell(listener -> listener.accepted(player, mission));
        } else if (!before.isOpenFor(player)) {
            return;
        } else if (after.failed() != null) {
            this.events.tell(listener -> listener.failed(player, mission, after.failed()));
        } else if (after.isFinishedFor(player, mission)) {
            this.events.tell(listener -> listener.finished(player, mission, after.stage()));
        } else if (!after.active()) {
            this.events.tell(listener -> listener.cancelled(player, mission));
        } else if (after.deliveredBy(player) > before.deliveredBy(player)) {
            this.events.tell(listener -> listener.progressed(player, mission, after.deliveredBy(player)));
        }
    }

    private void started(Player player, Mission mission, PartyRun run) {
        Assignment assignment = run.assignment(player.getUniqueId(), mission).orElseThrow();
        int goal = assignment.progress().stage(mission).goal();
        String key = run.mode() == PartyMode.TOGETHER ? "mission.party.new-together" : "mission.party.new-alone";
        this.messages.send(player, key, mission.name(), mission.task().goal(goal));
        if (assignment.progress().isDaily()) this.messages.send(player, "mission.daily.accepted");
        this.overview.follow(player, assignment);
    }

    private void tellStep(UUID player, Mission mission, PartyRun before, PartyRun after) {
        if (!before.isOpenFor(player)) return;
        if (after.failed() != null) {
            tell(player, online -> {
                this.board.read(player);
                this.overview.failed(online, mission, after.failed());
            });
        } else if (after.isFinishedFor(player, mission)) {
            tell(player, online -> {
                this.rewards.payFinished(online, mission, () -> next(online));
            });
        } else if (!after.active()) {
            tell(player, online -> {
                this.messages.send(online, "mission.party.cancelled", mission.name());
                next(online);
            });
        } else if (after.deliveredBy(player) > before.deliveredBy(player)) {
            tell(
                    player,
                    online -> after.assignment(player, mission)
                            .ifPresent(now -> this.overview.tellProgress(online, now)));
        }
    }

    /** What the player has accepted themselves goes on. */
    private void next(Player player) {
        this.board.read(player.getUniqueId());
        this.overview.tellNext(player);
    }
    // endregion

    // region Changes of a party
    /** The player has just come into the party. */
    void joined(UUID player) {
        this.runs
                .assignment(player)
                .ifPresent(assignment -> tell(player, online -> {
                    this.messages.send(
                            online, "mission.party.joined", assignment.mission().name());
                    this.overview.tellProgress(online, assignment);
                    this.overview.supply(online, assignment);
                }));
    }

    /** The own mission of a player is over because they have joined. */
    void ended(UUID player, Mission mission) {
        tell(player, online -> this.messages.send(online, "mission.cancelled", mission.name()));
    }

    /** The player is not in the party any more. */
    void lost(UUID player, PartyRun run) {
        if (!run.isOpenFor(player) || !this.board.isEnabled()) return;
        this.rules.byId(run.mission()).ifPresent(mission -> {
            if (this.online.apply(player) != null) {
                this.events.tell(listener -> listener.cancelled(player, mission));
            }
            tell(player, online -> {
                this.messages.send(online, "mission.party.lost", mission.name());
                this.overview.tellNext(online);
            });
        });
    }
    // endregion

    private void tell(UUID player, Consumer<Player> news) {
        Player found = this.online.apply(player);
        if (found != null) this.steps.run(found, () -> {}, () -> news.accept(found));
    }
}
