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

import de.datenente.cyberente.hibernate.database.PlayerDatabase;
import de.datenente.cyberente.menu.Menus;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.features.CreativeFree;
import de.datenente.cyberente.space.menus.Windows;
import de.datenente.cyberente.space.missions.gear.GearKeeper;
import de.datenente.cyberente.space.modes.SpaceMode;
import de.datenente.cyberente.space.sounds.SoundGroup;
import de.datenente.cyberente.space.storage.RewardStorage;
import de.datenente.cyberente.space.waiting.PutAway;
import de.datenente.cyberente.space.waiting.WaitingRoom;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.logging.Logger;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;
import org.bukkit.event.Listener;
import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * Accepting missions, handing in items and rewards. Buttons can be old and clicked from anywhere, so every step checks
 * again whether the player is still at the leader, and the database whether the step still fits.
 *
 * <p>Items leave the inventory before they are counted and come back if that fails ({@link HandIns}). A finished mission is saved with
 * its reward still due, which is only cleared when the player or their storage gets it: nobody loses it by leaving or a crash
 * ({@link MissionRewards}). What is done
 * outside is up to the {@link MissionCounter}, and what is for a whole party to the {@link PartyDesk}.
 */
public final class MissionDesk {

    private final MissionSteps steps;
    private final Messages messages;
    private final MissionDatabase database;
    private final MissionRules rules;
    private final MissionRewards rewards;
    private final HandIns handIns;
    private final MissionBoard board;
    private final GearKeeper gear;
    private final MissionTexts texts;
    private final MissionMenu menu;
    private final MissionOverview overview;
    private final PartyRuns runs;
    private final RewardStorage storage;
    private final CreativeFree free;
    private final PartyDesk party;
    private final MissionControl control;
    private final MissionCounter counter;
    private final Windows windows;

    public MissionDesk(
            Logger logger,
            TaskScheduler scheduler,
            Messages messages,
            Menus menus,
            MissionDatabase database,
            MissionRules rules,
            MissionWallet wallet,
            SpaceMode mode,
            MissionBoard board,
            GearKeeper gear,
            PartyRuns runs,
            AdminDatabase admin,
            MissionCompass compass,
            RewardStorage storage,
            CreativeFree free) {
        this.steps = new MissionSteps(scheduler, messages);
        this.windows = new Windows(scheduler, messages, menus);
        this.messages = messages;
        this.database = database;
        this.rules = rules;
        this.board = board;
        this.gear = gear;
        this.runs = runs;
        this.storage = storage;
        this.free = free;
        this.texts = new MissionTexts(messages, wallet, board.timers(), gear);
        this.rewards = new MissionRewards(
                logger, this.steps, messages, database, rules, wallet, board, this.texts, mode, storage);
        this.handIns = new HandIns(logger, scheduler, this.steps, messages, database, new WaitingRoom(scheduler));
        this.party = new PartyDesk(this.steps, messages, rules, board, runs, this.rewards, this.handIns, storage);
        PartyMenu partyMenu = new PartyMenu(menus, messages, rules, runs, this.party, this);
        this.menu = new MissionMenu(menus, messages, this.texts, rules, this, partyMenu, compass);
        this.overview = new MissionOverview(
                this.steps, messages, database, rules, board, this.texts, this.menu, gear, this.party, partyMenu);
        this.control =
                new MissionControl(this.steps, messages, database, admin, board, runs, this.rewards, this.overview);
        this.counter = new MissionCounter(
                this.steps,
                scheduler,
                messages,
                database,
                board,
                runs,
                this.rewards,
                this.handIns,
                this.overview,
                this.control);
    }

    /** Hands out what did not arrive before, when the player joins. */
    Listener openRewards() {
        return new OpenRewards(this.rewards, this.handIns);
    }

    /** What works without a leader. */
    MissionOverview overview() {
        return this.overview;
    }

    /** Counts what is done outside. */
    MissionCounter counter() {
        return this.counter;
    }

