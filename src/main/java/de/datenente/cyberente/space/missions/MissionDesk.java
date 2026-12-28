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

import de.datenente.cyberente.menu.MenuDialogs;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.missions.gear.GearKeeper;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.logging.Logger;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * Accepting missions, handing in items and rewards. Buttons can be old and clicked from anywhere, so every step checks
 * again whether the player is still at the leader, and the database whether the step still fits.
 *
 * <p>Items leave the inventory before they are saved and come back if that fails. A finished mission is saved with
 * its reward still due, which is only cleared when the player gets it: nobody loses it by leaving. What is done
 * outside is counted here as well, so this is the only place that counts and rewards.
 */
public final class MissionDesk {

    /** While another step of the player is saved, counting waits for this long. */
    private static final long RETRY_TICKS = 5L;

    private final MissionSteps steps;
    private final TaskScheduler scheduler;
    private final Messages messages;
    private final MissionDatabase database;
    private final MissionRules rules;
    private final MissionRewards rewards;
    private final MissionBoard board;
    private final GearKeeper gear;
    private final MissionTexts texts;
    private final MissionMenu menu;
    private final MissionOverview overview;

    public MissionDesk(
            Logger logger,
            TaskScheduler scheduler,
            Messages messages,
            MissionDatabase database,
            MissionRules rules,
            MissionWallet wallet,
            MissionBoard board,
            GearKeeper gear) {
        this.steps = new MissionSteps(logger, scheduler, messages);
        this.scheduler = scheduler;
        this.messages = messages;
        this.database = database;
        this.rules = rules;
        this.board = board;
        this.gear = gear;
        this.texts = new MissionTexts(messages, wallet);
        this.rewards = new MissionRewards(this.steps, messages, database, rules, wallet, board, this.texts);
        this.menu = new MissionMenu(new MenuDialogs(scheduler, messages), messages, this.texts, rules, this);
        this.overview = new MissionOverview(this.steps, messages, database, rules, board, this.texts, this.menu, gear);
    }

    /** What works without a leader. */
    MissionOverview overview() {
        return this.overview;
    }

    // region Leader
    /**
     * Opens the menu of a leader: what the player has accepted, wherever it is from, and what this leader has. An open reward
     * comes before that: every leader hands out all of them.
     */
    void visit(Player player, Talk talk) {
        if (isAway(player, talk)) return;
        UUID uuid = player.getUniqueId();
        this.steps.step(player, () -> this.database.visit(uuid, talk.leader()), () -> {}, visit -> {
            this.board.learn(uuid, visit.progress());
            if (handOutDue(player, visit.progress())) return;
            this.board
                    .tracked(uuid)
                    .filter(tracked -> tracked.mission().leaders().contains(talk.leader()))
                    .ifPresent(tracked -> this.gear.supply(player, tracked));
            List<Assignment> accepted = this.rules.accepted(uuid, visit.progress());
            List<Offer> offers = this.rules.offers(uuid, talk.leader(), visit.progress(), visit.daily(), visit.now());
            if (offers.isEmpty() && accepted.isEmpty()) this.messages.send(player, "mission.none");
            else this.menu.leader(player, talk, visit, accepted, offers);
        });
    }

    /** Whether there was a reward to hand out. It comes before everything else, so the next one cannot replace it. */
    private boolean handOutDue(Player player, Map<String, MissionProgress> all) {
        for (Mission mission : this.rules.missions()) {
            MissionProgress progress = MissionRules.progress(all, mission);
            if (progress.reward(mission).isEmpty()) continue;
            this.rewards.handOut(player, mission, progress, () -> {});
            return true;
        }
        return false;
    }

