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

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.features.Feature;
import de.datenente.cyberente.space.vehicles.car.CarData;
import de.datenente.cyberente.space.vehicles.car.CarItem;
import de.datenente.cyberente.space.vehicles.model.CarColors;
import de.datenente.cyberente.space.vehicles.ship.ShipItems;
import java.util.Optional;
import java.util.function.Predicate;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.Nullable;

/** Gives packed vehicles another colour: cars, boats and everything that flies. Everything else about them stays. */
public final class VehiclePaint {

    private final Messages messages;
    private final CarItem cars;
    private final ShipItems ships;
    private final Predicate<Feature> isOn;

    /** @param isOn whether a feature is switched on at the moment */
    public VehiclePaint(Messages messages, CarItem cars, ShipItems ships, Predicate<Feature> isOn) {
        this.messages = messages;
        this.cars = cars;
        this.ships = ships;
        this.isOn = isOn;
    }

    /** Whether it is a vehicle of a kind that is on. */
    public boolean takes(@Nullable ItemStack item) {
        return this.cars
                .read(item)
                .map(car -> car.model().feature())
                .or(() -> ShipItems.read(item).map(ship -> ship.kind().feature()))
                .filter(this.isOn)
                .isPresent();
    }

    /** One of {@link CarColors#NAMES}; empty for a UFO nobody has painted, and for all other items. */
    public Optional<String> color(ItemStack item) {
        return this.cars
                .read(item)
                .map(CarData::color)
                .or(() -> ShipItems.read(item).flatMap(ship -> Optional.ofNullable(ship.color())));
    }

    /** @param color one of {@link CarColors#NAMES} */
    public ItemStack painted(ItemStack item, String color) {
        return this.cars.read(item).isPresent() ? this.cars.withColor(item, color) : this.ships.withColor(item, color);
    }

    public Component name(String color) {
        return this.messages.text(CarColors.NAME_PREFIX + color);
    }

    /** The dye of a colour. */
    public static Material icon(String color) {
        return VehicleDye.dye(color);
    }
}
