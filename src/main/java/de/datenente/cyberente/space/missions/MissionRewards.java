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
import de.datenente.cyberente.space.waiting.WaitingItems;
import java.util.List;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;

/** Hands out what a finished stage brings, and tells what it unlocked. For the {@link MissionDesk}. */
final class MissionRewards {

    private final MissionSteps steps;
    private final Messages messages;
    private final MissionDatabase database;
    private final MissionRules rules;
    private final MissionWallet wallet;
    private final MissionBoard board;
    private final MissionTexts texts;

    MissionRewards(
            MissionSteps steps,
            Messages messages,
            MissionDatabase database,
            MissionRules rules,
            MissionWallet wallet,
            MissionBoard board,
            MissionTexts texts) {
        this.steps = steps;
        this.messages = messages;
        this.database = database;
        this.rules = rules;
        this.wallet = wallet;
        this.board = board;
        this.texts = texts;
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
        this.database.claimReward(uuid, mission, stage.number()).whenComplete((progress, error) -> {
            Runnable gone = () -> {
                this.steps.end(uuid);
                if (error == null) this.database.returnReward(uuid, mission, stage.number());
            };
            this.steps.run(player, gone, () -> {
                this.steps.end(uuid);
                if (error != null) {
                    this.messages.send(player, "mission.unavailable");
                    return;
                }
                this.board.update(uuid, mission, progress);
                give(player, mission, stage, finished.rewardCoins(mission));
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

    /** @param stage with the items of this player */
    void give(Player player, Mission mission, MissionStage stage, int coins) {
        // What does not fit is dropped
        player.give(stage.rewards().stream()
                .flatMap(kind -> kind.item().stacks(kind.amount()).stream())
                .toList());
        player.giveExp(stage.experience());
        // The database has given it away, a crash must not take it back
        WaitingItems.save(player);
        this.wallet.payOut(player.getUniqueId());
        this.wallet.handOutItems(player, amount -> {});
        this.messages.send(
                player, "mission.task.done", mission.name(), stage.number(), this.texts.reward(stage, coins));
        player.playSound(player.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, SoundCategory.NEUTRAL, 0.7f, 1f);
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
