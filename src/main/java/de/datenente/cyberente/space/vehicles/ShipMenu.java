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

import de.datenente.cyberente.menu.MenuDialogs;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.vehicles.ShipDestinations.Destination;
import io.papermc.paper.registry.data.dialog.ActionButton;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.jspecify.annotations.Nullable;

/** The menu of the pilot: where to fly, and the animals on board. */
final class ShipMenu {

    private final ShipFleet fleet;
    private final ShipDestinations destinations;
    private final MenuDialogs dialogs;
    private final Messages messages;

    ShipMenu(ShipFleet fleet, ShipDestinations destinations, MenuDialogs dialogs) {
        this.fleet = fleet;
        this.destinations = destinations;
        this.dialogs = dialogs;
        this.messages = fleet.messages;
    }

    // region Where to fly
    void open(Ship ship, Player pilot) {
        World from = pilot.getWorld();
        // Worlds and the marks of the landing pads belong to the global region
        this.fleet.scheduler.runGlobal(() -> {
            List<Destination> reachable = this.destinations.from(from);
            this.fleet.scheduler.runOn(pilot, () -> showChoice(ship, pilot, reachable), null);
        });
    }

    private void showChoice(Ship ship, Player pilot, List<Destination> reachable) {
        if (this.fleet.drivenBy(pilot) != ship) return;
        List<ActionButton> buttons = new ArrayList<>();
        for (Destination destination : reachable) {
            buttons.add(this.dialogs.button(
                    destination.name(this.messages),
                    destination.icon(),
                    (clicker, view) -> this.fleet.fly(ship, clicker, destination)));
        }
        animalsButton(ship).ifPresent(buttons::add);
        if (buttons.isEmpty()) {
            this.messages.send(pilot, "ufo.trip.no-destination");
            return;
        }
        // Among the destinations, not as the exit: there Java players did not find it
        buttons.add(this.dialogs.button(this.messages.text("ufo.trip.stay"), Material.BARRIER, (clicker, view) -> {}));
        this.dialogs.show(pilot, this.messages.text("ufo.trip.choice"), List.of(), List.of(), buttons, 1, null);
    }

    /** @param word the last part of the key of its name; the pilot chooses if several worlds are meant */
    void flyTo(Ship ship, Player pilot, String word) {
        World from = pilot.getWorld();
        this.fleet.scheduler.runGlobal(() -> {
            List<Destination> meant = this.destinations.from(from).stream()
                    .filter(destination -> destination.word().equals(word))
                    .toList();
            this.fleet.scheduler.runOn(pilot, () -> start(ship, pilot, meant), null);
        });
    }

    private void start(Ship ship, Player pilot, List<Destination> meant) {
        if (meant.isEmpty()) this.messages.send(pilot, "ship.command.no-destination");
        else if (meant.size() == 1) this.fleet.fly(ship, pilot, meant.getFirst());
        else showChoice(ship, pilot, meant);
    }
    // endregion

    // region Animals
    /** Nothing if there are none on board. */
    Optional<ActionButton> animalsButton(Ship ship) {
        int aboard = ship.ability().animals().map(AnimalBoxes::load).orElse(0);
        if (aboard == 0) return Optional.empty();
        return Optional.of(this.dialogs.button(
                this.messages.text("ship.animals.menu", aboard),
                Material.COW_SPAWN_EGG,
                (clicker, view) -> showAnimals(ship, clicker)));
    }

    private void showAnimals(Ship ship, Player pilot) {
        AnimalBoxes boxes = usableBoxes(ship, pilot);
        if (boxes == null) return;
        List<ActionButton> buttons = new ArrayList<>();
        for (byte[] picture : boxes.pictures()) {
            Entity animal = boxes.look(picture);
            if (animal == null) continue;
            buttons.add(this.dialogs.button(
                    label(animal), icon(animal), (clicker, view) -> showAnimal(ship, clicker, animal, picture)));
        }
        if (buttons.isEmpty()) this.messages.send(pilot, "ship.animals.none");
        else show(pilot, this.messages.text("ship.animals.title"), buttons, clicker -> open(ship, clicker));
    }

    /** What to do with one of them. */
    private void showAnimal(Ship ship, Player pilot, Entity animal, byte[] picture) {
        List<ActionButton> buttons = List.of(
                button(
                        ship,
                        "ship.animals.set-down",
                        Material.GRASS_BLOCK,
                        (hatch, clicker) -> hatch.letDown(clicker, picture)),
                button(
                        ship,
                        "ship.animals.take-item",
                        Material.CHEST,
                        (hatch, clicker) -> hatch.takeAsItem(clicker, picture)));
        show(pilot, label(animal), buttons, clicker -> showAnimals(ship, clicker));
    }

    private ActionButton button(Ship ship, String key, Material icon, BiConsumer<AnimalHatch, Player> action) {
        return this.dialogs.button(this.messages.text(key), icon, (clicker, view) -> {
            AnimalBoxes boxes = usableBoxes(ship, clicker);
            if (boxes != null) action.accept(new AnimalHatch(ship, boxes), clicker);
        });
    }

    /** Menus stay open for long: null if the player does not fly this ship any more. */
    private @Nullable AnimalBoxes usableBoxes(Ship ship, Player pilot) {
        boolean flies = this.fleet.drivenBy(pilot) == ship && ship.autopilot().isInHand();
        return flies ? ship.ability().animals().orElse(null) : null;
    }

    private Component label(Entity animal) {
        return animal.customName() == null
                ? this.messages.text("ship.animals.entry", AnimalItems.kind(animal))
                : this.messages.text("ship.animals.entry-named", AnimalItems.name(animal), AnimalItems.kind(animal));
    }

    private static Material icon(Entity animal) {
        Material egg = Bukkit.getItemFactory().getSpawnEgg(animal.getType());
        return egg == null ? Material.LEAD : egg;
    }

    private void show(Player player, Component title, List<ActionButton> choices, Consumer<Player> back) {
        List<ActionButton> buttons = new ArrayList<>(choices);
        buttons.add(this.dialogs.button(
                this.messages.text("menu.back"), Material.ARROW, (clicker, view) -> back.accept(clicker)));
        this.dialogs.show(player, title, List.of(), List.of(), buttons, 1, null);
    }
    // endregion
}
