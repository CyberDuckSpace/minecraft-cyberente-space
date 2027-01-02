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
import de.datenente.cyberente.space.town.workshop.PaintShop.Vehicle;
import de.datenente.cyberente.space.vehicles.VehiclePaint;
import de.datenente.cyberente.space.vehicles.model.CarColors;
import java.util.List;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.jspecify.annotations.Nullable;

/** The packed vehicles somebody has with them, then the colours. On the player's thread. */
final class PaintMenu {

    private final Messages messages;
    private final Menus menus;
    private final PaintShop shop;

    PaintMenu(Messages messages, Menus menus, PaintShop shop) {
        this.messages = messages;
        this.menus = menus;
        this.shop = shop;
    }

    void open(Player player, WorkshopDesk desk) {
        this.shop.deliver(player);
        showVehicles(player, desk, null);
    }

    /** @param result of the last click, on top */
    private void showVehicles(Player player, WorkshopDesk desk, @Nullable Component result) {
        if (!desk.serves(player)) return;
        List<Vehicle> vehicles = this.shop.vehicles(player);
        Component hint = this.messages.text(
                vehicles.isEmpty() ? "town.workshop.paint.no-vehicle" : "town.workshop.paint.choose");
        this.menus.show(
                player,
                Menu.list(this.messages.text("town.workshop.paint.title"))
                        .text(result == null ? hint : result)
                        .buttons(vehicles.stream()
                                .map(vehicle -> MenuEntry.of(
                                        vehicle.item().effectiveName(),
                                        MenuIcon.of(vehicle.item()),
                                        clicker -> showColors(clicker, desk, vehicle)))
                                .toList())
                        // A menu without buttons does not show its text
                        .buttons(vehicles.isEmpty() ? List.of(desk.backButton()) : List.of())
                        .back(desk::open)
                        .build());
    }

    private void showColors(Player player, WorkshopDesk desk, Vehicle vehicle) {
        if (!desk.serves(player)) return;
        VehiclePaint colors = this.shop.colors();
        String present = colors.color(vehicle.item()).orElse("");
        this.menus.show(
                player,
                Menu.list(vehicle.item().effectiveName())
                        .text(this.messages.text("town.workshop.paint.price", this.shop.priceOf(vehicle)))
                        .buttons(CarColors.NAMES.stream()
                                .map(color -> MenuEntry.of(
                                                colors.name(color),
                                                VehiclePaint.icon(color),
                                                clicker -> paint(clicker, desk, vehicle, color))
                                        .withChosen(color.equals(present)))
                                .toList())
                        .back(clicker -> showVehicles(clicker, desk, null))
                        .build());
    }

    private void paint(Player player, WorkshopDesk desk, Vehicle vehicle, String color) {
        if (!desk.serves(player)) return;
        // Nobody pays for the colour it has
        if (this.shop.colors().color(vehicle.item()).filter(color::equals).isPresent()) {
            showColors(player, desk, vehicle);
            return;
        }
        this.shop.paint(player, vehicle, color, (text, isPainted) -> {
            if (isPainted) desk.ring(player);
            showVehicles(player, desk, text);
        });
    }
}
