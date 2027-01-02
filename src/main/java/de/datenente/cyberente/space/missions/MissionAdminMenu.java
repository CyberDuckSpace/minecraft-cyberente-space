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

import de.datenente.cyberente.menu.MenuEntry;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.menus.Windows;
import de.datenente.cyberente.space.missions.MissionAdmin.Action;
import de.datenente.cyberente.space.missions.MissionAdmin.Order;
import de.datenente.cyberente.space.missions.MissionAdmin.Target;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.stream.Stream;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;

/**
 * {@code /mission admin} as windows: first the player, then his missions and levels. Every button gives the same order as
 * the command, so the answer is in the chat and in the log, and the window comes back with how it stands now.
 */
final class MissionAdminMenu {

    /** The longest name of a player, with the mark of Bedrock in front. */
    private static final int NAME_LENGTH = 17;

    private final MissionAdmin admin;
    private final Windows windows;
    private final Messages messages;
    private final MissionRules rules;
    private final MissionControl control;
    private final PartyRuns runs;
    private final MissionTexts texts;

    MissionAdminMenu(
            MissionAdmin admin,
            Windows windows,
            Messages messages,
            MissionRules rules,
            MissionControl control,
            PartyRuns runs,
            MissionTexts texts) {
        this.admin = admin;
        this.windows = windows;
        this.messages = messages;
        this.rules = rules;
        this.control = control;
        this.runs = runs;
        this.texts = texts;
    }

    // region Player
    /** Who is here. Those this admin cannot see can still be typed. */
    void players(Player admin) {
        if (!isAllowed(admin)) return;
        List<MenuEntry> buttons = new ArrayList<>();
        buttons.add(button("mission.admin.menu.search", Material.NAME_TAG, this::search));
        Bukkit.getOnlinePlayers().stream()
                .filter(player -> player.equals(admin) || admin.canSee(player))
                .map(player -> new Target(player.getUniqueId(), player.getName()))
                .sorted(Comparator.comparing(Target::name, String.CASE_INSENSITIVE_ORDER))
                .forEach(target -> buttons.add(this.windows.button(
                        Component.text(target.name()), Material.PLAYER_HEAD, clicker -> player(clicker, target))));
        this.windows.list(admin, text("mission.admin.menu.title"), List.of(text("mission.admin.menu.who")), buttons);
    }

    private void search(Player admin) {
        this.windows.ask(
                admin,
                text("mission.admin.menu.search"),
                List.of(text("mission.admin.menu.offline")),
                text("mission.admin.menu.name"),
                NAME_LENGTH,
                name -> this.windows.load(admin, this.admin.find(admin, name), found -> found(admin, name, found)),
                this::players);
    }

    private void found(Player admin, String name, Optional<Target> found) {
        if (found.isPresent()) {
            player(admin, found.get());
            return;
        }
        this.messages.send(admin, "mission.admin.no-player", name);
        players(admin);
    }

    /** His levels and all missions, first those he has accepted. From any thread. */
    void player(Player admin, Target target) {
        load(admin, target, all -> {
            List<MenuEntry> buttons = new ArrayList<>();
            buttons.add(button(
                    "mission.admin.menu.levels", Material.EXPERIENCE_BOTTLE, clicker -> levels(clicker, target)));
            List<Assignment> accepted = accepted(target, all);
            Stream.concat(
                            accepted.stream().map(Assignment::mission),
                            this.rules.missions().stream()
                                    .sorted(Comparator.comparing(Mission::type))
                                    .filter(mission -> accepted.stream()
                                            .noneMatch(has -> has.mission().equals(mission))))
                    .distinct()
                    .forEach(mission -> buttons.add(this.windows.button(
                            label(target, mission, all),
                            mission.type().icon(),
                            clicker -> mission(clicker, target, mission))));
            this.windows.list(
                    admin,
                    text("mission.admin.show", target.name()),
                    this.texts.levels(this.rules.levels(all)),
                    buttons,
                    this::players);
        });
    }