    /** Starts and ends missions from outside. */
    MissionControl control() {
        return this.control;
    }

    /** The orders of admins. */
    MissionAdmin admin(Logger logger, PlayerDatabase players) {
        return new MissionAdmin(
                logger, this.messages, players, this.rules, this.control, this.runs, this.texts, this.windows);
    }

    /** What is only for parties. */
    PartyDesk party() {
        return this.party;
    }

    /** Tells a party what happens to its mission. */
    PartyNews news(MissionEvents events, Function<UUID, @Nullable Player> online) {
        return new PartyNews(
                events,
                this.steps,
                this.messages,
                this.rules,
                this.board,
                this.runs,
                this.rewards,
                this.overview,
                online);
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
            if (visit.isPartyRewardDue()) {
                this.party.handOutDue(player, () -> {});
                return;
            }
            this.board
                    .tracked(uuid)
                    .filter(tracked -> tracked.mission().leaders().contains(talk.leader()))
                    .ifPresent(tracked -> this.gear.supply(player, tracked));
            List<Assignment> accepted = this.board.accepted(uuid);
            List<Offer> offers = offers(player, talk, visit);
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

    private List<Offer> offers(Player player, Talk talk, MissionDatabase.Visit visit) {
        UUID uuid = player.getUniqueId();
        int room = this.runs.acceptingFor(uuid).isPresent() ? MissionRules.UNLIMITED : MissionRules.MAX_ACCEPTED;
        return this.rules.offers(uuid, talk.leader(), visit.progress(), visit.daily(), visit.now(), room);
    }

    /** Opens an accepted mission as it stands now, not as the list showed it. */
    void open(Player player, Assignment shown, Talk talk) {
        look(player, talk, visit -> {
            UUID uuid = player.getUniqueId();
            this.board.accepted(uuid).stream()
                    .filter(now -> now.mission().equals(shown.mission()) && now.isParty() == shown.isParty())
                    .findFirst()
                    .ifPresentOrElse(
                            now -> this.menu.mission(player, talk, now, isTracked(uuid, now)),
                            () -> this.messages.send(player, "mission.refused.old"));
        });
    }

    private boolean isTracked(UUID player, Assignment assignment) {
        return this.board.tracked(player).filter(assignment::equals).isPresent();
    }

    /** The same for one that can be accepted. If it is accepted meanwhile it shows that. */
    void open(Player player, Mission mission, Talk talk) {
        look(player, talk, visit -> {
            UUID uuid = player.getUniqueId();
            List<Assignment> accepted = this.board.accepted(uuid);
            Offer offer = offers(player, talk, visit).stream()
                    .filter(found -> found.mission().equals(mission))
                    .findFirst()
                    .orElse(null);
            if (offer != null) {
                this.menu.offer(player, talk, offer, !accepted.isEmpty());
                return;
            }
            accepted.stream()
                    .filter(assignment -> assignment.mission().equals(mission))
                    .findFirst()
                    .ifPresentOrElse(
                            running -> this.menu.mission(player, talk, running, isTracked(uuid, running)),
                            () -> this.messages.send(player, "mission.none"));
        });
    }

    /** Asks the database how everything stands. */
    private void look(Player player, Talk talk, Consumer<MissionDatabase.Visit> then) {
        if (isAway(player, talk)) return;
        UUID uuid = player.getUniqueId();
        this.steps.step(player, () -> this.database.visit(uuid, talk.leader()), () -> {}, visit -> {
            this.board.learn(uuid, visit.progress());
            then.accept(visit);
        });
    }

    /** @param tracking whether the player wants to work on it at once */
    void accept(Player player, Mission mission, Talk talk, Tracking tracking) {
        if (isAway(player, talk) || isClosed(player, mission, talk)) return;
        UUID uuid = player.getUniqueId();
        if (this.runs.acceptingFor(uuid).isPresent()) {
            // The player has come into a party meanwhile
            this.messages.send(player, "mission.refused.old");
            return;
        }
        if (handOutDue(player, this.board.progress(uuid))) return;
        String base = this.storage.baseForAccepted(player.getLocation());
        this.steps.step(
                player, () -> this.database.accept(uuid, mission, talk.leader(), tracking, base), () -> {}, answer -> {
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
                    SoundGroup.MISSIONS.play(
                            player, player.getLocation(), Sound.ENTITY_VILLAGER_YES, SoundCategory.NEUTRAL, 1f, 1f);
                });
    }

    /** @param expected see {@link PartyDesk#accept} */
    void acceptForParty(Player player, Mission mission, Talk talk, PartyMode mode, @Nullable String expected) {
        if (isAway(player, talk) || isClosed(player, mission, talk)) return;
        this.party.accept(player, mission, talk.leader(), mode, expected, offer -> refuse(player, offer));
    }

    private boolean isClosed(Player player, Mission mission, Talk talk) {
        if (mission.leaders().contains(talk.leader()) && mission.task().isOpen()) return false;
        this.messages.send(player, "mission.none");
        return true;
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
        this.overview.tellWays(player, shown);
        SoundGroup.MISSIONS.play(
                player, player.getLocation(), Sound.ENTITY_ITEM_PICKUP, SoundCategory.NEUTRAL, 1f, 0.8f);
    }

    /** {@code shown} is what the menu showed; only this menu can change it. */
    void deliver(Player player, Assignment shown, Talk talk) {
        if (isAway(player, talk) || isOld(player, shown) || this.steps.isBusy(player.getUniqueId())) return;
        if (PutAway.isOn(player)) {
            this.messages.send(player, "build.no-trade");
            return;
        }
        Mission mission = shown.mission();
        // What a leader gave along is always handed over
        boolean isFree = this.free.missions(player) && shown.sender().isEmpty();
        List<MissionStage.Reward> taken = take(player, shown, talk.leader(), isFree);
        if (taken.isEmpty()) {
            this.messages.send(
                    player, "mission.task.missing", shown.item().orElseThrow().name());
            return;
        }
        int amount = taken.stream().mapToInt(MissionStage.Reward::amount).sum();
        UUID uuid = player.getUniqueId();
        String handIn = this.handIns.hold(player, isFree ? List.of() : stacks(taken));
        Consumer<Assignment> more = next -> {
            this.messages.send(
                    player, "mission.task.handed-in", MissionTexts.items(this.messages, taken), next.missing());
            this.overview.tellWays(player, next);
        };
        if (shown.isParty()) {
            this.party.deliver(player, shown, amount, handIn, more, () -> this.overview.tellNext(player));
            return;
        }
        String base = this.storage.baseAt(player.getLocation());
        boolean isStarted = this.steps.step(
                player,
                () -> this.database.deliver(uuid, shown, amount, handIn, base),
                () -> this.handIns.settle(player),
                progress -> {
                    this.handIns.counted(player, handIn);
                    this.board.update(uuid, mission, progress);
                    if (progress.reward(mission).isPresent()) {
                        this.rewards.handOut(player, mission, progress, () -> this.overview.tellNext(player));
                        return;
                    }
                    more.accept(Assignment.of(uuid, mission, progress));
                });
        // Something else began in the same moment
        if (!isStarted) this.handIns.giveBack(player, handIn);
    }

    /**
     * Takes what this leader gets and the player has: kind after kind, as long as each is complete.
     *
     * @param isFree nothing is taken, and it is always enough
     */
    private static List<MissionStage.Reward> take(Player player, Assignment shown, Leader leader, boolean isFree) {
        List<MissionStage.Reward> taken = new ArrayList<>();
        int amount = 0;
        Assignment step = shown;
        while (amount < shown.missing() && step.isReceivedBy(leader)) {
            MissionItem item = step.item().orElseThrow();
            int wanted = step.mission().task().wanted(step);
            int found = isFree ? wanted : item.take(player.getInventory(), wanted);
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
}
