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
package de.datenente.cyberente.space.town.guide;

import de.datenente.cyberente.menu.MenuEntry;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.bases.BaseExtra;
import de.datenente.cyberente.space.town.Towns;
import de.datenente.cyberente.space.town.pond.PondRaces;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Stream;
import org.bukkit.Material;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jspecify.annotations.Nullable;

/** Fridolin in the menu of Quakenburg, and {@code /bases quakenburg tour}, {@code guide on|off} and {@code race}. */
final class TownExtra implements BaseExtra {

    private static final String TOUR = "tour";
    private static final String GUIDE = "guide";
    private static final String ON = "on";
    private static final String OFF = "off";

    private final Messages messages;
    private final GuideMenu menu;
    private final TourGuide tours;
    private final PondRaces ponds;

    TownExtra(Messages messages, GuideMenu menu, TourGuide tours, PondRaces ponds) {
        this.messages = messages;
        this.menu = menu;
        this.tours = tours;
        this.ponds = ponds;
    }

    @Override
    public String base() {
        return Towns.ID;
    }

    /** The tour at once, the rest of what Fridolin offers a level deeper. */
    @Override
    public List<MenuEntry> buttons(Player player, Consumer<Player> back) {
        if (!player.hasPermission(TownCommand.PERMISSION)) return List.of();
        MenuEntry tour = this.menu.tour(player);
        boolean isPossible = this.tours.isGuiding(player) || this.tours.isInTown(player);
        return List.of(
                isPossible ? tour : tour.withLocked(true).withHint(this.messages.text("town.guide.away")),
                MenuEntry.of(
                        this.messages.text("town.guide.menu.races"),
                        Material.GOLD_BLOCK,
                        clicker -> this.menu.open(clicker, back)));
    }

    @Override
    public List<String> words(CommandSender sender) {
        if (!sender.hasPermission(TownCommand.PERMISSION)) return List.of();
        return Stream.concat(Stream.of(TOUR, GUIDE + " " + ON, GUIDE + " " + OFF), this.ponds.words())
                .toList();
    }

    @Override
    public boolean run(Player player, List<String> words) {
        Runnable action = action(player, words);
        if (action == null) return false;
        if (player.hasPermission(TownCommand.PERMISSION)) action.run();
        else this.messages.send(player, "common.no-permission");
        return true;
    }

    private @Nullable Runnable action(Player player, List<String> words) {
        if (words.equals(List.of(TOUR))) return () -> this.menu.startTour(player);
        if (words.equals(List.of(GUIDE, ON))) return () -> this.menu.choose(player, true);
        if (words.equals(List.of(GUIDE, OFF))) return () -> this.menu.choose(player, false);
        return this.ponds.action(player, words).orElse(null);
    }
}
