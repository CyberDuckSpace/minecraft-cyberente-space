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
package de.datenente.cyberente.space.vehicles.ship.animals;

import de.datenente.cyberente.menu.Menu;
import de.datenente.cyberente.menu.MenuEntry;
import de.datenente.cyberente.menu.Menus;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.vehicles.ship.Ship;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.jspecify.annotations.Nullable;

/** The animals on board of a ship: each one can be let down or taken as an item. */
public final class AnimalMenu {

    private final Menus menus;
    private final Messages messages;

    public AnimalMenu(Menus menus, Messages messages) {
        this.menus = menus;
        this.messages = messages;
    }

    /** Nothing if there are none on board. */
    public Optional<MenuEntry> entry(Ship ship, Consumer<Player> back) {
        int aboard = ship.ability().animals().map(AnimalBoxes::load).orElse(0);
        if (aboard == 0) return Optional.empty();
        return Optional.of(MenuEntry.of(
                this.messages.text("ship.animals.menu", aboard),
                Material.COW_SPAWN_EGG,
                clicker -> showAll(ship, clicker, back)));
    }

    private void showAll(Ship ship, Player pilot, Consumer<Player> back) {
        AnimalBoxes boxes = usableBoxes(ship, pilot);
        if (boxes == null) return;
        Menu.Builder menu =
                Menu.list(this.messages.text("ship.animals.title")).oneColumn().back(back);
        int count = 0;
        for (byte[] picture : boxes.pictures()) {
            Entity animal = boxes.look(picture);
            if (animal == null) continue;
            count++;
            menu.button(MenuEntry.of(
                    label(animal), icon(animal), clicker -> showOne(ship, clicker, animal, picture, back)));
        }
        if (count == 0) this.messages.send(pilot, "ship.animals.none");
        else this.menus.show(pilot, menu.build());
    }

    private void showOne(Ship ship, Player pilot, Entity animal, byte[] picture, Consumer<Player> back) {
        this.menus.show(
                pilot,
                Menu.list(label(animal))
                        .oneColumn()
                        .button(button(
                                ship,
                                "ship.animals.set-down",
                                Material.GRASS_BLOCK,
                                (hatch, clicker) -> hatch.letDown(clicker, picture)))
                        .button(button(
                                ship,
                                "ship.animals.take-item",
                                Material.CHEST,
                                (hatch, clicker) -> hatch.takeAsItem(clicker, picture)))
                        .back(clicker -> showAll(ship, clicker, back))
                        .build());
    }

    private MenuEntry button(Ship ship, String key, Material icon, BiConsumer<AnimalHatch, Player> action) {
        return MenuEntry.of(this.messages.text(key), icon, clicker -> {
            AnimalBoxes boxes = usableBoxes(ship, clicker);
            if (boxes != null) action.accept(new AnimalHatch(ship, boxes), clicker);
        });
    }

    /** Menus stay open for long: null if the player does not fly this ship any more. */
    private static @Nullable AnimalBoxes usableBoxes(Ship ship, Player pilot) {
        boolean flies = ship.fleet().drivenBy(pilot) == ship && ship.autopilot().isInHand();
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
}