    private List<Assignment> accepted(Target target, Map<String, MissionProgress> all) {
        return Stream.concat(this.runs.assignment(target.id()).stream(), this.rules.accepted(target.id(), all).stream())
                .toList();
    }

    private Optional<Assignment> accepted(Target target, Mission mission, Map<String, MissionProgress> all) {
        return accepted(target, all).stream()
                .filter(assignment -> assignment.mission().equals(mission))
                .findFirst();
    }

    private Component label(Target target, Mission mission, Map<String, MissionProgress> all) {
        Assignment running = accepted(target, mission, all).orElse(null);
        if (running != null) {
            return text(
                    "mission.admin.menu.running",
                    mission.name(),
                    running.progress().delivered(),
                    running.progress().stage(mission).goal());
        }
        long wait = MissionRules.progress(all, mission).waitMillis(System.currentTimeMillis());
        return wait > 0
                ? text("mission.menu.button-break", mission.name(), MissionTexts.duration(wait))
                : Component.text(mission.name());
    }
    // endregion

    // region Mission
    /** What can be done with it now. From any thread. */
    private void mission(Player admin, Target target, Mission mission) {
        load(admin, target, all -> {
            MissionProgress progress = MissionRules.progress(all, mission);
            Optional<Assignment> running = accepted(target, mission, all);
            List<MenuEntry> buttons = new ArrayList<>();
            if (running.isPresent()) {
                buttons.add(order(target, mission, Action.FINISH, "mission.admin.menu.finish", Material.LIME_DYE));
                buttons.add(question(target, mission, Action.CANCEL, "mission.admin.menu.cancel", Material.BARRIER));
                buttons.add(question(target, mission, Action.FAIL, "mission.admin.menu.fail", Material.TNT));
            } else {
                buttons.add(order(target, mission, Action.GIVE, "mission.admin.menu.give", Material.WRITABLE_BOOK));
            }
            buttons.add(
                    progress.unlocked()
                            ? order(target, mission, Action.LOCK, "mission.admin.menu.lock", Material.IRON_BARS)
                            : order(
                                    target,
                                    mission,
                                    Action.UNLOCK,
                                    "mission.admin.menu.unlock",
                                    Material.TRIPWIRE_HOOK));
            buttons.add(button("mission.admin.menu.pause", Material.CLOCK, clicker -> pause(clicker, target, mission)));
            this.windows.list(
                    admin,
                    text("mission.admin.menu.mission", mission.name(), target.name()),
                    state(mission, progress, running),
                    buttons,
                    clicker -> player(clicker, target));
        });
    }

    private List<Component> state(Mission mission, MissionProgress progress, Optional<Assignment> running) {
        List<Component> state = new ArrayList<>();
        running.ifPresent(assignment -> state.add(text(
                assignment.isParty() ? "mission.admin.show-party" : "mission.admin.show-accepted",
                mission.name(),
                assignment.progress().stage(mission).number(),
                assignment.progress().delivered(),
                assignment.progress().stage(mission).goal())));
        long wait = progress.waitMillis(System.currentTimeMillis());
        if (wait > 0) state.add(text("mission.admin.show-break", mission.name(), MissionTexts.duration(wait)));
        if (progress.unlocked()) state.add(text("mission.admin.show-unlocked", mission.name()));
        state.add(text("mission.admin.menu.completed", progress.completed()));
        return state;
    }

    private MenuEntry order(Target target, Mission mission, Action action, String key, Material icon) {
        return button(key, icon, clicker -> run(clicker, target, mission, action, List.of(mission.id())));
    }

    /** Something is lost: asks first. */
    private MenuEntry question(Target target, Mission mission, Action action, String key, Material icon) {
        return button(key, icon, clicker -> {
            Component loss = text(this.admin.lossOf(target.id(), mission), target.name(), mission.name());
            Consumer<Player> yes =
                    sure -> run(sure, target, mission, action, List.of(mission.id(), MissionAdmin.CONFIRM));
            ask(clicker, loss, yes, back -> mission(back, target, mission));
        });
    }

