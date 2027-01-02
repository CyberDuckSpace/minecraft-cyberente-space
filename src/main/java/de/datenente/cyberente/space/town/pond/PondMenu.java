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
package de.datenente.cyberente.space.town.pond;

import de.datenente.cyberente.menu.Menu;
import de.datenente.cyberente.menu.MenuEntry;
import de.datenente.cyberente.menu.MenuPlace;
import de.datenente.cyberente.menu.Menus;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.race.room.RoomMenu;
import de.datenente.cyberente.space.race.room.WaitingRoom;
import de.datenente.cyberente.space.race.run.Races;
import de.datenente.cyberente.space.rooms.Room;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Function;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Player;

/** The menus of the {@link PondRaces}: open races, an own one, and the best times. On the player's thread. */
final class PondMenu {

    private final Messages messages;
    private final Menus menus;
    private final WaitingRoom<PondSettings> waiting;
    private final PondRaces.Services services;
    private final Function<World, Optional<PondPlace>> pond;
    private final RoomMenu<PondSettings> rooms;

    /** @param pond the one for somebody in this world */
    PondMenu(
            Messages messages,
            Menus menus,
            WaitingRoom<PondSettings> waiting,
            Races<PondSettings> races,
            PondRaces.Services services,
            Function<World, Optional<PondPlace>> pond) {
        this.messages = messages;
        this.menus = menus;
        this.waiting = waiting;
        this.services = services;
        this.pond = pond;
        this.rooms = new RoomMenu<>(messages, menus, waiting, races, this::describe, this::overview);
    }

    /** What fits now: the race they drive, the one they wait for, or all open ones. */
    void open(Player player) {
        this.rooms.open(player);
    }

    private MenuEntry button(String key, Material icon, Consumer<Player> onClick) {
        return MenuEntry.of(this.messages.text(key), icon, onClick);
    }

    private void overview(Player player) {
        PondPlace pond = this.pond.apply(player.getWorld()).orElse(null);
        if (pond == null) return;
        List<Room<PondSettings>> open = this.waiting.rooms().openFor(player.getUniqueId());
        PondSettings usual = PondSettings.usual(pond);
        Menu.Builder menu = Menu.list(this.messages.text("town.times.course"))
                .text(this.messages.text(open.isEmpty() ? "race.menu.none-open" : "race.menu.open"))
                .button(button("race.menu.alone", Material.CLOCK, clicker -> {
                    this.menus.closeWindow(clicker);
                    this.waiting.driveAlone(clicker, usual);
                }))
                .button(button(
                        "race.menu.create",
                        Material.LIME_CONCRETE,
                        clicker -> settings(clicker, usual, new MenuPlace())))
                .button(button("race.menu.times", Material.GOLD_BLOCK, this::readTimes));
        this.rooms.addOpen(menu, open, settings -> Material.OAK_BOAT);
        this.menus.show(player, menu.build());
    }

    private void readTimes(Player player) {
        this.services.times().refreshFor(player, () -> times(player));
    }

    private void times(Player player) {
        this.menus.show(
                player,
                Menu.list(this.messages.text("town.times.menu"))
                        .text(this.services.times().text())
                        .back(this::open)
                        // A list needs a button
                        .button(button("town.times.refresh", Material.CLOCK, this::readTimes))
                        .build());
    }

    /** Every click changes one thing and shows the menu again. */
    private void settings(Player player, PondSettings settings, MenuPlace place) {
        Menu.Builder menu = Menu.list(this.messages.text("race.menu.create"))
                .staysOpen()
                .place(place)
                .back(this::open)
                .button(button("race.menu.go", Material.LIME_CONCRETE, clicker -> {
                    this.waiting.open(clicker, settings);
                    open(clicker);
                }))
                .button(change(
                        "race.menu.laps",
                        Component.text(settings.laps()),
                        Material.REPEATER,
                        settings.withNextLaps(),
                        place));
        this.services
                .races()
                .cashier()
                .money()
                .ifPresent(money -> menu.button(change(
                        "race.menu.stake",
                        settings.stake() == 0
                                ? this.messages.text("race.menu.stake-none")
                                : money.text(settings.stake()),
                        Material.GOLD_NUGGET,
                        settings.withNextStake(),
                        place)));
        menu.button(change(
                "race.menu.who",
                this.messages.text(settings.isOpen() ? "race.menu.who-all" : "race.menu.who-invited"),
                settings.isOpen() ? Material.OAK_DOOR : Material.IRON_DOOR,
                settings.withOpen(!settings.isOpen()),
                place));
        this.menus.show(player, menu.build());
    }

    private MenuEntry change(String key, Component value, Material icon, PondSettings next, MenuPlace place) {
        return MenuEntry.of(this.messages.text(key, value), icon, clicker -> settings(clicker, next, place));
    }

    /** As: 2 laps, stake 10. */
    private Component describe(PondSettings settings) {
        List<Component> all = new ArrayList<>(List.of(this.messages.text("race.menu.laps-short", settings.laps())));
        this.services
                .races()
                .cashier()
                .money()
                .filter(money -> settings.stake() > 0)
                .ifPresent(money -> all.add(this.messages.text("race.menu.stake", money.text(settings.stake()))));
        return Component.join(JoinConfiguration.commas(true), all);
    }
}
