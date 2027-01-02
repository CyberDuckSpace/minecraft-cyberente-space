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
import de.datenente.cyberente.menu.MenuIcon;
import de.datenente.cyberente.menu.Menus;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.compass.Destination;
import de.datenente.cyberente.space.compass.Direction;
import de.datenente.cyberente.space.compass.Needle;
import de.datenente.cyberente.space.compass.PlaceList;
import de.datenente.cyberente.space.compass.WayCompass;
import de.datenente.cyberente.space.vehicles.ship.Ship;
import de.datenente.cyberente.space.vehicles.ship.ShipDestinations;
import de.datenente.cyberente.space.vehicles.ship.ShipHangar;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.jspecify.annotations.Nullable;

/**
 * "Reiseziel": the worlds a spaceship can fly to, the bases, and where the player goes at the moment. The same for all vehicles; cars
 * and boats stay in their world. Also offers the trip when a pilot chooses a {@link Destination} in another world.
 */
final class TravelMenu {

    private final Menus menus;
    private final Messages messages;
    private final TaskScheduler scheduler;
    private final ShipDestinations worlds;
    private final ShipHangar hangar;
    private final WayCompass compass;
    private final PlaceList bases;

    TravelMenu(
            Menus menus,
            Messages messages,
            TaskScheduler scheduler,
            ShipDestinations worlds,
            ShipHangar hangar,
            WayCompass compass,
            PlaceList bases) {
        this.menus = menus;
        this.messages = messages;
        this.scheduler = scheduler;
        this.worlds = worlds;
        this.hangar = hangar;
        this.compass = compass;
        this.bases = bases;
    }

    // region Entry in the menu of the vehicle
    /** Whether there can be anything to choose for this driver. */
    boolean hasChoice(Player driver) {
        return this.hangar.flownBy(driver).isPresent()
                || this.bases.isOn()
                || this.compass.destination(driver).isPresent();
    }

    /** The needle shows the way. */
    MenuIcon icon(Player driver) {
        return MenuIcon.of(Needle.item(this.compass.needle(driver).orElse(null)));
    }

    /** In words: where the player goes, how far it is and in which direction. */
    Optional<Component> goal(Player driver) {
        return this.compass
                .destination(driver)
                .map(goal -> this.compass
                        .destinationHere(driver)
                        .map(here -> this.messages.text("travel.goal", here.name(), this.compass.way(driver, here)))
                        .orElseGet(() -> this.messages.text("travel.goal-elsewhere", goal.name())));
    }
    // endregion

    // region Menu
    void open(Player player, @Nullable Consumer<Player> back) {
        Ship ship = this.hangar.flownBy(player).orElse(null);
        if (ship == null) {
            show(player, null, List.of(), back);
            return;
        }
        look(player, reachable -> {
            if (flies(player, ship)) show(player, ship, reachable, back);
        });
    }

    /** Worlds and the marks of the landing pads belong to the global region. */
    private void look(Player pilot, Consumer<List<ShipDestinations.Destination>> found) {
        World from = pilot.getWorld();
        this.scheduler.runGlobal(() -> {
            List<ShipDestinations.Destination> reachable = this.worlds.from(from);
            this.scheduler.runOn(pilot, () -> found.accept(reachable), null);
        });
    }

    private boolean flies(Player pilot, Ship ship) {
        return this.hangar.flownBy(pilot).filter(ship::equals).isPresent();
    }

    private void show(
            Player player,
            @Nullable Ship ship,
            List<ShipDestinations.Destination> reachable,
            @Nullable Consumer<Player> back) {
        Destination goal = this.compass.destination(player).orElse(null);
        if (reachable.isEmpty() && goal == null && !this.bases.isOn()) {
            this.messages.send(player, "ufo.trip.no-destination");
            return;
        }
        Menu.Builder menu = Menu.list(this.messages.text("vehicle.tool.trip")).oneColumn();
        menu.text(goal(player).orElseGet(() -> heading(player)));
        for (ShipDestinations.Destination world : reachable) menu.button(trip(ship, world));
        if (this.bases.isOn()) {
            menu.button(MenuEntry.of(
                    this.messages.text("travel.bases"),
                    Material.BEACON,
                    clicker -> this.bases.open(clicker, next -> open(next, back))));
        }
        if (goal != null) {
            menu.button(MenuEntry.of(this.messages.text("travel.forget"), Material.GRAY_DYE, clicker -> {
                this.compass.forget(clicker);
                open(clicker, back);
            }));
        }
        if (back != null) menu.back(back);
        this.menus.show(player, menu.build());
    }

    /** Without a destination the needle shows the main base, so the words do as well. */
    private Component heading(Player player) {
        Location home = this.compass.home(player).orElse(null);
        if (home != null) return this.messages.text("travel.home", this.compass.way(player, home));
        float yaw = player.getVehicle() == null
                ? player.getYaw()
                : player.getVehicle().getYaw();
        return this.messages.text(
                "travel.heading", this.messages.text(Direction.ofYaw(yaw).nameKey()));
    }

    private MenuEntry trip(Ship ship, ShipDestinations.Destination world) {
        return MenuEntry.of(
                world.name(this.messages), world.icon(), clicker -> ship.fleet().fly(ship, clicker, world));
    }
    // endregion

    // region Without the menu
    /** @param word the last part of the key of its name; the pilot chooses if several worlds are meant */
    void flyTo(Ship ship, Player pilot, String word) {
        look(pilot, reachable -> {
            List<ShipDestinations.Destination> meant = reachable.stream()
                    .filter(world -> world.word().equals(word))
                    .toList();
            if (meant.isEmpty()) this.messages.send(pilot, "ship.command.no-destination");
            else if (meant.size() == 1) ship.fleet().fly(ship, pilot, meant.getFirst());
            else show(pilot, ship, meant, null);
        });
    }

    /**
     * Asks a pilot whether they want to fly to the world of a destination.
     *
     * @return false if they fly nothing, or are on a trip already
     */
    boolean offer(Player pilot, Destination goal) {
        Ship ship = this.hangar
                .flownBy(pilot)
                .filter(flown -> flown.autopilot().isInHand())
                .orElse(null);
        if (ship == null) return false;
        World wanted = goal.place().getWorld();
        look(pilot, reachable -> {
            Optional<ShipDestinations.Destination> there = reachable.stream()
                    .filter(world -> world.world().equals(wanted))
                    .findFirst();
            if (there.isEmpty()) this.messages.send(pilot, "ship.command.no-destination");
            else if (flies(pilot, ship)) ask(ship, pilot, goal, there.get());
        });
        return true;
    }

    private void ask(Ship ship, Player pilot, Destination goal, ShipDestinations.Destination world) {
        Component name = world.name(this.messages);
        this.menus.show(
                pilot,
                Menu.question(
                        this.messages.text("vehicle.tool.trip"),
                        List.of(this.messages.text("travel.offer", goal.name(), name)),
                        MenuEntry.of(
                                this.messages.text("travel.offer-yes", name),
                                world.icon(),
                                clicker -> ship.fleet().fly(ship, clicker, world)),
                        MenuEntry.closing(this.messages.text("ufo.trip.stay"))));
    }
    // endregion
}
