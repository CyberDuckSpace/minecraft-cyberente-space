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
package de.datenente.cyberente.space.vehicles;

import de.datenente.cyberente.menu.Menu;
import de.datenente.cyberente.menu.MenuEntry;
import de.datenente.cyberente.menu.Menus;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.vehicles.controls.ControlGroup;
import de.datenente.cyberente.space.vehicles.controls.ControlMenu;
import de.datenente.cyberente.space.vehicles.controls.VehicleAction;
import de.datenente.cyberente.space.vehicles.horn.HornGroup;
import de.datenente.cyberente.space.vehicles.horn.HornMenu;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;
import org.bukkit.Material;
import org.bukkit.entity.Player;

/** Plain {@code /vehicle} on foot: where vehicles come from, and what is the same in all of them. On the thread of the player. */
final class FootMenu {

    private final Menus menus;
    private final Messages messages;
    private final HornMenu horns;
    private final ControlMenu controls;
    private final Consumer<Player> back;
    private final Supplier<List<HornGroup>> hornGroups;
    private final Supplier<List<ControlGroup>> controlGroups;

    /**
     * @param back to the main menu
     * @param hornGroups those there are on this server at the moment
     * @param controlGroups the same for the keys
     */
    FootMenu(
            Menus menus,
            Messages messages,
            HornMenu horns,
            ControlMenu controls,
            Consumer<Player> back,
            Supplier<List<HornGroup>> hornGroups,
            Supplier<List<ControlGroup>> controlGroups) {
        this.menus = menus;
        this.messages = messages;
        this.horns = horns;
        this.controls = controls;
        this.back = back;
        this.hornGroups = hornGroups;
        this.controlGroups = controlGroups;
    }

    void open(Player player) {
        this.menus.show(
                player,
                Menu.list(this.messages.text("menu.vehicle"))
                        .text(this.messages.text("vehicle.menu.on-foot"))
                        .oneColumn()
                        .button(MenuEntry.of(
                                this.messages.text("horns.title"),
                                VehicleAction.HORN.icon(),
                                clicker -> this.horns.open(clicker, this.hornGroups.get(), this::open)))
                        .button(MenuEntry.of(
                                this.messages.text("controls.button"),
                                Material.COMPARATOR,
                                clicker -> this.controls.open(clicker, this.controlGroups.get(), this::open)))
                        .back(this.back)
                        .build());
    }

    /** {@code /vehicle horn} without a kind. */
    void openHorns(Player player) {
        this.horns.open(player, this.hornGroups.get(), null);
    }
}
