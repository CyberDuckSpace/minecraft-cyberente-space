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
package de.datenente.cyberente.space.race.room;

import de.datenente.cyberente.menu.Menu;
import de.datenente.cyberente.menu.MenuEntry;
import de.datenente.cyberente.menu.Menus;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.race.run.Races;
import de.datenente.cyberente.space.rooms.Room;
import de.datenente.cyberente.space.rooms.Room.Member;
import de.datenente.cyberente.space.rooms.StakeSettings;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Function;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;

/**
 * What the menus of all kinds of races have in common: the race somebody drives, the waiting room, and the buttons of the open ones.
 * On the player's thread.
 *
 * @param <S> what whoever opens a race can choose
 */
public final class RoomMenu<S extends StakeSettings<S>> {

    private final Messages messages;
    private final Menus menus;
    private final WaitingRoom<S> waiting;
    private final Races<S> races;
    private final Function<S, Component> describe;
    private final Consumer<Player> overview;

    /**
     * @param describe what was chosen, in one line
     * @param overview shows somebody who is in no race the open ones
     */
    public RoomMenu(
            Messages messages,
            Menus menus,
            WaitingRoom<S> waiting,
            Races<S> races,
            Function<S, Component> describe,
            Consumer<Player> overview) {
        this.messages = messages;
        this.menus = menus;
        this.waiting = waiting;
        this.races = races;
        this.describe = describe;
        this.overview = overview;
    }

    /** What fits now: the race they drive, the one they wait for, or the overview. */
    public void open(Player player) {
        UUID id = player.getUniqueId();
        if (this.races.isRacing(id)) driving(player);
        else
            this.waiting.rooms().of(id).ifPresentOrElse(room -> room(player, room), () -> this.overview.accept(player));
    }

    private MenuEntry button(String key, Material icon, Consumer<Player> onClick) {
        return MenuEntry.of(this.messages.text(key), icon, onClick);
    }

    private void driving(Player player) {
        this.menus.show(
                player,
                Menu.list(this.messages.text("race.menu.title"))
                        .button(button("race.menu.reset", Material.ENDER_PEARL, this.races::reset))
                        .button(button("race.menu.give-up", Material.BARRIER, this.races::leave))
                        .build());
    }

    /** One button for each open race; a click brings somebody into its waiting room. */
    public void addOpen(Menu.Builder menu, List<Room<S>> open, Function<S, Material> icon) {
        for (Room<S> room : open) {
            S settings = room.settings();
            menu.button(MenuEntry.of(
                            this.messages.text(
                                    "race.menu.room",
                                    room.host().name(),
                                    room.members().size(),
                                    settings.places()),
                            icon.apply(settings),
                            clicker -> {
                                if (this.waiting.join(clicker, room.id())) open(clicker);
                            })
                    .withHint(this.describe.apply(settings)));
        }
    }

    // region Waiting room
    private void room(Player player, Room<S> room) {
        List<Component> names = room.members().stream()
                .<Component>map(member -> Component.text(member.name()))
                .toList();
        Menu.Builder menu = Menu.list(this.messages.text("race.menu.waiting"))
                .text(this.describe.apply(room.settings()))
                .text(this.messages.text(
                        "race.menu.members",
                        room.members().size(),
                        room.settings().places(),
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
        Room<S> room = this.waiting.rooms().of(host.getUniqueId()).orElse(null);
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
        List<Member> members =
                this.waiting.rooms().of(host.getUniqueId()).map(Room::members).orElse(List.of());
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
