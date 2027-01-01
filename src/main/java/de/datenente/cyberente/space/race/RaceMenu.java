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
package de.datenente.cyberente.space.race;

import de.datenente.cyberente.menu.Menu;
import de.datenente.cyberente.menu.MenuEntry;
import de.datenente.cyberente.menu.MenuPlace;
import de.datenente.cyberente.menu.Menus;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.payments.Cashier;
import de.datenente.cyberente.space.race.room.RaceRoom;
import de.datenente.cyberente.space.race.room.RaceRoom.Member;
import de.datenente.cyberente.space.race.room.RaceSettings;
import de.datenente.cyberente.space.race.room.WaitingRoom;
import de.datenente.cyberente.space.race.run.Races;
import de.datenente.cyberente.space.race.times.TimesBoard;
import de.datenente.cyberente.space.race.track.Course;
import de.datenente.cyberente.space.race.track.StartGrid;
import de.datenente.cyberente.space.race.track.TrackLength;
import de.datenente.cyberente.space.race.track.TrackPlan;
import de.datenente.cyberente.space.race.track.TrackTheme;
import de.datenente.cyberente.space.race.track.TrackVariant;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.Stream;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;

/** The menus of {@code /game race}: open races, the settings of an own one, and the waiting room. On the player's thread. */
final class RaceMenu {

    private final Messages messages;
    private final Menus menus;
    private final WaitingRoom waiting;
    private final Races races;
    private final TimesBoard times;
    private final Cashier cashier;

    RaceMenu(Messages messages, Menus menus, WaitingRoom waiting, Races races, TimesBoard times, Cashier cashier) {
        this.messages = messages;
        this.menus = menus;
        this.waiting = waiting;
        this.races = races;
        this.times = times;
        this.cashier = cashier;
    }

    /** What fits now: the race they drive, the one they wait for, or all open ones. */
    void open(Player player) {
        UUID id = player.getUniqueId();
        if (this.races.isRacing(id)) driving(player);
        else this.waiting.rooms().of(id).ifPresentOrElse(room -> room(player, room), () -> overview(player));
    }

    private MenuEntry button(String key, Material icon, Consumer<Player> onClick) {
        return MenuEntry.of(this.messages.text(key), icon, onClick);
    }

    // region Overview
    private void driving(Player player) {
        this.menus.show(
                player,
                Menu.list(this.messages.text("race.menu.title"))
                        .button(button("race.menu.reset", Material.ENDER_PEARL, this.races::reset))
                        .button(button("race.menu.give-up", Material.BARRIER, this.races::leave))
                        .build());
    }

    private void overview(Player player) {
        List<RaceRoom> open = this.waiting.rooms().openFor(player.getUniqueId());
        Menu.Builder menu = Menu.list(this.messages.text("race.menu.title"))
                .text(this.messages.text(open.isEmpty() ? "race.menu.none-open" : "race.menu.open"))
                .button(button(
                        "race.menu.create",
                        Material.LIME_CONCRETE,
                        clicker -> settings(clicker, RaceSettings.USUAL, false, new MenuPlace())))
                .button(button(
                        "race.menu.alone",
                        Material.CLOCK,
                        clicker -> settings(clicker, RaceSettings.USUAL, true, new MenuPlace())))
                .button(button("race.menu.times", Material.GOLD_BLOCK, this::times));
        for (RaceRoom room : open) {
            menu.button(MenuEntry.of(
                            this.messages.text(
                                    "race.menu.room",
                                    room.host().name(),
                                    room.members().size(),
                                    StartGrid.PLACES),
                            icon(room.settings().plan().theme()),
                            clicker -> join(clicker, room.id()))
                    .withHint(describe(room.settings())));
        }
        this.menus.show(player, menu.build());
    }

    private void join(Player player, UUID room) {
        if (this.waiting.join(player, room)) open(player);
    }

