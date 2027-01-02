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

import de.datenente.cyberente.space.vehicles.controls.VehicleAction;
import de.datenente.cyberente.space.vehicles.controls.VehicleTool;
import de.datenente.cyberente.space.vehicles.ship.CargoDoor;
import de.datenente.cyberente.space.vehicles.ship.Ship;
import de.datenente.cyberente.space.vehicles.ship.ShipAbility;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.stream.Stream;
import org.bukkit.Location;
import org.bukkit.entity.Player;

/** What the UFO can do: flashes and the tractor beam below it, see {@link BeamAbility}. */
public final class UfoAbility implements ShipAbility {

    private final Ship ship;
    private final AnimalBoxes boxes;
    private final BeamAbility beam;
    private final CargoDoor cargo;

    public UfoAbility(Ship ship) {
        this.ship = ship;
        this.boxes = new AnimalBoxes(ship, this::places);
        this.beam = new BeamAbility(ship, this.boxes, (pilot, target) -> !target.isInvulnerable());
        this.cargo = new CargoDoor(ship);
    }

    private int places() {
        int usual = this.ship.services().ufoAnimals();
        if (!this.ship.services().hasBeams().getAsBoolean()) return usual;
        return Math.min(usual, this.ship.beam().animals(this.ship.passengers().size()));
    }

    @Override
    public List<VehicleTool> tools() {
        return Stream.concat(
                        Stream.of(VehicleTool.of(VehicleAction.FLASH, this::strike), this.cargo.tool()),
                        this.beam.tools(() -> true).stream())
                .toList();
    }

    private void strike(Player pilot) {
        if (!this.beam.strike(this.ship.ticks())) return;
        Location place = this.ship.place();
        UfoBeam.flash(place, this.ship.gap());
        UfoBeam.hurt(pilot, place);
    }

    @Override
    public void tick(Player pilot) {
        this.beam.tick(pilot);
    }

    @Override
    public void stop() {
        this.beam.stop();
    }

    @Override
    public Optional<Consumer<Player>> hold() {
        return this.cargo.hold();
    }

    @Override
    public Optional<AnimalBoxes> animals() {
        return Optional.of(this.boxes);
    }

    @Override
    public int load() {
        return this.boxes.load();
    }
}
