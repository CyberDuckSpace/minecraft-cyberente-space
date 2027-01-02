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
package de.datenente.cyberente.space.vehicles.horn;

import de.datenente.cyberente.menu.Menu;
import de.datenente.cyberente.menu.MenuEntry;
import de.datenente.cyberente.menu.Menus;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.vehicles.Vehicle;
import de.datenente.cyberente.space.vehicles.Vehicles;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.stream.Stream;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.jspecify.annotations.Nullable;

/** Where players choose their horns: a click takes one and plays it. On their thread. */
public final class HornMenu {

    private final Menus menus;
    private final Messages messages;
    private final Horns horns;
    private final Vehicles vehicles;

    public HornMenu(Menus menus, Messages messages, Horns horns, Vehicles vehicles) {
        this.menus = menus;
        this.messages = messages;
        this.horns = horns;
        this.vehicles = vehicles;
    }

    /** For which vehicles? */
    public void open(Player player, List<HornGroup> groups, @Nullable Consumer<Player> back) {
        Menu.Builder menu = Menu.list(this.messages.text("horns.title")).oneColumn();
        for (HornGroup group : groups) {
            menu.button(MenuEntry.of(
                    label(player, group),
                    group.icon(),
                    clicker -> choose(clicker, group, next -> open(next, groups, back))));
        }
        this.menus.show(player, withBack(menu, back).build());
    }

    private static Menu.Builder withBack(Menu.Builder menu, @Nullable Consumer<Player> back) {
        return back == null ? menu : menu.back(back);
    }

    private Component label(Player player, HornGroup group) {
        return this.messages.text("controls.entry", this.messages.text(group.nameKey()), name(current(player, group)));
    }

    public void choose(Player player, HornGroup group, @Nullable Consumer<Player> back) {
        HornKind current = current(player, group);
        Menu.Builder menu = Menu.list(this.messages.text("horns.choose", this.messages.text(group.nameKey())))
                .staysOpen();
        // From before every group had its own: it stays until the player takes another one
        Stream<HornKind> old = group.horns().contains(current) ? Stream.empty() : Stream.of(current);
        Stream.concat(group.horns().stream(), old)
                .map(horn -> MenuEntry.of(name(horn), Material.GOAT_HORN, clicker -> {
                            take(clicker, group, horn);
                            choose(clicker, group, back);
                        })
                        .withChosen(horn == current))
                .forEach(menu::button);
        this.menus.show(player, withBack(menu, back).build());
    }

    /** What sounds in the vehicle they drive, or in all others of this group. */
    public HornKind current(Player player, HornGroup group) {
        HornKind own = driven(player, group).map(Vehicle::ownHorn).orElse(null);
        return this.horns.of(player, group, own);
    }

    /** From now on, also in a vehicle that had a special one. */
    public void take(Player player, HornGroup group, HornKind horn) {
        this.horns.choose(player, group, horn);
        driven(player, group).ifPresent(Vehicle::dropOwnHorn);
        this.horns.preview(player, horn);
    }

    private Optional<Vehicle> driven(Player player, HornGroup group) {
        return this.vehicles.drivenBy(player).filter(vehicle -> vehicle.tools().horns() == group);
    }

    public Component name(HornKind horn) {
        return this.messages.text(horn.messageKey());
    }
}
