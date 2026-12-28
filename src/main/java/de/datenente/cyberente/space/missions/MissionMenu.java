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
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;

/** The menus of the leaders and of {@code /mission level}. What the buttons do is up to the {@link MissionDesk}. */
final class MissionMenu {

    private final MenuDialogs dialogs;
    private final Messages messages;
    private final MissionTexts texts;
    private final MissionRules rules;
    private final MissionDesk desk;

    MissionMenu(MenuDialogs dialogs, Messages messages, MissionTexts texts, MissionRules rules, MissionDesk desk) {
        this.dialogs = dialogs;
        this.messages = messages;
        this.texts = texts;
        this.rules = rules;
        this.desk = desk;
    }

    // region Leader
    /** All missions of a leader with the levels of the player. */
    void offers(Player player, Talk talk, MissionDatabase.Visit visit, List<Offer> offers) {
        List<DialogBody> body = new ArrayList<>();
        Map<MissionType, MissionLevel> levels = this.rules.levels(visit.progress());
        types(talk.leader(), offers).forEach(type -> body.add(line(this.texts.level(type, levels.get(type)))));
        DailyMission daily = visit.daily();
        if (daily != null && daily.taken()) {
            boolean running = offers.stream()
                    .anyMatch(offer -> offer.assignment().progress().isDaily());
            body.add(line(this.messages.text(running ? "mission.daily.running" : "mission.daily.done")));
        }
        List<ActionButton> buttons = new ArrayList<>();
        for (Offer offer : offers) {
            ActionButton button = this.dialogs.button(
                    label(offer), icon(offer), (clicker, view) -> this.desk.open(clicker, offer.mission(), talk));
            // The one that is worth the most comes first
            if (offer.state() == Offer.State.DAILY) buttons.addFirst(button);
            else buttons.add(button);
            if (offer.state() == Offer.State.LOCKED) {
                body.add(line(this.messages.text(
                        "mission.menu.locked-line", offer.mission().name(), this.texts.missing(offer.missing()))));
            }
        }
        show(player, this.messages.text("mission.menu.title", talk.leader().name(this.messages)), body, buttons);
    }

    private static Set<MissionType> types(Leader leader, List<Offer> offers) {
        Set<MissionType> types = EnumSet.noneOf(MissionType.class);
        offers.stream()
                .map(Offer::mission)
                .filter(mission -> mission.leaders().contains(leader))
                .forEach(mission -> types.add(mission.type()));
        return types;
    }

    private Component label(Offer offer) {
        Component name = Component.text(offer.mission().name());
        MissionProgress progress = offer.assignment().progress();
        return switch (offer.state()) {
            case ACTIVE ->
                this.messages.text(
                        "mission.menu.button-active",
                        name,
                        progress.delivered(),
                        progress.stage(offer.mission()).goal());
            case OPEN -> name;
            case DAILY -> this.messages.text("mission.menu.button-daily", name);
            case BREAK ->
                this.messages.text("mission.menu.button-break", name, MissionTexts.duration(offer.waitMillis()));
            case LOCKED -> this.messages.text("mission.menu.button-locked", name);
            case FINISHED -> name.color(NamedTextColor.GRAY);
        };
    }

    private static Material icon(Offer offer) {
        return switch (offer.state()) {
            case DAILY -> Material.SUNFLOWER;
            case BREAK -> Material.CLOCK;
            case LOCKED -> Material.GRAY_DYE;
            case ACTIVE, OPEN, FINISHED -> offer.mission().type().icon();
        };
    }

    /** One mission with everything about it. */
    void offer(Player player, Talk talk, Offer offer) {
        Mission mission = offer.mission();
        MissionProgress progress = offer.assignment().progress();
        MissionStage stage = progress.stage(mission);
        List<DialogBody> body = new ArrayList<>();
        body.add(line(this.messages.text("mission.menu.job", mission.task().goal(stage.goal()))));
        if (!mission.description().isBlank()) body.add(line(Component.text(mission.description())));
        boolean daily = offer.state() == Offer.State.DAILY || progress.isDaily();
        int coins = stage.coins() * (daily ? DailyMission.COIN_FACTOR : 1);
        body.add(line(this.messages.text("mission.menu.reward", this.texts.reward(stage, coins))));
        if (daily) body.add(line(this.messages.text("mission.daily.about")));
        ActionButton back = button("menu.back", Material.ARROW, clicker -> this.desk.visit(clicker, talk));
        List<ActionButton> buttons = switch (offer.state()) {
            case ACTIVE -> next(player, talk, offer.assignment(), body);
            case OPEN, DAILY -> {
                ways(player, offer.assignment(), body);
                yield List.of(this.dialogs.button(
                        this.messages.text("mission.menu.accept"),
                        Material.LIME_DYE,
                        (clicker, view) -> this.desk.accept(clicker, mission, talk)));
            }
            case BREAK -> {
                body.add(line(this.messages.text("mission.menu.break", MissionTexts.duration(offer.waitMillis()))));
                yield List.of();
            }
            case LOCKED -> {
                body.add(line(this.messages.text("mission.menu.missing", this.texts.missing(offer.missing()))));
                yield List.of();
            }
            case FINISHED -> {
                body.add(line(this.messages.text("mission.menu.finished")));
                yield List.of();
            }
        };
        List<ActionButton> all = new ArrayList<>(buttons);
        all.add(back);
        show(player, this.messages.text("mission.menu.stage", mission.name(), stage.number()), body, all);
    }

