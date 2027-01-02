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
import de.datenente.cyberente.space.upgrades.BeamBoost;
import de.datenente.cyberente.space.upgrades.Levels;
import de.datenente.cyberente.space.vehicles.controls.ControlMenu;
import de.datenente.cyberente.space.vehicles.controls.ControlStyle;
import de.datenente.cyberente.space.vehicles.controls.VehicleAction;
import de.datenente.cyberente.space.vehicles.controls.VehicleTool;
import de.datenente.cyberente.space.vehicles.horn.HornGroup;
import de.datenente.cyberente.space.vehicles.horn.HornMenu;
import de.datenente.cyberente.space.vehicles.ship.Ship;
import de.datenente.cyberente.space.vehicles.ship.animals.AnimalMenu;
import de.datenente.cyberente.space.vehicles.ship.cargo.CargoHold;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;

/**
 * The one menu for all vehicles: it only shows what this one can do, and what is rare is one level deeper. Menus stay open for long,
 * so every click looks again whether the player still drives, or still stands next to it. On the thread of the player.
 */
final class OnboardMenu implements VehicleMenus {

    /** Whoever is further away cannot use a vehicle from outside (blocks). */
    static final double REACH = CargoHold.REACH;

    private final Menus menus;
    private final Messages messages;
    private final Vehicles vehicles;
    private final TravelMenu travel;
    private final AnimalMenu animals;
    private final HornMenu horns;
    private final ControlMenu controls;
    private final ControlStyle style;

    OnboardMenu(
            Menus menus,
            Messages messages,
            Vehicles vehicles,
            TravelMenu travel,
            HornMenu horns,
            ControlMenu controls,
            ControlStyle style) {
        this.menus = menus;
        this.messages = messages;
        this.vehicles = vehicles;
        this.travel = travel;
        this.animals = new AnimalMenu(menus, messages);
        this.horns = horns;
        this.controls = controls;
        this.style = style;
    }

    // region On board
    @Override
    public void aboard(Player driver) {
        this.vehicles.drivenBy(driver).ifPresent(vehicle -> show(vehicle, driver));
    }

    private void show(Vehicle vehicle, Player driver) {
        Menu.Builder menu = Menu.list(this.messages.text("vehicle.menu.title")).oneColumn();
        boolean isFree = vehicle.canUse(VehicleAction.HOLD);
        vehicle.tools().listed(this.style.isOneItem(driver)).forEach(tool -> menu.button(tool(vehicle, tool)));
        if (!isFree) {
            // On a trip there is only one thing to choose
            vehicle.tools().find(VehicleAction.FLY.word()).ifPresent(tool -> menu.button(tool(vehicle, tool)));
            this.menus.show(driver, menu.build());
            return;
        }
        if (this.travel.hasChoice(driver)) {
            menu.button(MenuEntry.of(
                            this.messages.text("vehicle.tool.trip"),
                            this.travel.icon(driver),
                            driving(vehicle, clicker -> this.travel.open(clicker, this::aboard)))
                    .withHint(this.travel.goal(driver).orElse(null)));
        }
        if (vehicle instanceof Ship ship) this.animals.entry(ship, this::aboard).ifPresent(menu::button);
        int passengers = vehicle.riders().size() - 1;
        if (passengers > 0) {
            menu.button(MenuEntry.of(
                    this.messages.text("vehicle.menu.passengers", passengers),
                    Material.PLAYER_HEAD,
                    driving(vehicle, clicker -> showPassengers(vehicle, clicker))));
        }
        menu.button(MenuEntry.of(
                this.messages.text("vehicle.menu.pack"), Material.BUNDLE, driving(vehicle, vehicle::pack)));
        menu.button(MenuEntry.of(
                this.messages.text("vehicle.menu.set-up"),
                Material.COMPARATOR,
                driving(vehicle, clicker -> showSetUp(vehicle, clicker))));
        this.menus.show(driver, menu.build());
    }

