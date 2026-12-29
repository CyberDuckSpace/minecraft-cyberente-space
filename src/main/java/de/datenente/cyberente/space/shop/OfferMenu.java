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
package de.datenente.cyberente.space.shop;

import de.datenente.cyberente.menu.Menu;
import de.datenente.cyberente.menu.MenuEntry;
import de.datenente.cyberente.menu.Menus;
import de.datenente.cyberente.messages.Messages;
import java.util.List;
import java.util.function.BiPredicate;
import java.util.function.BooleanSupplier;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.entity.Player;

/** Where an admin chooses which goods an NPC of the shop has. The side bases are one level deeper: there can be many. */
final class OfferMenu {

    private final Messages messages;
    private final Menus menus;
    private final ShopStations stations;
    private final BooleanSupplier ownGoods;

    /** @param ownGoods whether every station has its own goods; else the choice does nothing yet */
    OfferMenu(Messages messages, Menus menus, ShopStations stations, BooleanSupplier ownGoods) {
        this.messages = messages;
        this.menus = menus;
        this.stations = stations;
        this.ownGoods = ownGoods;
    }

    /** One NPC while its menu is open. */
    private record Visit(Component name, String target, BiPredicate<Player, String> change) {}

    /** @param target of the NPC at the moment */
    void open(Player player, Component name, String target, BiPredicate<Player, String> change) {
        open(player, new Visit(name, target, change));
    }

    private void open(Player player, Visit visit) {
        Menu.Builder menu = menu(visit);
        if (!this.ownGoods.getAsBoolean()) menu.text(this.messages.text("shop.offer.no-effect"));
        menu.button(button(visit, "", this.messages.text("shop.offer.here"), Material.COMPASS))
                .button(button(
                        visit, ShopStation.EVERYWHERE.id(), this.messages.text("shop.offer.all"), Material.CHEST));
        for (ShopStation station : ShopStation.MAIN) menu.button(button(visit, station, Material.BEACON));
        if (!this.stations.sideBases().isEmpty()) {
            menu.button(MenuEntry.of(
                    this.messages.text("shop.offer.bases"),
                    Material.QUARTZ_BLOCK,
                    clicker -> openBases(clicker, visit)));
        }
        this.menus.show(player, menu.build());
    }

    private void openBases(Player player, Visit visit) {
        Menu.Builder menu = menu(visit).back(clicker -> open(clicker, visit));
        List<ShopStation> bases = this.stations.sideBases();
        for (ShopStation base : bases) menu.button(button(visit, base, Material.QUARTZ_BLOCK));
        this.menus.show(player, menu.build());
    }

    private Menu.Builder menu(Visit visit) {
        return Menu.list(this.messages.text("shop.offer.title", visit.name()));
    }

    private MenuEntry button(Visit visit, ShopStation station, Material icon) {
        return button(visit, station.id(), this.stations.name(station), icon);
    }

    private MenuEntry button(Visit visit, String target, Component label, Material icon) {
        return MenuEntry.of(label, icon, clicker -> {
                    if (!visit.change().test(clicker, target)) this.messages.send(clicker, "npc.look-at-one");
                })
                .withChosen(target.equals(visit.target()));
    }
}