    private void times(Player player) {
        Menu.Builder menu = Menu.list(this.messages.text("race.menu.times")).back(this::open);
        for (Course course : Course.values()) menu.text(this.times.text(course));
        // A list needs a button
        menu.button(button(
                "race.menu.alone",
                Material.CLOCK,
                clicker -> settings(clicker, RaceSettings.USUAL, true, new MenuPlace())));
        this.menus.show(player, menu.build());
    }
    // endregion

    // region Settings
    /** Every click changes one thing and shows the menu again. */
    private void settings(Player player, RaceSettings settings, boolean isAlone, MenuPlace place) {
        TrackPlan plan = settings.plan();
        Menu.Builder menu = Menu.list(this.messages.text(isAlone ? "race.menu.alone" : "race.menu.create"))
                .staysOpen()
                .place(place)
                .back(this::open)
                .button(button("race.menu.go", Material.LIME_CONCRETE, clicker -> go(clicker, settings, isAlone)));
        Changes changes = new Changes(menu, isAlone, place);
        changes.add(
                "race.menu.course",
                plan.isOwn() ? "race.menu.course-own" : "race.menu.course-ready",
                Material.FILLED_MAP,
                settings.with(plan.withOwn(!plan.isOwn())));
        changes.add(
                "race.menu.length",
                plan.length().messageKey(),
                Material.RAIL,
                settings.with(plan.with(next(TrackLength.values(), plan.length()))));
        changes.add(
                "race.menu.theme",
                plan.theme().messageKey(),
                icon(plan.theme()),
                settings.with(plan.with(next(TrackTheme.values(), plan.theme()))));
        if (plan.isOwn()) {
            changes.add(
                    "race.menu.variant",
                    plan.variant().messageKey(),
                    Material.COMPARATOR,
                    settings.with(plan.with(next(TrackVariant.values(), plan.variant()))));
        }
        changes.add("race.menu.laps", Component.text(settings.laps()), Material.REPEATER, settings.withNextLaps());
        if (!isAlone) {
            this.cashier
                    .money()
                    .ifPresent(money -> changes.add(
                            "race.menu.stake",
                            settings.stake() == 0
                                    ? this.messages.text("race.menu.stake-none")
                                    : Component.text(money.format(settings.stake())),
                            Material.GOLD_NUGGET,
                            settings.withNextStake()));
            changes.add(
                    "race.menu.who",
                    settings.isOpen() ? "race.menu.who-all" : "race.menu.who-invited",
                    settings.isOpen() ? Material.OAK_DOOR : Material.IRON_DOOR,
                    settings.withOpen(!settings.isOpen()));
        }
        this.menus.show(player, menu.build());
    }

    /** Adds buttons that show what is chosen, and with a click the next choice. */
    private final class Changes {

        private final Menu.Builder menu;
        private final boolean isAlone;
        private final MenuPlace place;

        private Changes(Menu.Builder menu, boolean isAlone, MenuPlace place) {
            this.menu = menu;
            this.isAlone = isAlone;
            this.place = place;
        }

        private void add(String key, String valueKey, Material icon, RaceSettings next) {
            add(key, RaceMenu.this.messages.text(valueKey), icon, next);
        }

        private void add(String key, Component value, Material icon, RaceSettings next) {
            this.menu.button(MenuEntry.of(
                    RaceMenu.this.messages.text(key, value),
                    icon,
                    clicker -> settings(clicker, next, this.isAlone, this.place)));
        }
    }

    private static <T extends Enum<T>> T next(T[] all, T now) {
        return all[(now.ordinal() + 1) % all.length];
    }

    private void go(Player player, RaceSettings settings, boolean isAlone) {
        if (isAlone) {
            this.menus.closeWindow(player);
            this.waiting.driveAlone(player, settings);
            return;
        }
        this.waiting.open(player, settings);
        open(player);
    }

    private static Material icon(TrackTheme theme) {
        return switch (theme) {
            case CITY -> Material.SMOOTH_STONE;
            case DESERT -> Material.SANDSTONE;
            case MOON -> Material.END_STONE;
            case FOREST -> Material.MOSS_BLOCK;
        };
    }

