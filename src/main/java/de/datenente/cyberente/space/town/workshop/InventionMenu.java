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
package de.datenente.cyberente.space.town.workshop;

import de.datenente.cyberente.menu.Menu;
import de.datenente.cyberente.menu.MenuEntry;
import de.datenente.cyberente.menu.MenuIcon;
import de.datenente.cyberente.menu.Menus;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.town.inventions.Invention;
import de.datenente.cyberente.space.town.workshop.InventionBench.Need;
import java.util.List;
import java.util.stream.Stream;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.jspecify.annotations.Nullable;

/** The inventions, then what one can do and what it needs. On the player's thread. */
final class InventionMenu {

    private final Messages messages;
    private final Menus menus;
    private final InventionBench bench;

    InventionMenu(Messages messages, Menus menus, InventionBench bench) {
        this.messages = messages;
        this.menus = menus;
        this.bench = bench;
    }

    void open(Player player, WorkshopDesk desk) {
        if (!desk.serves(player)) return;
        List<MenuEntry> buttons = Stream.of(Invention.values())
                .map(invention -> MenuEntry.of(
                        this.messages.text(invention.nameKey()),
                        MenuIcon.of(this.bench.picture(invention)),
                        clicker -> show(clicker, desk, invention, null)))
                .toList();
        this.menus.show(
                player,
                Menu.list(this.messages.text("town.workshop.build.title"))
                        .text(this.messages.text("town.workshop.build.choose"))
                        .buttons(buttons)
                        .back(desk::open)
                        .build());
    }

    /** @param result of the last click, on top */
    private void show(Player player, WorkshopDesk desk, Invention invention, @Nullable Component result) {
        if (!desk.serves(player)) return;
        Menu.Builder menu = Menu.list(this.messages.text(invention.nameKey()));
        if (result != null) menu.text(result);
        this.messages.lines(invention.loreKey()).forEach(menu::text);
        menu.text(this.messages.text("town.workshop.build.needs", needs(player, invention)));
        this.menus.show(
                player,
                menu.button(MenuEntry.of(
                                this.messages.text("town.workshop.build.start"),
                                Material.SMITHING_TABLE,
                                clicker -> build(clicker, desk, invention)))
                        .back(clicker -> open(clicker, desk))
                        .build());
    }

    private Component needs(Player player, Invention invention) {
        return Component.join(
                JoinConfiguration.commas(true),
                this.bench.needs(player, invention).stream().map(this::need).toList());
    }

    private Component need(Need need) {
        return this.messages.text(
                need.isMet() ? "town.workshop.build.there" : "town.workshop.build.amount",
                need.amount(),
                need.item().name());
    }

    private void build(Player player, WorkshopDesk desk, Invention invention) {
        if (!desk.serves(player)) return;
        InventionBench.Result result = this.bench.build(player, invention);
        if (result.isBuilt()) desk.ring(player);
        show(player, desk, invention, result.text());
    }
}
