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

import de.datenente.cyberente.menu.Menu;
import de.datenente.cyberente.menu.MenuEntry;
import de.datenente.cyberente.menu.Menus;
import de.datenente.cyberente.messages.Messages;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.jspecify.annotations.Nullable;

/** The menus of the leaders and of {@code /mission}. What the buttons do is up to the {@link MissionDesk}. */
final class MissionMenu {

    private final Menus menus;
    private final Messages messages;
    private final MissionTexts texts;
    private final MissionRules rules;
    private final MissionDesk desk;
    private final PartyMenu party;
    private final MissionCompass compass;

    MissionMenu(
            Menus menus,
            Messages messages,
            MissionTexts texts,
            MissionRules rules,
            MissionDesk desk,
            PartyMenu party,
            MissionCompass compass) {
        this.menus = menus;
        this.messages = messages;
        this.texts = texts;
        this.rules = rules;
        this.desk = desk;
        this.party = party;
        this.compass = compass;
    }

    // region Leader
    /** What the player has accepted, and what this leader has with the levels of the player for it. */
    void leader(Player player, Talk talk, MissionDatabase.Visit visit, List<Assignment> accepted, List<Offer> offers) {
        List<Component> body = new ArrayList<>();
        Map<MissionType, MissionLevel> levels = this.rules.levels(visit.progress());
        types(talk.leader()).forEach(type -> body.add(this.texts.level(type, levels.get(type))));
        DailyMission daily = visit.daily();
        if (daily != null && daily.taken()) {
            boolean running = accepted.stream()
                    .filter(assignment -> assignment.mission().leaders().contains(talk.leader()))
                    .anyMatch(assignment -> assignment.progress().isDaily());
            body.add(this.messages.text(running ? "mission.daily.running" : "mission.daily.done"));
        }
        List<MenuEntry> buttons = new ArrayList<>();
        for (Offer offer : offers) {
            MenuEntry button = MenuEntry.of(
                            label(offer), icon(offer), clicker -> this.desk.open(clicker, offer.mission(), talk))
                    .withHint(hint(offer));
            // The one that is worth the most comes first
            if (offer.state() == Offer.State.DAILY) buttons.addFirst(button);
            else buttons.add(button);
        }
        buttons.addAll(0, accepted(accepted, (clicker, chosen) -> this.desk.open(clicker, chosen, talk)));
        show(player, this.messages.text("mission.menu.title", talk.leader().name(this.messages)), body, buttons, null);
    }

    private Set<MissionType> types(Leader leader) {
        Set<MissionType> types = EnumSet.noneOf(MissionType.class);
        this.rules.missions().stream()
                .filter(mission -> mission.leaders().contains(leader))
                .forEach(mission -> types.add(mission.type()));
        return types;
    }

    private Component label(Offer offer) {
        Component name = Component.text(offer.mission().name());
        return switch (offer.state()) {
            case ACTIVE, OPEN, FULL -> name;
            case DAILY -> this.messages.text("mission.menu.button-daily", name);
            case BREAK ->
                this.messages.text("mission.menu.button-break", name, MissionTexts.duration(offer.waitMillis()));
            case LOCKED -> this.messages.text("mission.menu.button-locked", name);
            case FINISHED -> name.color(NamedTextColor.GRAY);
        };
    }

    private @Nullable Component hint(Offer offer) {
        return offer.state() == Offer.State.LOCKED
                ? this.messages.text("mission.menu.locked-hint", this.texts.missing(offer.missing()))
                : null;
    }

    private static Material icon(Offer offer) {
        return switch (offer.state()) {
            case DAILY -> Material.SUNFLOWER;
            case BREAK -> Material.CLOCK;
            case LOCKED -> Material.GRAY_DYE;
            case ACTIVE, OPEN, FULL, FINISHED -> offer.mission().type().icon();
        };
    }

    /**
     * One mission that can be accepted, or why not.
     *
     * @param hasOthers whether the player has to choose which one makes progress
     */
    void offer(Player player, Talk talk, Offer offer, boolean hasOthers) {
        List<Component> body = about(offer.assignment(), offer.state() == Offer.State.DAILY);
        List<MenuEntry> buttons = new ArrayList<>();
        switch (offer.state()) {
            case OPEN, DAILY -> {
                if (this.party.isFor(player)) {
                    this.party.choose(player, talk, offer, body, buttons);
                    break;
                }
                ways(player, offer.assignment(), body);
                if (hasOthers) {
                    body.add(this.messages.text("mission.menu.which"));
                    buttons.add(accept("mission.menu.accept-now", Material.LIME_DYE, talk, offer, Tracking.NOW));
                    buttons.add(accept("mission.menu.accept-later", Material.CLOCK, talk, offer, Tracking.LATER));
                } else {
                    buttons.add(accept("mission.menu.accept", Material.LIME_DYE, talk, offer, Tracking.NOW));
                }
            }
            case BREAK -> body.add(this.messages.text("mission.menu.break", MissionTexts.duration(offer.waitMillis())));
            case LOCKED -> body.add(this.messages.text("mission.menu.missing", this.texts.missing(offer.missing())));
            case FULL -> body.add(this.messages.text("mission.refused.full", MissionRules.MAX_ACCEPTED));
            case ACTIVE, FINISHED -> body.add(this.messages.text("mission.menu.finished"));
        }
        show(player, title(offer.assignment()), body, buttons, clicker -> goBack(clicker, talk));
    }

