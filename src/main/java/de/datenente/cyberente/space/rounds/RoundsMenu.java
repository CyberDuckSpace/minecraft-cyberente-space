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
package de.datenente.cyberente.space.rounds;

import de.datenente.cyberente.menu.Menu;
import de.datenente.cyberente.menu.MenuEntry;
import de.datenente.cyberente.menu.Menus;
import de.datenente.cyberente.space.menus.Windows;
import de.datenente.cyberente.space.rooms.Room;
import java.util.List;
import java.util.OptionalLong;
import java.util.function.Consumer;
import java.util.stream.Stream;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;
import org.bukkit.Material;
import org.bukkit.entity.Player;

/** The menus of the rounds: open ones, an own one in three steps, and the waiting room. On the player's thread. */
final class RoundsMenu {

    /** Digits and dots of {@link RoundSettings#MAX_STAKE}. */
    private static final int STAKE_LENGTH = 18;

    private final RoundServices services;
    private final Menus menus;
    private final Windows windows;
    private final Rounds rounds;

    RoundsMenu(RoundServices services, Menus menus, Rounds rounds) {
        this.services = services;
        this.menus = menus;
        this.windows = new Windows(services.scheduler(), services.messages(), menus);
        this.rounds = rounds;
    }

    /**
     * What fits now: the round he plays or waits for, or all open ones.
     *
     * @param modes for new rounds
     */
    void open(Player player, List<RoundMode> modes) {
        if (this.rounds.isPlaying(player.getUniqueId())) playing(player);
        else
            this.rounds
                    .waitingIn(player.getUniqueId())
                    .ifPresentOrElse(room -> room(player, room), () -> overview(player, modes));
    }

    private Component text(String key, Object... values) {
        return this.services.messages().text(key, values);
    }

    private void playing(Player player) {
        this.menus.show(
                player,
                Menu.list(text("rounds.menu.title"))
                        .text(text("rounds.menu.playing"))
                        .button(MenuEntry.of(text("rounds.menu.give-up"), Material.BARRIER, this.rounds::giveUp))
                        .build());
    }

    // region Open rounds
    private void overview(Player player, List<RoundMode> modes) {
        List<RoundMode> mine = modes.stream()
                .filter(mode -> mode.isOpen() && player.hasPermission(mode.permission()))
                .toList();
        if (mine.isEmpty()) {
            this.services.messages().send(player, "game.none-open");
            return;
        }
        List<Room<RoundSettings>> open = this.rounds.openFor(player);
        Menu.Builder menu = Menu.list(text("rounds.menu.title"))
                .oneColumn()
                .text(text(open.isEmpty() ? "rounds.menu.none-open" : "rounds.menu.open"))
                .button(MenuEntry.of(
                        text("rounds.menu.create"), Material.LIME_CONCRETE, clicker -> create(clicker, mine)));
        for (Room<RoundSettings> room : open) {
            RoundSettings settings = room.settings();
            menu.button(MenuEntry.of(
                            text(
                                    "rounds.menu.room",
                                    room.host().name(),
                                    room.members().size(),
                                    settings.places()),
                            settings.goal().about().icon(),
                            clicker -> {
                                if (this.rounds.join(clicker, room.id())) open(clicker, modes);
                            })
                    .withHint(describe(settings)));
        }
        this.menus.show(player, menu.build());
    }

    /** As: Lucky Block, first on the island, stake 10. */
    private Component describe(RoundSettings settings) {
        Stream<Component> what =
                Stream.of(settings.mode().name(), text(settings.goal().about().nameKey()));
        return Component.join(
                JoinConfiguration.commas(true),
                Stream.concat(what, stake(settings).stream()).toList());
    }

    private List<Component> stake(RoundSettings settings) {
        return this.services.money().get().stream()
                .filter(money -> settings.stake() > 0)
                .map(money -> text("rounds.menu.stake", money.text(settings.stake())))
                .toList();
    }
    // endregion

