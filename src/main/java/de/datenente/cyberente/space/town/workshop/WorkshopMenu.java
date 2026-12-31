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
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.BooleanSupplier;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;

/** What Professor Zahnrad offers: all services that are switched on. On the player's thread. */
final class WorkshopMenu {

    private final Messages messages;
    private final Menus menus;
    private final Component title;
    private final BooleanSupplier enabled;
    private final List<Service> services;

    /**
     * Something he does for players.
     *
     * @param open whether there is it at the moment
     */
    record Service(String nameKey, MenuIcon icon, BooleanSupplier open, BiConsumer<Player, WorkshopDesk> start) {}

    WorkshopMenu(Messages messages, Menus menus, Component title, BooleanSupplier enabled, List<Service> services) {
        this.messages = messages;
        this.menus = menus;
        this.title = title;
        this.enabled = enabled;
        this.services = services;
    }

    /** Somebody clicks him. @return false if he has nothing to offer */
    boolean visit(Player player) {
        if (!this.enabled.getAsBoolean() || open().isEmpty()) return false;
        open(player, new WorkshopDesk(this, player.getLocation()));
        return true;
    }

    private List<Service> open() {
        return this.services.stream()
                .filter(service -> service.open().getAsBoolean())
                .toList();
    }

    void open(Player player, WorkshopDesk desk) {
        if (!desk.serves(player)) return;
        this.menus.show(
                player,
                Menu.list(this.title)
                        .text(this.messages.text("town.workshop.hello"))
                        .buttons(open().stream()
                                .map(service -> MenuEntry.of(
                                        this.messages.text(service.nameKey()),
                                        service.icon(),
                                        clicker -> start(clicker, desk, service)))
                                .toList())
                        .oneColumn()
                        .build());
    }

    private void start(Player player, WorkshopDesk desk, Service service) {
        if (!desk.serves(player)) return;
        if (service.open().getAsBoolean()) service.start().accept(player, desk);
        else this.messages.send(player, "town.workshop.closed");
    }

    boolean serves(Player player, boolean isNear) {
        if (this.enabled.getAsBoolean() && isNear) return true;
        this.messages.send(player, isNear ? "town.workshop.closed" : "town.workshop.too-far");
        return false;
    }

    Component backLabel() {
        return this.messages.text("town.workshop.back");
    }
}