    private void pause(Player admin, Target target, Mission mission) {
        List<MenuEntry> buttons = new ArrayList<>();
        for (int minutes = 0; minutes <= MissionAdmin.MAX_BREAK_MINUTES; minutes++) {
            List<String> words = List.of(mission.id(), String.valueOf(minutes));
            Component label =
                    minutes == 0 ? text("mission.admin.menu.no-pause") : text("mission.admin.menu.minutes", minutes);
            buttons.add(this.windows.button(
                    label, Material.CLOCK, clicker -> run(clicker, target, mission, Action.PAUSE, words)));
        }
        this.windows.show(
                admin,
                text("mission.admin.menu.pause"),
                List.of(text("mission.admin.menu.mission", mission.name(), target.name())),
                buttons,
                clicker -> mission(clicker, target, mission));
    }

    private void run(Player admin, Target target, Mission mission, Action action, List<String> words) {
        if (!isAllowed(admin)) return;
        this.admin.run(new Order(admin, action, target, words, () -> mission(admin, target, mission)));
    }

    // endregion

    // region Levels
    private void levels(Player admin, Target target) {
        load(admin, target, all -> {
            List<MenuEntry> buttons = new ArrayList<>();
            this.rules
                    .levels(all)
                    .forEach((type, level) -> buttons.add(this.windows.button(
                            text("mission.level.button", this.texts.type(type), level.level()),
                            type.icon(),
                            clicker -> level(clicker, target, type, level.level()))));
            this.windows.list(
                    admin,
                    text("mission.admin.menu.levels-of", target.name()),
                    List.of(),
                    buttons,
                    clicker -> player(clicker, target));
        });
    }

    /** @param now his level in this type */
    private void level(Player admin, Target target, MissionType type, int now) {
        List<MenuEntry> buttons = new ArrayList<>();
        for (int level = 1; level <= MissionLevel.MAX; level++) {
            String chosen = String.valueOf(level);
            boolean isLower = level < now;
            Consumer<Player> set = clicker -> {
                if (!isAllowed(clicker)) return;
                // Asked already, if it is less
                List<String> words = List.of(type.id(), chosen, MissionAdmin.CONFIRM);
                this.admin.run(new Order(clicker, Action.LEVEL, target, words, () -> levels(clicker, target)));
            };
            Component loss = text("mission.admin.loses-level", target.name(), this.texts.type(type));
            Consumer<Player> click = isLower ? clicker -> ask(clicker, loss, set, back -> levels(back, target)) : set;
            buttons.add(this.windows
                    .button(text("mission.admin.menu.level", level), type.icon(), click)
                    .withChosen(level == now));
        }
        this.windows.show(
                admin,
                text("mission.admin.menu.levels-of", target.name()),
                List.of(this.texts.type(type)),
                buttons,
                clicker -> levels(clicker, target));
    }
    // endregion

    private void ask(Player admin, Component loss, Consumer<Player> yes, Consumer<Player> back) {
        this.windows.list(
                admin,
                text("mission.admin.menu.sure"),
                List.of(loss),
                List.of(button("mission.admin.menu.yes", Material.LIME_DYE, yes)),
                back);
    }

    private void load(Player admin, Target target, Consumer<Map<String, MissionProgress>> then) {
        if (isAllowed(admin)) this.windows.load(admin, this.control.look(target.id()), then);
    }

    /** A window can stay open for longer than somebody is an admin. */
    private boolean isAllowed(Player admin) {
        if (admin.hasPermission(MissionAdmin.PERMISSION)) return true;
        this.messages.send(admin, "common.no-permission");
        return false;
    }

    private MenuEntry button(String key, Material icon, Consumer<Player> onClick) {
        return this.windows.button(text(key), icon, onClick);
    }

    private Component text(String key, Object... values) {
        return this.messages.text(key, values);
    }
}
