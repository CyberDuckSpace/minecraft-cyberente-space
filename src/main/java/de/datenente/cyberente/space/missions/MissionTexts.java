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
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;
import org.bukkit.World;
import org.bukkit.entity.Player;

/** What menus and chat say about missions. */
final class MissionTexts {

    private static final long MILLIS_PER_SECOND = 1000;
    private static final long SECONDS_PER_MINUTE = 60;

    private final Messages messages;
    private final MissionWallet wallet;
    private final MissionTimers timers;
    private final GearKeeper gear;

    MissionTexts(Messages messages, MissionWallet wallet, MissionTimers timers, GearKeeper gear) {
        this.messages = messages;
        this.wallet = wallet;
        this.timers = timers;
        this.gear = gear;
    }

    // region Where to go
    /** What to buy first, where to go, where to bring it and how long there is time, one line each. Whoever has fetched the freight only needs the second one. */
    List<Component> ways(Assignment assignment, Player player) {
        World here = player.getWorld();
        List<Component> ways = new ArrayList<>(this.gear.toBuy(player, assignment));
        assignment.openTarget(player).map(this::target).ifPresent(ways::add);
        ways.add(delivery(assignment.delivery(here)));
        this.timers
                .left(assignment)
                .ifPresent(left -> ways.add(this.messages.text("mission.fail.time-left", duration(left))));
        return ways;
    }

    private Component target(Way way) {
        return switch (way) {
            case Way.At at -> this.messages.text("mission.target", at.x(), at.z(), at.world());
            case Way.By by -> this.messages.text("mission.target-leader", leaders(by.leaders()));
            case Way.OnSite onSite -> this.messages.text("mission.target-here");
        };
    }

    private Component delivery(Way way) {
        return switch (way) {
            case Way.At at
            when at.room() != null -> this.messages.text(at.room().textKey(), at.x(), at.z());
            case Way.At at -> this.messages.text("mission.delivery.place", at.x(), at.z(), at.world());
            case Way.By by -> this.messages.text("mission.delivery.by", leaders(by.leaders()));
            case Way.OnSite onSite -> this.messages.text("mission.delivery.on-site");
        };
    }

    /** With the building, e.g. "Luna in der Mondstation oder Ares in der Marsstation". */
    private Component leaders(Set<Leader> leaders) {
        List<Component> names = leaders.stream()
                .sorted()
                .map(leader -> this.messages.text(
                        "mission.leader.at", leader.name(this.messages), leader.place(this.messages)))
                .toList();
        return Component.join(JoinConfiguration.separator(this.messages.text("mission.leader.or")), names);
    }

    /** All leaders there are. */
    Component everybody() {
        return leaders(Set.copyOf(Leader.all()));
    }

    /** Only who, e.g. "Luna oder Ares". */
    Component names(Set<Leader> leaders) {
        List<Component> names = leaders.stream()
                .sorted()
                .map(leader -> leader.name(this.messages))
                .toList();
        return Component.join(JoinConfiguration.separator(this.messages.text("mission.leader.or")), names);
    }
    // endregion

    // region Progress
    /** How far an accepted mission is. */
    Component progress(Player player, Assignment assignment) {
        Mission mission = assignment.mission();
        MissionProgress progress = assignment.progress();
        MissionStage stage = progress.stage(mission);
        return assignment
                .item()
                .map(item -> this.messages.text(
                        "mission.task.active",
                        mission.name(),
                        stage.number(),
                        progress.delivered(),
                        stage.goal(),
                        item.count(player.getInventory())))
                .orElseGet(() -> this.messages.text(
                        "mission.task.active-outside",
                        mission.name(),
                        stage.number(),
                        progress.delivered(),
                        stage.goal()));
    }

    /** How far away it is; empty for a stage nearby. */
    Optional<Component> distance(MissionStage stage) {
        return Optional.ofNullable(stage.distance())
                .map(distance -> this.messages.text("mission.menu.distance", distance.from(), distance.to()));
    }

    /** When a mission fails, one line each; nothing for most. */
    List<Component> risks(Mission mission, MissionStage stage) {
        Failing failing = mission.failing();
        List<Component> risks = new ArrayList<>();
        if (failing.hasLimit()) {
            risks.add(this.messages.text("mission.fail.about-time", duration(failing.limitMillis(stage))));
        }
        List<Component> conditions = failing.reasons().stream()
                .sorted()
                .flatMap(reason -> reason.conditionKey().stream())
                .<Component>map(this.messages::text)
                .toList();
        if (!conditions.isEmpty()) {
            Component separator = this.messages.text("mission.fail.or");
            risks.add(this.messages.text(
                    "mission.fail.about", Component.join(JoinConfiguration.separator(separator), conditions)));
        }
        return risks;
    }

    Component reward(MissionStage stage, int coins) {
        List<Component> parts = new ArrayList<>();
        for (MissionStage.Reward reward : stage.rewards()) parts.add(amount(reward));
        if (stage.experience() > 0) parts.add(this.messages.text("mission.reward.experience", stage.experience()));
        if (coins > 0) this.wallet.text(coins).ifPresent(parts::add);
        if (stage.coinItem() > 0) this.wallet.itemText(stage.coinItem()).ifPresent(parts::add);
        return Component.join(JoinConfiguration.commas(true), parts);
    }

    /** For everything that lists items. */
    static Component items(Messages messages, Collection<MissionStage.Reward> items) {
        List<Component> parts = items.stream()
                .map(item -> messages.text(
                        "mission.reward.item", item.amount(), item.item().name()))
                .toList();
        return Component.join(JoinConfiguration.commas(true), parts);
    }

    private Component amount(MissionStage.Reward reward) {
        return items(this.messages, List.of(reward));
    }
    // endregion

    // region Levels
    Component type(MissionType type) {
        return this.messages.text(type.nameKey());
    }

    /** Type, level and the way to the next one. */
    Component level(MissionType type, MissionLevel level) {
        return level.isHighest()
                ? this.messages.text("mission.level.highest", type(type), level.level(), level.finished())
                : this.messages.text("mission.level.line", type(type), level.level(), level.finished(), level.next());
    }

    List<Component> levels(Map<MissionType, MissionLevel> levels) {
        return levels.entrySet().stream()
                .map(entry -> level(entry.getKey(), entry.getValue()))
                .toList();
    }

    Component missing(List<Requirement.Missing> missing) {
        List<Component> parts = missing.stream().map(this::missing).toList();
        return Component.join(JoinConfiguration.commas(true), parts);
    }

    private Component missing(Requirement.Missing missing) {
        return switch (missing) {
            case Requirement.Missing.Level level ->
                this.messages.text("mission.missing.level", type(level.type()), level.level(), level.current());
            case Requirement.Missing.Times times ->
                this.messages.text(
                        "mission.missing.times", times.times(), times.mission().name(), times.done());
        };
    }
    // endregion

    /** Minutes and seconds, rounded up: it never says 0:00. */
    static String duration(long millis) {
        long seconds = Math.ceilDiv(millis, MILLIS_PER_SECOND);
        return "%d:%02d".formatted(seconds / SECONDS_PER_MINUTE, seconds % SECONDS_PER_MINUTE);
    }
}