    /** As: ready-made, small, city, 3 laps, stake 10. */
    private Component describe(RaceSettings settings) {
        TrackPlan plan = settings.plan();
        Stream<Component> course = plan.isOwn()
                ? Stream.of(
                        this.messages.text("race.menu.course-own"),
                        this.messages.text(plan.length().messageKey()),
                        this.messages.text(plan.variant().messageKey()))
                : plan.course().stream().map(ready -> this.messages.text(ready.messageKey()));
        Stream<Component> rest = Stream.of(
                this.messages.text(plan.theme().messageKey()),
                this.messages.text("race.menu.laps-short", settings.laps()));
        Stream<Component> stake = this.cashier.money().stream()
                .filter(money -> settings.stake() > 0)
                .map(money -> this.messages.text("race.menu.stake", money.format(settings.stake())));
        List<Component> all =
                Stream.of(course, rest, stake).flatMap(parts -> parts).toList();
        return Component.join(JoinConfiguration.commas(true), all);
    }
    // endregion

    // region Waiting room
    private void room(Player player, RaceRoom room) {
        List<Component> names = room.members().stream()
                .<Component>map(member -> Component.text(member.name()))
                .toList();
        Menu.Builder menu = Menu.list(this.messages.text("race.menu.waiting"))
                .text(describe(room.settings()))
                .text(this.messages.text(
                        "race.menu.members",
                        room.members().size(),
                        StartGrid.PLACES,
                        Component.join(JoinConfiguration.commas(true), names)));
        boolean isHost = room.isHost(player.getUniqueId());
        boolean isAlone = room.members().size() < 2;
        if (isHost) {
            menu.button(button("race.menu.start", Material.LIME_CONCRETE, this.waiting::start)
                    .withLocked(isAlone)
                    .withHint(this.messages.text(isAlone ? "race.menu.start-alone" : "race.menu.start-hint")));
            menu.button(button("race.menu.invite", Material.PAPER, this::invite));
            if (!isAlone) menu.button(button("race.menu.kick", Material.IRON_BARS, this::kick));
        } else {
            menu.text(this.messages.text("race.menu.wait", room.host().name()));
        }
        menu.button(button("race.menu.leave", Material.BARRIER, this.waiting::leave));
        this.menus.show(player, menu.build());
    }

    private void invite(Player host) {
        RaceRoom room = this.waiting.rooms().of(host.getUniqueId()).orElse(null);
        if (room == null) {
            open(host);
            return;
        }
        List<MenuEntry> guests = Bukkit.getOnlinePlayers().stream()
                .filter(guest -> !room.contains(guest.getUniqueId()) && host.canSee(guest))
                .filter(guest -> !this.races.isRacing(guest.getUniqueId()))
                .map(guest -> MenuEntry.of(Component.text(guest.getName()), Material.PLAYER_HEAD, clicker -> {
                    this.waiting.invite(clicker, guest);
                    open(clicker);
                }))
                .toList();
        choose(host, "race.menu.invite", "race.menu.invite-nobody", guests);
    }

    private void kick(Player host) {
        List<Member> members = this.waiting
                .rooms()
                .of(host.getUniqueId())
                .map(RaceRoom::members)
                .orElse(List.of());
        List<MenuEntry> guests = members.stream()
                .filter(member -> !member.id().equals(host.getUniqueId()))
                .map(member -> MenuEntry.of(Component.text(member.name()), Material.PLAYER_HEAD, clicker -> {
                    this.waiting.kick(clicker, member);
                    open(clicker);
                }))
                .toList();
        choose(host, "race.menu.kick", "race.menu.kick-nobody", guests);
    }

    private void choose(Player host, String titleKey, String emptyKey, List<MenuEntry> guests) {
        if (guests.isEmpty()) {
            this.messages.send(host, emptyKey);
            open(host);
            return;
        }
        this.menus.show(
                host,
                Menu.list(this.messages.text(titleKey))
                        .searchable()
                        .back(this::open)
                        .buttons(guests)
                        .build());
    }
    // endregion
}
