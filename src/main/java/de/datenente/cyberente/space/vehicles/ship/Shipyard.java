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
package de.datenente.cyberente.space.vehicles.ship;

import de.datenente.cyberente.space.features.Feature;
import de.datenente.cyberente.space.vehicles.ship.animals.AnimalItemListener;
import de.datenente.cyberente.space.vehicles.ship.animals.RescueShips;
import de.datenente.cyberente.space.vehicles.ship.cargo.CargoListener;
import de.datenente.cyberente.space.vehicles.ship.cargo.CargoShips;
import de.datenente.cyberente.space.vehicles.ship.cargo.Freighters;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import org.bukkit.event.Listener;

/** Builds everything around the spaceships: their items, a fleet for each switch and the hangar for {@code /vehicle}. */
public final class Shipyard {

    private final ShipServices services;
    private final ShipItems items;
    private final Map<Feature, ShipFleet> fleets = new EnumMap<>(Feature.class);
    private final ShipHangar hangar;

    /** @param isOn whether a feature is switched on at the moment */
    public Shipyard(ShipServices services, ShipDestinations destinations, Predicate<Feature> isOn) {
        this.services = services;
        this.items = new ShipItems(services.messages(), isOn);
        add(Feature.UFO, ShipTexts.UFO, destinations, isOn);
        add(Feature.SHIPS, ShipTexts.SHIPS, destinations, isOn);
        add(Feature.PLANES, ShipTexts.PLANES, destinations, isOn);
        this.hangar = new ShipHangar(services.messages(), fleets(), destinations, isOn);
    }

    private void add(Feature feature, ShipTexts texts, ShipDestinations destinations, Predicate<Feature> isOn) {
        ShipFleet fleet =
                new ShipFleet(this.services, feature, () -> isOn.test(feature), texts, this.items, destinations);
        this.fleets.put(feature, fleet);
        this.services.rescue().add(fleet);
    }

    public ShipItems items() {
        return this.items;
    }

    public ShipHangar hangar() {
        return this.hangar;
    }

    /** The fleets by their switch. */
    public Map<Feature, ShipFleet> fleets() {
        return Collections.unmodifiableMap(this.fleets);
    }

    /** For the missions. */
    public RescueShips rescueShips() {
        return this.services.rescue();
    }

    /** What missions can load heavy things into. */
    public Freighters freighters() {
        return new Freighters(this.fleets.values(), this.services.vehicle().owners());
    }

    /** What the cargo boxes need to know about the ships. */
    public CargoShips cargoShips() {
        return new CargoShips(this.fleets.values(), this.services.vehicle().owners());
    }

    public void registerRecipes() {
        new ShipRecipes(this.items).register(this.services.plugin());
    }

    /** What belongs to no single fleet. */
    public List<Listener> listeners() {
        return List.of(
                new ShipItemListener(this.services.scheduler(), this.items),
                new CargoListener(),
                new AnimalItemListener(this.services.animals(), this.services.messages()));
    }
}