    // region An own one
    private void create(Player player, List<RoundMode> modes) {
        if (modes.size() == 1) {
            goals(player, modes.getFirst(), clicker -> open(clicker, modes));
            return;
        }
        Menu.Builder menu =
                Menu.list(text("rounds.menu.which-game")).oneColumn().back(clicker -> open(clicker, modes));
        for (RoundMode mode : modes) {
            Material icon = mode.goals().getFirst().about().icon();
            menu.button(MenuEntry.of(
                    mode.name(), icon, clicker -> goals(clicker, mode, again -> create(again, modes))));
        }
        this.menus.show(player, menu.build());
    }

    private void goals(Player player, RoundMode mode, Consumer<Player> back) {
        Menu.Builder menu =
                Menu.list(text("rounds.menu.which-goal")).oneColumn().back(back);
        for (RoundGoal goal : mode.goals()) {
            RoundGoal.About about = goal.about();
            menu.button(MenuEntry.of(
                            text(about.nameKey()),
                            about.icon(),
                            clicker -> stake(clicker, mode, goal, again -> goals(again, mode, back)))
                    .withHint(text(
                            "rounds.menu.goal-hint",
                            text(about.hintKey()),
                            text(about.hands().hintKey()))));
        }
        this.menus.show(player, menu.build());
    }

    private void stake(Player player, RoundMode mode, RoundGoal goal, Consumer<Player> back) {
        if (this.services.money().get().isEmpty()) {
            open(player, new RoundSettings(mode, goal, 0));
            return;
        }
        this.menus.show(
                player,
                Menu.list(text("rounds.menu.which-stake"))
                        .oneColumn()
                        .back(back)
                        .text(text("rounds.menu.stake-hint"))
                        .button(MenuEntry.of(
                                text("rounds.menu.no-stake"),
                                Material.LIGHT_GRAY_CONCRETE,
                                clicker -> open(clicker, new RoundSettings(mode, goal, 0))))
                        .button(MenuEntry.of(
                                text("rounds.menu.own-stake"),
                                Material.GOLD_NUGGET,
                                clicker -> askForStake(clicker, mode, goal, back)))
                        .build());
    }

    /** @param back what the question before it leads back to */
    private void askForStake(Player player, RoundMode mode, RoundGoal goal, Consumer<Player> back) {
        Consumer<Player> again = clicker -> stake(clicker, mode, goal, back);
        this.windows.ask(
                player,
                text("rounds.menu.which-stake"),
                List.of(text("rounds.menu.stake-hint")),
                text("rounds.menu.stake-input"),
                STAKE_LENGTH,
                answer -> {
                    OptionalLong stake = RoundSettings.stake(answer);
                    if (stake.isPresent()) {
                        open(player, new RoundSettings(mode, goal, stake.getAsLong()));
                        return;
                    }
                    this.services.messages().send(player, "rounds.stake.no-number", answer);
                    again.accept(player);
                },
                again);
    }

    private void open(Player player, RoundSettings settings) {
        if (this.rounds.open(player, settings)) open(player, List.of(settings.mode()));
    }
    // endregion

    // region Waiting room
    private void room(Player player, Room<RoundSettings> room) {
        List<Component> names = room.members().stream()
                .<Component>map(member -> Component.text(member.name()))
                .toList();
        Menu.Builder menu = Menu.list(text("rounds.menu.waiting"))
                .text(describe(room.settings()))
                .text(text(room.settings().goal().about().hintKey()))
                .text(text(room.settings().goal().about().hands().hintKey()))
                .text(text(
                        "rounds.menu.members",
                        names.size(),
                        room.settings().places(),
                        Component.join(JoinConfiguration.commas(true), names)));
        if (room.isHost(player.getUniqueId())) {
            boolean isAlone = names.size() < Round.MIN_PLAYERS;
            menu.button(MenuEntry.of(text("rounds.menu.start"), Material.LIME_CONCRETE, clicker -> {
                        this.menus.closeWindow(clicker);
                        this.rounds.start(clicker);
                    })
                    .withLocked(isAlone)
                    .withHint(text(isAlone ? "rounds.menu.start-alone" : "rounds.menu.start-hint")));
        } else {
            menu.text(text("rounds.menu.wait", room.host().name()));
        }
        menu.button(MenuEntry.of(text("rounds.menu.leave"), Material.BARRIER, this.rounds::leaveRoom));
        this.menus.show(player, menu.build());
    }
    // endregion
}