    private void ways(Player player, Assignment assignment, List<DialogBody> body) {
        this.texts.ways(assignment, player).forEach(way -> body.add(line(way)));
    }

    /** Adds how far it is and returns what can be done here. */
    private List<ActionButton> next(Player player, Talk talk, Assignment shown, List<DialogBody> body) {
        ways(player, shown, body);
        int done = shown.progress().delivered();
        int goal = shown.progress().stage(shown.mission()).goal();
        MissionItem item = shown.item().orElse(null);
        List<ActionButton> buttons = new ArrayList<>();
        if (item == null) {
            body.add(line(this.messages.text("mission.menu.progress-outside", done, goal)));
        } else {
            body.add(line(this.messages.text("mission.menu.progress", done, goal, item.count(player.getInventory()))));
            if (shown.sender().filter(talk.leader()::equals).isPresent()) {
                buttons.add(button(
                        "mission.menu.fetch", Material.BARREL, clicker -> this.desk.fetch(clicker, shown, talk)));
            }
            if (shown.isReceivedBy(talk.leader())) {
                buttons.add(button(
                        "mission.menu.give", Material.CHEST, clicker -> this.desk.deliver(clicker, shown, talk)));
            }
        }
        if (buttons.isEmpty()) buttons.add(button("mission.menu.go", Material.COMPASS, clicker -> {}));
        return buttons;
    }
    // endregion

    // region Levels
    /** The levels of all types; each button tells more about one. */
    void levels(Player player, Map<String, MissionProgress> all) {
        Map<MissionType, MissionLevel> levels = this.rules.levels(all);
        List<DialogBody> body = new ArrayList<>();
        this.texts.levels(levels).forEach(text -> body.add(line(text)));
        List<ActionButton> buttons = new ArrayList<>();
        levels.forEach((type, level) -> buttons.add(this.dialogs.button(
                this.messages.text("mission.level.button", this.texts.type(type), level.level()),
                type.icon(),
                (clicker, view) -> missions(clicker, type, all))));
        show(player, this.messages.text("mission.level.title"), body, buttons);
    }

    /** All missions of a type: who has them and what is missing. */
    private void missions(Player player, MissionType type, Map<String, MissionProgress> all) {
        List<DialogBody> body = new ArrayList<>();
        body.add(line(this.texts.level(type, this.rules.level(type, all))));
        for (Mission mission : this.rules.missions()) {
            if (mission.type() != type) continue;
            List<Requirement.Missing> missing = this.rules.missing(mission, all);
            Component leaders = this.texts.names(mission.leaders());
            body.add(line(
                    missing.isEmpty()
                            ? this.messages.text(
                                    "mission.level.mission",
                                    mission.name(),
                                    leaders,
                                    MissionRules.progress(all, mission).completed())
                            : this.messages.text(
                                    "mission.level.locked", mission.name(), leaders, this.texts.missing(missing))));
        }
        show(player, this.texts.type(type), body, List.of(button("menu.back", Material.ARROW, this.desk::showLevels)));
    }
    // endregion

    private ActionButton button(String key, Material icon, Consumer<Player> onClick) {
        return this.dialogs.button(this.messages.text(key), icon, (clicker, view) -> onClick.accept(clicker));
    }

    private void show(Player player, Component title, List<DialogBody> body, List<ActionButton> buttons) {
        ActionButton close = button("mission.menu.close", Material.BARRIER, clicker -> {});
        this.dialogs.show(player, title, body, List.of(), buttons, 1, close);
    }

    private static DialogBody line(Component text) {
        return DialogBody.plainMessage(text);
    }
}
