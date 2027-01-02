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
import de.datenente.cyberente.space.sounds.SoundGroup;
import de.datenente.cyberente.space.storage.RewardStorage;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;
import org.jspecify.annotations.Nullable;

/** What a player does for the mission of the party: accept it, hand something in, give it up and get the reward. */
final class PartyDesk {

    private final MissionSteps steps;
    private final Messages messages;
    private final MissionRules rules;
    private final MissionBoard board;
    private final PartyRuns runs;
    private final MissionRewards rewards;
    private final HandIns handIns;
    private final RewardStorage storage;

    PartyDesk(
            MissionSteps steps,
            Messages messages,
            MissionRules rules,
            MissionBoard board,
            PartyRuns runs,
            MissionRewards rewards,
            HandIns handIns,
            RewardStorage storage) {
        this.steps = steps;
        this.messages = messages;
        this.rules = rules;
        this.board = board;
        this.runs = runs;
        this.rewards = rewards;
        this.handIns = handIns;
        this.storage = storage;
    }

    /** Whether the player may accept a mission for the party, or end the one it has. */
    boolean mayDecide(Player player) {
        UUID uuid = player.getUniqueId();
        return this.runs
                .partyOf(uuid)
                .filter(party -> party.mayAcceptMissions(uuid))
                .isPresent();
    }

    /**
     * Accepts a mission for everybody. The news tell all of them.
     *
     * @param expected the run the menu showed, it ends now; null for none
     * @param refused gets why it cannot be accepted
     */
    void accept(
            Player player,
            Mission mission,
            Leader leader,
            PartyMode mode,
            @Nullable String expected,
            Consumer<Offer> refused) {
        UUID uuid = player.getUniqueId();
        Party party = this.runs.acceptingFor(uuid).orElse(null);
        if (party == null) {
            this.messages.send(player, "mission.refused.old");
            return;
        }
        if (!mayDecide(player)) {
            this.messages.send(player, "mission.party.not-allowed");
            return;
        }
        String base = this.storage.baseForAccepted(player.getLocation());
        this.steps.step(
                player,
                () -> this.runs.accept(party, uuid, mission, leader, mode, expected, base),
                () -> {},
                answer -> {
                    if (answer.before() == null) {
                        this.messages.send(player, "mission.refused.old");
                    } else if (!answer.before().isAcceptable()) {
                        refused.accept(answer.before());
                    } else {
                        SoundGroup.MISSIONS.play(
                                player, player.getLocation(), Sound.ENTITY_VILLAGER_YES, SoundCategory.NEUTRAL, 1f, 1f);
                    }
                });
    }

    /** Whether the player can share missions at the moment. */
    boolean mayShare(Player player) {
        return this.runs.acceptingFor(player.getUniqueId()).isPresent() && mayDecide(player);
    }

    /** Tells the player why they cannot share any mission. The answer is false if they can. */
    boolean refuseSharing(Player player) {
        if (mayShare(player)) return false;
        String why = "mission.party.not-allowed";
        if (!this.runs.areOn()) why = "mission.party.share-off";
        else if (this.runs.acceptingFor(player.getUniqueId()).isEmpty()) why = "mission.party.share-nobody";
        this.messages.send(player, why);
        return true;
    }

    /**
     * Makes an accepted mission of the player that of the party. The news tell the others.
     *
     * @param expected the run the menu showed, it ends now; null for none
     * @param then gets the mission as it goes on
     */
    void share(Player player, Assignment own, PartyMode mode, @Nullable String expected, Consumer<Assignment> then) {
        if (!this.board.isEnabled()) {
            this.messages.send(player, "mission.disabled");
            return;
        }
        if (refuseSharing(player)) return;
        if (!own.mission().task().isOpen()) {
            this.messages.send(
                    player, "mission.party.share-closed", own.mission().name());
            return;
        }
        UUID uuid = player.getUniqueId();
        Party party = this.runs.acceptingFor(uuid).orElseThrow();
        long used = this.board.timers().used(own);
        this.steps.step(player, () -> this.runs.share(party, own, mode, used, expected), () -> {}, answer -> {
            this.board.learn(uuid, answer.progress());
            if (!answer.isDone()) {
                this.messages.send(player, "mission.refused.old");
                return;
            }
            this.messages.send(player, "mission.party.share-done", own.mission().name());
            answer.run().assignment(uuid, own.mission()).ifPresent(then);
            SoundGroup.MISSIONS.play(
                    player, player.getLocation(), Sound.ENTITY_VILLAGER_YES, SoundCategory.NEUTRAL, 1f, 1f);
        });
    }

    /**
     * Counts what the player has just handed in.
     *
     * @param handIn of the items, see {@link HandIns#hold}
     * @param more what to do if the player has to bring more
     * @param finished what to do once the player has the reward
     */
    void deliver(
            Player player, Assignment shown, int amount, String handIn, Consumer<Assignment> more, Runnable finished) {
        UUID uuid = player.getUniqueId();
        String base = this.storage.baseAt(player.getLocation());
        boolean isStarted = this.steps.step(
                player,
                () -> this.runs.advance(shown, amount, true, handIn, base, uuid),
                () -> this.handIns.settle(player),
                answer -> {
                    if (!answer.isCounted()) {
                        // Somebody else of the party was faster
                        this.handIns.giveBack(player, handIn);
                        this.messages.send(player, "mission.refused.old");
                        return;
                    }
                    this.handIns.counted(player, handIn);
                    if (answer.finished().contains(uuid)) handOutDue(player, finished);
                    else answer.run().assignment(uuid, shown.mission()).ifPresent(more);
                });
        // Something else began in the same moment
        if (!isStarted) this.handIns.giveBack(player, handIn);
    }

    /** Ends the mission of the party for everybody. */
    void cancel(Player player, Assignment shown) {
        Party party = this.runs.partyOf(player.getUniqueId()).orElse(null);
        if (party == null || !mayDecide(player)) {
            this.messages.send(player, "mission.party.not-allowed");
            return;
        }
        this.steps.step(player, () -> this.runs.cancel(party, shown), () -> {}, isDone -> {
            if (!isDone) this.messages.send(player, "mission.refused.old");
        });
    }

    // region Rewards
    /**
     * Hands out everything that is due once the database knows that it is not due any more.
     *
     * @param then when the player has it
     */
    void handOutDue(Player player, Runnable then) {
        UUID uuid = player.getUniqueId();
        if (!this.steps.begin(uuid)) return;
        this.runs.claimRewards(uuid).whenComplete((claim, error) -> {
            // Gone: the grant waits for the next join
            this.steps.run(player, () -> this.steps.end(uuid), () -> {
                this.steps.end(uuid);
                if (error != null) {
                    this.messages.send(player, "mission.unavailable");
                    return;
                }
                this.board.learn(uuid, claim.progress());
                this.rewards.receive(player, claim.grant());
                claim.grant().rewards().stream()
                        .filter(PartyReward::counted)
                        .map(reward -> this.rules.byId(reward.mission()))
                        .flatMap(Optional::stream)
                        .distinct()
                        .forEach(mission -> this.rewards.tellGain(player, mission));
                then.run();
            });
        });
    }

    /** Reminds a player who has something to get at a leader. */
    void tellDue(Player player) {
        this.runs.hasRewards(player.getUniqueId()).thenAccept(isDue -> {
            if (isDue) this.steps.run(player, () -> {}, () -> this.messages.send(player, "mission.progress.due"));
        });
    }
    // endregion
}
