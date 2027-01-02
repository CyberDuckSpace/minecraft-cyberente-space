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
import de.datenente.cyberente.space.missions.gear.GearKeeper;
import de.datenente.cyberente.space.sounds.SoundGroup;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.title.Title;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;
import org.jspecify.annotations.Nullable;

/**
 * What players can do with their accepted missions, also without a leader: look at them, choose the one that makes progress
 * and give one up.
 */
public final class MissionOverview {

    private final MissionSteps steps;
    private final Messages messages;
    private final MissionDatabase database;
    private final MissionRules rules;
    private final MissionBoard board;
    private final MissionTexts texts;
    private final MissionMenu menu;
    private final GearKeeper gear;
    private final PartyDesk party;
    private final PartyMenu partyMenu;

    MissionOverview(
            MissionSteps steps,
            Messages messages,
            MissionDatabase database,
            MissionRules rules,
            MissionBoard board,
            MissionTexts texts,
            MissionMenu menu,
            GearKeeper gear,
            PartyDesk party,
            PartyMenu partyMenu) {
        this.steps = steps;
        this.messages = messages;
        this.database = database;
        this.rules = rules;
        this.board = board;
        this.texts = texts;
        this.menu = menu;
        this.gear = gear;
        this.party = party;
        this.partyMenu = partyMenu;
    }

    // region Looking
    /** Opens the accepted missions, or tells where to get some. */
    void show(Player player) {
        load(player, (all, accepted) -> {
            boolean isDue = this.rules.missions().stream()
                    .anyMatch(mission ->
                            MissionRules.progress(all, mission).reward(mission).isPresent());
            if (isDue) this.messages.send(player, "mission.progress.due");
            else this.party.tellDue(player);
            if (!accepted.isEmpty()) {
                this.menu.accepted(player, accepted);
                return;
            }
            if (!isDue) this.messages.send(player, "mission.progress.none-by", this.texts.everybody());
            int completed = this.rules.missions().stream()
                    .mapToInt(mission -> MissionRules.progress(all, mission).completed())
                    .sum();
            this.messages.send(player, "mission.progress.count", completed);
        });
    }

    /** Opens the levels of all types. */
    void showLevels(Player player) {
        load(player, (all, accepted) -> this.menu.levels(player, all));
    }

    /** What can be typed after {@code /mission track}. */
    List<String> acceptedIds(Player player) {
        return this.board.accepted(player.getUniqueId()).stream()
                .map(assignment -> assignment.mission().id())
                .toList();
    }

    /** Asks the database, not the board: another server can have changed something. */
    private void load(Player player, BiConsumer<Map<String, MissionProgress>, List<Assignment>> then) {
        if (isOff(player)) return;
        UUID uuid = player.getUniqueId();
        this.steps.step(player, () -> this.database.load(uuid), () -> {}, all -> {
            this.board.learn(uuid, all);
            then.accept(all, this.board.accepted(uuid));
        });
    }

    private boolean isOff(Player player) {
        if (this.board.isEnabled()) return false;
        this.messages.send(player, "mission.disabled");
        return true;
    }
    // endregion

    // region Choosing
    /** {@code /mission track <id>}. */
    void track(Player player, String id) {
        load(player, (all, accepted) -> find(player, accepted, id).ifPresent(found -> track(player, found, null)));
    }

    /**
     * From now on this mission makes progress and the one before rests. It costs nothing.
     *
     * @param talk the leader where this was clicked, null without one
     */
    void track(Player player, Assignment shown, @Nullable Talk talk) {
        UUID uuid = player.getUniqueId();
        if (shown.isParty() || this.partyMenu.areOwnResting(player)) {
            this.messages.send(player, "mission.party.own-rests");
            return;
        }
        change(player, () -> this.database.track(uuid, shown), all -> {
            Assignment tracked = Assignment.of(uuid, shown.mission(), MissionRules.progress(all, shown.mission()));
            this.messages.send(player, "mission.tracked", shown.mission().name());
            follow(player, tracked);
            // There can be something to hand in here
            if (talk != null && talk.near().getAsBoolean()) this.menu.mission(player, talk, tracked, true);
        });
    }

    /** Ends a mission. Only what was done for this stage and the items it handed out are gone. */
    void cancel(Player player, Assignment shown) {
        if (shown.isParty()) {
            this.party.cancel(player, shown);
            return;
        }
        UUID uuid = player.getUniqueId();
        boolean wasTracked = this.board.tracked(uuid, shown.mission()).isPresent();
        change(player, () -> this.database.cancel(uuid, shown), all -> {
            this.messages.send(player, "mission.cancelled", shown.mission().name());
            if (wasTracked) tellNext(player);
        });
    }

