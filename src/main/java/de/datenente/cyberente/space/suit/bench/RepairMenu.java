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
package de.datenente.cyberente.space.suit.bench;

import de.datenente.cyberente.menu.Menu;
import de.datenente.cyberente.menu.MenuEntry;
import de.datenente.cyberente.menu.MenuIcon;
import de.datenente.cyberente.menu.Menus;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.suit.bench.SuitWorkshop.Part;
import java.util.List;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * Only the {@linkplain BenchRepairs repairs} of a bench, for somebody who offers nothing else: the worn devices, then how one is
 * paid. On the player's thread; every click asks again what is there.
 */
final class RepairMenu {

    private final Messages messages;
    private final Menus menus;
    private final SuitWorkshop workshop;
    private final BenchRepairs repairs;
    private final BenchAccess access;

    RepairMenu(Messages messages, Menus menus, SuitWorkshop workshop, BenchRepairs repairs, BenchAccess access) {
        this.messages = messages;
        this.menus = menus;
        this.workshop = workshop;
        this.repairs = repairs;
        this.access = access;
    }

    void open(Player player, Location place) {
        showDevices(player, place, null);
    }

    /** @param result of the last repair, on top */
    private void showDevices(Player player, Location place, @Nullable Component result) {
        if (!this.access.allows(player, place)) return;
        List<MenuEntry> buttons = this.workshop.parts(player).stream()
                .flatMap(part -> this.workshop.item(player, part).stream()
                        .filter(item -> !this.repairs.offers(player, item).isEmpty())
                        .map(item -> device(place, part, item)))
                .toList();
        // A menu without buttons does not show its text
        if (buttons.isEmpty()) {
            player.sendMessage(result == null ? this.messages.text("battery.repair.nothing-worn") : result);
            this.menus.closeWindow(player);
            return;
        }
        Component hint = this.messages.text("battery.repair.choose");
        this.menus.show(
                player,
                Menu.list(this.messages.text("battery.repair.title"))
                        .text(result == null ? hint : result)
                        .buttons(buttons)
                        .build());
    }

    private MenuEntry device(Location place, Part part, ItemStack item) {
        return MenuEntry.of(item.effectiveName(), MenuIcon.of(item), clicker -> showWays(clicker, place, part));
    }

    private void showWays(Player player, Location place, Part part) {
        if (!this.access.allows(player, place)) return;
        ItemStack item = this.workshop.item(player, part).orElse(null);
        List<BenchRepairs.Offer> offers = item == null ? List.of() : this.repairs.offers(player, item);
        if (offers.isEmpty()) {
            showDevices(player, place, this.messages.text("suit.bench.gone"));
            return;
        }
        this.menus.show(
                player,
                Menu.list(item.effectiveName())
                        .text(this.messages.text("battery.repair.how"))
                        .buttons(offers.stream()
                                .map(offer -> way(place, part, offer))
                                .toList())
                        .back(clicker -> showDevices(clicker, place, null))
                        .build());
    }

    private MenuEntry way(Location place, Part part, BenchRepairs.Offer offer) {
        Component label = this.messages.text("battery.repair.button", offer.label(), offer.price());
        return MenuEntry.of(label, offer.icon(), clicker -> {
            if (!this.access.allows(clicker, place)) return;
            this.repairs.repair(clicker, part, offer.way(), (text, isTold) -> showDevices(clicker, place, text));
        });
    }
}
