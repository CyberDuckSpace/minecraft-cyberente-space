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
import de.datenente.cyberente.space.SpaceKeys;
import de.datenente.cyberente.space.modes.SpaceMode;
import de.datenente.cyberente.space.waiting.PlayerMarks;
import de.datenente.cyberente.space.waiting.WaitingItems;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Logger;
import java.util.stream.Collectors;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;

/**
 * Hands out what a finished stage brings, and tells what it unlocked. For the {@link MissionDesk}.
 *
 * <p>The database gives a reward away as a {@link RewardGrant} of this server. The items reach the player file together
 * with the id of the grant ({@link PlayerMarks}), and only then does the database forget it. If the player leaves or the
 * server crashes in between, the player gets the grant at the next join here, and never twice.
 */
final class MissionRewards {

    /** The {@link RewardGrant}s the player file has. */
    private static final NamespacedKey RECEIVED = SpaceKeys.of("mission_grants");

    /** As an Adventure sound, which needs no registry of the server. */
    private static final Sound DONE =
            Sound.sound(Key.key("ui.toast.challenge_complete"), Sound.Source.NEUTRAL, 0.7f, 1f);

    private final Logger logger;
    private final MissionSteps steps;
    private final Messages messages;
    private final MissionDatabase database;
    private final MissionRules rules;
    private final MissionWallet wallet;
    private final MissionBoard board;
    private final MissionTexts texts;
    private final SpaceMode mode;

    MissionRewards(
            Logger logger,
            MissionSteps steps,
            Messages messages,
            MissionDatabase database,
            MissionRules rules,
            MissionWallet wallet,
            MissionBoard board,
            MissionTexts texts,
            SpaceMode mode) {
        this.logger = logger;
        this.steps = steps;
        this.messages = messages;
        this.database = database;
        this.rules = rules;
        this.wallet = wallet;
        this.board = board;
        this.texts = texts;
        this.mode = mode;
    }

    /**
     * Hands out the due items once the database knows that they are not due any more.
     *
     * @param then when the player has them
     */
    void handOut(Player player, Mission mission, MissionProgress finished, Runnable then) {
        MissionStage stage = finished.reward(mission).orElseThrow();
        UUID uuid = player.getUniqueId();
        if (!this.steps.begin(uuid)) return;
        this.database.claimReward(uuid, mission, stage.number()).whenComplete((claim, error) -> {
            // Gone: the grant waits for the next join
            this.steps.run(player, () -> this.steps.end(uuid), () -> {
                this.steps.end(uuid);
                if (error != null) {
                    this.messages.send(player, "mission.unavailable");
                    return;
                }
                this.board.update(uuid, mission, claim.progress());
                receive(player, claim.grant());
                // Otherwise it was told when it was counted
                if (!mission.task()
                        .receivers(Assignment.of(uuid, mission, finished))
                        .isEmpty()) {
                    tellGain(player, mission);
                }
                then.run();
            });
        });
    }

    /** Hands out what is still open from before: the player left or the server crashed. When he joins. */
    void handOutOpen(Player player) {
        UUID uuid = player.getUniqueId();
        this.database.openGrants(uuid).whenComplete((open, error) -> {
            if (error != null) {
                this.logger.warning(
                        "The open mission rewards of " + uuid + " follow at the next join: " + error.getMessage());
                return;
            }
            this.steps.run(player, () -> {}, () -> {
                Set<String> ids = open.stream().map(RewardGrant::id).collect(Collectors.toSet());
                marks(player).keepOnly(ids);
                open.forEach(grant -> receive(player, grant));
            });
        });
    }

    /**
     * Gives what the grant brings, unless the player file says that the player has it already; then the database forgets
     * it. On the player's thread.
     */
    void receive(Player player, RewardGrant grant) {
        // In a minigame they have another inventory: it follows once they are back
        if (grant.isEmpty() || !this.mode.hasTrade(player)) return;
        PlayerMarks marks = marks(player);
        if (!marks.has(grant.id())) {
            if (grant.rewards().stream().anyMatch(reward -> stage(reward).isEmpty())) {
                // It waits until the mission is in the file again
                this.logger.warning("A reward of " + player.getName() + " is for a mission that is not in the file");
                return;
            }
            grant.rewards().forEach(reward -> giveItems(player, reward));
            marks.add(grant.id());
            // Items and mark in one save: a crash keeps both or neither
            WaitingItems.save(player);
            this.wallet.payOut(player.getUniqueId());
            this.wallet.handOutItems(player, amount -> {});
            grant.rewards().forEach(reward -> tell(player, reward));
            player.playSound(DONE);
        }
        this.database
                .finishGrant(player.getUniqueId(), grant.id())
                .thenRun(() -> this.steps.run(player, () -> {}, () -> marks.remove(grant.id())));
    }

    private static PlayerMarks marks(Player player) {
        return new PlayerMarks(player.getPersistentDataContainer(), RECEIVED);
    }

    private void giveItems(Player player, PartyReward reward) {
        stage(reward).ifPresent(stage -> {
            // What does not fit is dropped
            player.give(stage.rewards().stream()
                    .flatMap(kind -> kind.item().stacks(kind.amount()).stream())
                    .toList());
            player.giveExp(stage.experience());
        });
    }

    private void tell(Player player, PartyReward reward) {
        Mission mission = this.rules.byId(reward.mission()).orElse(null);
        MissionStage stage = stage(reward).orElse(null);
        if (mission == null || stage == null) return;
        this.messages.send(
                player, "mission.task.done", mission.name(), stage.number(), this.texts.reward(stage, reward.coins()));
        if (reward.share().parts() > 1) {
            this.messages.send(player, "mission.party.shared", reward.share().parts());
        }
        if (!reward.counted()) this.messages.send(player, "mission.party.not-counted", mission.name());
    }

    /** The stage with what this player gets for it; empty if the mission is not in the file at the moment. */
    private Optional<MissionStage> stage(PartyReward reward) {
        return this.rules
                .byId(reward.mission())
                .map(mission -> reward.share().of(mission.stageAfter(reward.stage() - 1)));
    }

    /** A new level and what is unlocked by the stage that was finished just now. */
    void tellGain(Player player, Mission finished) {
        MissionRules.Gain gain = this.rules.gain(finished, this.board.progress(player.getUniqueId()));
        if (gain.level() != null) {
            this.messages.send(
                    player,
                    "mission.level.up",
                    this.texts.type(finished.type()),
                    gain.level().level());
        }
        if (gain.unlocked().isEmpty()) return;
        List<Component> names = gain.unlocked().stream()
                .map(mission -> this.messages.text(
                        "mission.level.unlocked-mission", mission.name(), this.texts.names(mission.leaders())))
                .toList();
        this.messages.send(player, "mission.level.unlocked", Component.join(JoinConfiguration.commas(true), names));
    }
}