    /** {@code /mission cancel}: asks first. */
    void askCancel(Player player) {
        load(
                player,
                (all, accepted) -> MissionRules.tracked(accepted)
                        .ifPresentOrElse(
                                tracked -> askCancel(player, tracked),
                                () -> this.messages.send(player, "mission.progress.none-by", this.texts.everybody())));
    }

    /** {@code /mission cancel <id>}: asks first. */
    void askCancel(Player player, String id) {
        load(player, (all, accepted) -> find(player, accepted, id).ifPresent(found -> askCancel(player, found)));
    }

    private void askCancel(Player player, Assignment shown) {
        if (shown.isParty() && !this.party.mayDecide(player)) {
            this.messages.send(player, "mission.party.not-allowed");
        } else {
            this.menu.confirm(player, null, shown);
        }
    }

    private Optional<Assignment> find(Player player, List<Assignment> accepted, String id) {
        Optional<Assignment> found = accepted.stream()
                .filter(assignment -> assignment.mission().id().equalsIgnoreCase(id))
                .findFirst();
        if (found.isEmpty()) this.messages.send(player, "mission.refused.not-accepted", id);
        return found;
    }

    /** {@code /mission share}: the own mission that makes progress, or would without that of the party. */
    void askShare(Player player) {
        if (isOff(player) || this.party.refuseSharing(player)) return;
        load(
                player,
                (all, accepted) -> MissionRules.tracked(own(accepted))
                        .ifPresentOrElse(
                                found -> this.partyMenu.share(player, found, this::show),
                                () -> this.messages.send(player, "mission.party.share-none")));
    }

    /** {@code /mission share <id>}. */
    void askShare(Player player, String id) {
        if (isOff(player) || this.party.refuseSharing(player)) return;
        load(
                player,
                (all, accepted) -> find(player, own(accepted), id)
                        .ifPresent(found -> this.partyMenu.share(player, found, this::show)));
    }

    private static List<Assignment> own(List<Assignment> accepted) {
        return accepted.stream().filter(assignment -> !assignment.isParty()).toList();
    }

    /** What can be typed after {@code /mission share}. */
    List<String> ownIds(Player player) {
        return own(this.board.accepted(player.getUniqueId())).stream()
                .map(assignment -> assignment.mission().id())
                .toList();
    }

    /** @param expected see {@link PartyDesk#share} */
    void share(Player player, Assignment own, PartyMode mode, @Nullable String expected) {
        this.party.share(player, own, mode, expected, now -> follow(player, now));
    }

    private void change(
            Player player,
            Supplier<CompletableFuture<MissionDatabase.Change>> work,
            Consumer<Map<String, MissionProgress>> then) {
        if (isOff(player)) return;
        this.steps.step(player, work, () -> {}, answer -> {
            this.board.learn(player.getUniqueId(), answer.progress());
            if (answer.isDone()) then.accept(answer.progress());
            else this.messages.send(player, "mission.refused.old");
        });
    }
    // endregion

    // region Working on it
    /** The tracked mission is over: tells which one makes progress now, if there is another. */
    void tellNext(Player player) {
        this.board.tracked(player.getUniqueId()).ifPresent(next -> {
            this.messages.send(player, "mission.next", next.mission().name());
            follow(player, next);
        });
    }

    /** The tracked mission is over without a reward. Also for those who are dead at the moment. */
    void failed(Player player, Mission mission, FailReason reason) {
        Component why = this.messages.text(reason.textKey());
        this.messages.send(player, "mission.fail.failed", mission.name(), why);
        player.showTitle(Title.title(this.messages.text("mission.fail.title"), why));
        SoundGroup.MISSIONS.play(
                player, player.getLocation(), Sound.BLOCK_RESPAWN_ANCHOR_DEPLETE, SoundCategory.NEUTRAL, 1f, 0.7f);
        tellNext(player);
    }

    /** Where to go for the tracked mission and what it needs. */
    void follow(Player player, Assignment tracked) {
        tellWays(player, tracked);
        supply(player, tracked);
    }

    void tellWays(Player player, Assignment tracked) {
        this.texts.ways(tracked, player).forEach(player::sendMessage);
    }

    /** How far it is, and where to go next. */
    void tellProgress(Player player, Assignment tracked) {
        player.sendMessage(this.texts.progress(player, tracked));
        tellWays(player, tracked);
    }

    void supply(Player player, Assignment tracked) {
        this.gear.supply(player, tracked);
    }
    // endregion
}