    /** Opens one mission as it stands now, not as the list showed it. */
    void open(Player player, Mission mission, Talk talk) {
        if (isAway(player, talk)) return;
        UUID uuid = player.getUniqueId();
        this.steps.step(player, () -> this.database.visit(uuid, talk.leader()), () -> {}, visit -> {
            this.board.learn(uuid, visit.progress());
            List<Assignment> accepted = this.rules.accepted(uuid, visit.progress());
            Assignment running = accepted.stream()
                    .filter(assignment -> assignment.mission().equals(mission))
                    .findFirst()
                    .orElse(null);
            if (running != null) {
                boolean isTracked = this.board.tracked(uuid, mission).isPresent();
                this.menu.mission(player, talk, running, isTracked);
                return;
            }
            this.rules.offers(uuid, talk.leader(), visit.progress(), visit.daily(), visit.now()).stream()
                    .filter(offer -> offer.mission().equals(mission))
                    .findFirst()
                    .ifPresentOrElse(
                            offer -> this.menu.offer(player, talk, offer, !accepted.isEmpty()),
                            () -> this.messages.send(player, "mission.none"));
        });
    }

    /** @param tracking whether the player wants to work on it at once */
    void accept(Player player, Mission mission, Talk talk, Tracking tracking) {
        if (isAway(player, talk)) return;
        if (!mission.leaders().contains(talk.leader()) || !mission.task().isOpen()) {
            this.messages.send(player, "mission.none");
            return;
        }
        UUID uuid = player.getUniqueId();
        if (handOutDue(player, this.board.progress(uuid))) return;
        this.steps.step(
                player, () -> this.database.accept(uuid, mission, talk.leader(), tracking), () -> {}, answer -> {
                    if (answer.isRefused()) {
                        refuse(player, answer.before());
                        return;
                    }
                    this.board.learn(uuid, answer.progress());
                    MissionProgress progress = MissionRules.progress(answer.progress(), mission);
                    this.messages.send(
                            player,
                            "mission.task.accepted",
                            mission.task().goal(progress.stage(mission).goal()));
                    if (progress.isDaily()) this.messages.send(player, "mission.daily.accepted");
                    this.board
                            .tracked(uuid, mission)
                            .ifPresentOrElse(
                                    tracked -> this.overview.follow(player, tracked),
                                    () -> this.messages.send(player, "mission.task.later"));
                    player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_YES, SoundCategory.NEUTRAL, 1f, 1f);
                });
    }

    private void refuse(Player player, Offer offer) {
        String name = offer.mission().name();
        switch (offer.state()) {
            case BREAK ->
                this.messages.send(player, "mission.refused.break", name, MissionTexts.duration(offer.waitMillis()));
            case LOCKED ->
                this.messages.send(player, "mission.refused.locked", name, this.texts.missing(offer.missing()));
            case ACTIVE -> this.messages.send(player, "mission.refused.active", name);
            case FULL -> this.messages.send(player, "mission.refused.full", MissionRules.MAX_ACCEPTED);
            default -> this.messages.send(player, "mission.task.finished", name);
        }
    }

    /** Gives the thing to deliver; again if it is lost. */
    void fetch(Player player, Assignment shown, Talk talk) {
        if (isAway(player, talk) || isOld(player, shown)) return;
        MissionItem item = shown.item().orElseThrow();
        if (item.count(player.getInventory()) > 0) {
            this.messages.send(player, "mission.transport.carried");
            return;
        }
        if (!this.gear.hand(player, item.create(1))) return;
        this.messages.send(player, "mission.transport.fetched");
        tellWays(player, shown);
        player.playSound(player.getLocation(), Sound.ENTITY_ITEM_PICKUP, SoundCategory.NEUTRAL, 1f, 0.8f);
    }

    /** {@code shown} is what the menu showed; only this menu can change it. */
    void deliver(Player player, Assignment shown, Talk talk) {
        if (isAway(player, talk) || isOld(player, shown) || this.steps.isBusy(player.getUniqueId())) return;
        Mission mission = shown.mission();
        List<MissionStage.Reward> taken = take(player, shown, talk.leader());
        if (taken.isEmpty()) {
            this.messages.send(
                    player, "mission.task.missing", shown.item().orElseThrow().name());
            return;
        }
        int amount = taken.stream().mapToInt(MissionStage.Reward::amount).sum();
        UUID uuid = player.getUniqueId();
        Runnable giveBack = () -> player.give(stacks(taken));
        this.steps.step(player, () -> this.database.deliver(uuid, shown, amount), giveBack, progress -> {
            this.board.update(uuid, mission, progress);
            if (progress.reward(mission).isPresent()) {
                this.rewards.handOut(player, mission, progress, () -> this.overview.tellNext(player));
                return;
            }
            this.messages.send(
                    player,
                    "mission.task.handed-in",
                    MissionTexts.items(this.messages, taken),
                    progress.missing(mission));
            tellWays(player, Assignment.of(uuid, mission, progress));
        });
    }

    /** Takes what this leader gets and the player has: kind after kind, as long as each is complete. */
    private static List<MissionStage.Reward> take(Player player, Assignment shown, Leader leader) {
        List<MissionStage.Reward> taken = new ArrayList<>();
        int amount = 0;
        Assignment step = shown;
        while (amount < shown.missing() && step.isReceivedBy(leader)) {
            MissionItem item = step.item().orElseThrow();
            int wanted = step.mission().task().wanted(step);
            int found = item.take(player.getInventory(), wanted);
            if (found > 0) taken.add(new MissionStage.Reward(item, found));
            if (found < wanted) break;
            amount += found;
            step = shown.at(shown.progress().delivered() + amount);
        }
        return taken;
    }

    private static List<ItemStack> stacks(List<MissionStage.Reward> items) {
        return items.stream()
                .flatMap(kind -> kind.item().stacks(kind.amount()).stream())
                .toList();
    }

    /** Whether the mission went on or rests since the menu was shown. */
    private boolean isOld(Player player, Assignment shown) {
        boolean same = this.board
                .tracked(player.getUniqueId(), shown.mission())
                .filter(now -> now.stepId().equals(shown.stepId()))
                .isPresent();
        if (!same) this.messages.send(player, "mission.refused.old");
        return !same;
    }

    private boolean isAway(Player player, Talk talk) {
        if (!this.board.isEnabled()) {
            this.messages.send(player, "mission.disabled");
            return true;
        }
        if (talk.near().getAsBoolean()) return false;
        this.messages.send(
                player,
                "mission.too-far-from",
                talk.leader().name(this.messages),
                talk.leader().place(this.messages));
        return true;
    }
    // endregion

    // region Counting
    /**
     * Counts something the player did outside. From any thread.
     *
     * @param done whether it is saved
     * @return false if the player is in the middle of another step: try again later
     */
    public boolean count(Player player, Mission mission, Consumer<Boolean> done) {
        UUID uuid = player.getUniqueId();
        if (!this.steps.begin(uuid)) return false;
        this.database.advance(uuid, mission).whenComplete((progress, error) -> {
            this.steps.end(uuid);
            if (error == null) this.board.update(uuid, mission, progress);
            done.accept(error == null);
            if (error != null) return;
            this.steps.run(player, () -> {}, () -> {
                if (progress.active()) {
                    tell(player, Assignment.of(uuid, mission, progress));
                } else if (progress.reward(mission).isPresent()) {
                    this.messages.send(player, "mission.task.finished-outside", mission.name());
                    this.rewards.tellGain(player, mission);
                    this.overview.tellNext(player);
                }
            });
        });
        return true;
    }

    /** The same for things that cannot be done again: waits for the other step. */
    public void countSoon(Player player, Mission mission, Consumer<Boolean> done) {
        if (count(player, mission, done)) return;
        Runnable gone = () -> done.accept(false);
        if (this.scheduler.runOnLater(player, () -> countSoon(player, mission, done), gone, RETRY_TICKS) == null) {
            gone.run();
        }
    }
    // endregion

    private void tell(Player player, Assignment assignment) {
        player.sendMessage(this.texts.progress(player, assignment));
        tellWays(player, assignment);
    }

    private void tellWays(Player player, Assignment assignment) {
        this.texts.ways(assignment, player).forEach(player::sendMessage);
    }
}