    private MenuEntry accept(String key, Material icon, Talk talk, Offer offer, Tracking tracking) {
        return button(key, icon, clicker -> this.desk.accept(clicker, offer.mission(), talk, tracking));
    }

    /** To the leader, or to the accepted missions. */
    private void goBack(Player player, @Nullable Talk talk) {
        if (talk == null) this.desk.overview().show(player);
        else this.desk.visit(player, talk);
    }

    private Component title(Assignment assignment) {
        Mission mission = assignment.mission();
        return this.messages.text(
                "mission.menu.stage",
                mission.name(),
                assignment.progress().stage(mission).number());
    }

    /** What there is to do and to get. */
    private List<Component> about(Assignment assignment, boolean isDaily) {
        Mission mission = assignment.mission();
        MissionStage stage = assignment.progress().stage(mission);
        List<Component> body = new ArrayList<>();
        body.add(this.messages.text("mission.menu.job", mission.task().goal(stage.goal())));
        if (!mission.description().isBlank()) body.add(Component.text(mission.description()));
        int coins = stage.coins() * (isDaily ? DailyMission.COIN_FACTOR : 1);
        body.add(this.messages.text("mission.menu.reward", this.texts.reward(stage, coins)));
        if (isDaily) body.add(this.messages.text("mission.daily.about"));
        this.texts.distance(stage).ifPresent(body::add);
        body.addAll(this.texts.risks(mission, stage));
        return body;
    }

    private void ways(Player player, Assignment assignment, List<Component> body) {
        body.addAll(this.texts.ways(assignment, player));
    }
    // endregion

    // region Accepted missions
    /** Everything the player has accepted, for {@code /mission}. */
    void accepted(Player player, List<Assignment> accepted) {
        List<Component> body = new ArrayList<>();
        accepted.forEach(assignment -> body.add(this.texts.progress(player, assignment)));
        if (accepted.size() > 1) body.add(this.messages.text("mission.menu.one-tracked"));
        Assignment tracked = MissionRules.tracked(accepted).orElse(null);
        List<MenuEntry> buttons =
                accepted(accepted, (clicker, chosen) -> mission(clicker, null, chosen, chosen.equals(tracked)));
        buttons.add(button("mission.menu.levels", Material.EXPERIENCE_BOTTLE, this.desk.overview()::showLevels));
        show(player, this.messages.text("mission.menu.accepted"), body, buttons, null);
    }

    /** A button for each, the tracked one comes first. */
    private List<MenuEntry> accepted(List<Assignment> accepted, BiConsumer<Player, Assignment> onClick) {
        Assignment tracked = MissionRules.tracked(accepted).orElse(null);
        List<MenuEntry> buttons = new ArrayList<>();
        for (Assignment assignment : accepted) {
            Mission mission = assignment.mission();
            boolean isTracked = assignment.equals(tracked);
            String key = isTracked ? "mission.menu.button-tracked" : "mission.menu.button-resting";
            MenuEntry button = MenuEntry.of(
                    this.messages.text(
                            assignment.isParty() ? "mission.party.button" : key,
                            mission.name(),
                            assignment.progress().delivered(),
                            assignment.progress().stage(mission).goal()),
                    isTracked ? Material.COMPASS : mission.type().icon(),
                    clicker -> onClick.accept(clicker, assignment));
            if (isTracked) buttons.addFirst(button);
            else buttons.add(button);
        }
        return buttons;
    }