    private Consumer<Player> driving(Vehicle vehicle, Consumer<Player> action) {
        return clicker -> {
            if (this.vehicles.drivenBy(clicker).filter(vehicle::equals).isPresent()) action.accept(clicker);
        };
    }

    private MenuEntry tool(Vehicle vehicle, VehicleTool tool) {
        MenuEntry entry = MenuEntry.of(
                this.messages.text(tool.label().get(), tool.count().getAsInt()),
                tool.action().icon(),
                driving(vehicle, clicker -> {
                    // A trip can have begun since
                    if (vehicle.tools().usable().contains(tool)) vehicle.tools().useOnce(clicker, tool);
                    if (!tool.action().opensWindow()) aboard(clicker);
                }));
        if (tool.action() != VehicleAction.BEAM || !(vehicle instanceof Ship ship)) return entry;
        Levels levels = ship.beamLevels();
        if (levels.isNone()) return entry;
        return entry.withHint(BeamBoost.DEVICE.text(this.messages, levels));
    }

    private void showSetUp(Vehicle vehicle, Player driver) {
        HornGroup horn = vehicle.tools().horns();
        Consumer<Player> again = driving(vehicle, clicker -> showSetUp(vehicle, clicker));
        this.menus.show(
                driver,
                Menu.list(this.messages.text("vehicle.menu.set-up"))
                        .oneColumn()
                        .button(MenuEntry.of(
                                this.messages.text(
                                        "controls.entry",
                                        this.messages.text("horns.title"),
                                        this.horns.name(this.horns.current(driver, horn))),
                                VehicleAction.HORN.icon(),
                                clicker -> this.horns.choose(clicker, horn, again)))
                        .button(MenuEntry.of(
                                this.messages.text("controls.button"),
                                Material.COMPARATOR,
                                clicker -> this.controls.open(
                                        clicker, List.of(vehicle.tools().group()), again)))
                        .back(this::aboard)
                        .build());
    }

    /** A click lets somebody get out. */
    private void showPassengers(Vehicle vehicle, Player driver) {
        Menu.Builder menu = Menu.list(this.messages.text("vehicle.menu.passengers-title"));
        for (Player rider : vehicle.riders()) {
            if (rider.equals(driver)) continue;
            menu.button(MenuEntry.of(
                    this.messages.text("vehicle.menu.let-out", rider.getName()),
                    Material.PLAYER_HEAD,
                    driving(vehicle, clicker -> {
                        if (vehicle.riders().contains(rider)) rider.leaveVehicle();
                        aboard(clicker);
                    })));
        }
        this.menus.show(driver, menu.back(this::aboard).build());
    }
    // endregion

    // region From outside
    @Override
    public void outside(Player player, Vehicle vehicle) {
        Menu.Builder menu =
                Menu.list(this.messages.text("vehicle.menu.outside")).oneColumn();
        vehicle.hold()
                .ifPresent(open -> menu.button(MenuEntry.of(
                        this.messages.text("ship.hold.title"),
                        VehicleAction.HOLD.icon(),
                        near(vehicle, (clicker, there) -> open.accept(clicker)))));
        menu.button(MenuEntry.of(
                this.messages.text("vehicle.menu.pack"),
                Material.BUNDLE,
                near(vehicle, (clicker, there) -> there.pack(clicker))));
        this.menus.show(player, menu.build());
    }

    private Consumer<Player> near(Vehicle vehicle, BiConsumer<Player, Vehicle> action) {
        return clicker -> {
            if (isNear(clicker, vehicle)) action.accept(clicker, vehicle);
            else this.messages.send(clicker, "vehicle.menu.too-far");
        };
    }

    private static boolean isNear(Player player, Vehicle vehicle) {
        if (vehicle.isRemoved() || !Bukkit.isOwnedByCurrentRegion(vehicle.seat())) return false;
        Location place = vehicle.seat().getLocation();
        Location from = player.getLocation();
        return place.getWorld().equals(from.getWorld()) && place.distanceSquared(from) <= REACH * REACH;
    }
    // endregion

    @Override
    public void travel(Player driver) {
        this.travel.open(driver, null);
    }
}