    /**
     * An accepted mission.
     *
     * @param talk null without a leader
     */
    void mission(Player player, @Nullable Talk talk, Assignment shown, boolean isTracked) {
        List<Component> body = about(shown, shown.progress().isDaily());
        ways(player, shown, body);
        int done = shown.progress().delivered();
        int goal = shown.progress().stage(shown.mission()).goal();
        body.add(shown.item()
                .map(item -> this.messages.text("mission.menu.progress", done, goal, item.count(player.getInventory())))
                .orElseGet(() -> this.messages.text("mission.menu.progress-outside", done, goal)));
        this.party.about(player, shown).ifPresent(body::add);
        List<MenuEntry> buttons = new ArrayList<>();
        if (isTracked) {
            if (talk != null) buttons.addAll(atLeader(player, talk, shown));
            this.compass
                    .ends(player, shown)
                    .forEach(end -> buttons.add(button(
                            end.buttonKey(), Material.COMPASS, clicker -> this.compass.give(clicker, shown, end))));
        } else if (!this.party.areOwnResting(player)) {
            body.add(this.messages.text("mission.menu.resting"));
            buttons.add(button(
                    "mission.menu.track",
                    Material.COMPASS,
                    clicker -> this.desk.overview().track(clicker, shown, talk)));
        }
        if (!shown.isParty() && this.party.mayShare(player)) {
            buttons.add(button(
                    "mission.party.share",
                    Material.PLAYER_HEAD,
                    clicker -> this.party.share(clicker, shown, back -> goBack(back, talk))));
        }
        if (!shown.isParty() || this.party.mayDecide(player)) {
            buttons.add(button("mission.menu.cancel", Material.RED_DYE, clicker -> confirm(clicker, talk, shown)));
        }
        show(player, title(shown), body, buttons, clicker -> goBack(clicker, talk));
    }

    /** What can be done for the tracked mission at this leader. */
    private List<MenuEntry> atLeader(Player player, Talk talk, Assignment shown) {
        List<MenuEntry> buttons = new ArrayList<>();
        // Only once, as long as it is not lost
        if (shown.sender().filter(talk.leader()::equals).isPresent() && !shown.isCarriedBy(player)) {
            buttons.add(
                    button("mission.menu.fetch", Material.BARREL, clicker -> this.desk.fetch(clicker, shown, talk)));
        }
        if (shown.isReceivedBy(talk.leader())) {
            buttons.add(
                    button("mission.menu.give", Material.CHEST, clicker -> this.desk.deliver(clicker, shown, talk)));
        }
        return buttons;
    }

    /** Asks before a mission is given up. */
    void confirm(Player player, @Nullable Talk talk, Assignment shown) {
        List<Component> body = new ArrayList<>();
        if (shown.isParty()) body.add(this.messages.text("mission.party.cancel-all"));
        body.add(this.messages.text("mission.cancel.lost"));
        body.add(this.messages.text("mission.cancel.free"));
        MenuEntry yes = button(
                "mission.menu.cancel-now",
                Material.RED_DYE,
                clicker -> this.desk.overview().cancel(clicker, shown));
        MenuEntry no = button("mission.menu.keep", Material.ARROW, clicker -> goBack(clicker, talk));
        Component title =
                this.messages.text("mission.cancel.title", shown.mission().name());
        this.menus.show(player, Menu.question(title, body, yes, no));
    }
    // endregion

    // region Levels
    /** The levels of all types; each button tells more about one. */
    void levels(Player player, Map<String, MissionProgress> all) {
        Map<MissionType, MissionLevel> levels = this.rules.levels(all);
        List<MenuEntry> buttons = new ArrayList<>();
        levels.forEach((type, level) -> buttons.add(MenuEntry.of(
                this.messages.text("mission.level.button", this.texts.type(type), level.level()),
                type.icon(),
                clicker -> missions(clicker, type, all))));
        show(player, this.messages.text("mission.level.title"), this.texts.levels(levels), buttons, null);
    }

    /** All missions of a type: who has them and what is missing. */
    private void missions(Player player, MissionType type, Map<String, MissionProgress> all) {
        List<Component> body = new ArrayList<>();
        body.add(this.texts.level(type, this.rules.level(type, all)));
        for (Mission mission : this.rules.missions()) {
            if (mission.type() != type) continue;
            List<Requirement.Missing> missing = this.rules.missing(mission, all);
            Component leaders = this.texts.names(mission.leaders());
            body.add(
                    missing.isEmpty()
                            ? this.messages.text(
                                    "mission.level.mission",
                                    mission.name(),
                                    leaders,
                                    MissionRules.progress(all, mission).completed())
                            : this.messages.text(
                                    "mission.level.locked", mission.name(), leaders, this.texts.missing(missing)));
        }
        show(player, this.texts.type(type), body, List.of(), this.desk.overview()::showLevels);
    }
    // endregion

    private MenuEntry button(String key, Material icon, Consumer<Player> onClick) {
        return MenuEntry.of(this.messages.text(key), icon, onClick);
    }

    /** @param back null if there is no menu before this one */
    private void show(
            Player player,
            Component title,
            List<Component> texts,
            List<MenuEntry> buttons,
            @Nullable Consumer<Player> back) {
        if (buttons.isEmpty()) {
            MenuEntry exit = back == null ? this.menus.close() : this.menus.back(back);
            this.menus.show(player, Menu.page(title, texts, List.of(), exit));
            return;
        }
        Menu.Builder menu = Menu.list(title).buttons(buttons).oneColumn();
        texts.forEach(menu::text);
        if (back != null) menu.back(back);
        this.menus.show(player, menu.build());
    }
}
