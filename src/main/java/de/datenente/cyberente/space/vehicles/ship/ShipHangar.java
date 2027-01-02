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

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.features.Feature;
import de.datenente.cyberente.space.vehicles.ship.cargo.CargoHold;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Predicate;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.jspecify.annotations.Nullable;

/**
 * What {@code /vehicle} can do with spaceships. Players do not get one there, they come from the workbench or the shop. Call on the
 * player's thread.
 */
public final class ShipHangar {

    private final Messages messages;
    private final Map<Feature, ShipFleet> fleets;
    private final ShipDestinations destinations;
    private final Predicate<Feature> isOn;

    ShipHangar(
            Messages messages, Map<Feature, ShipFleet> fleets, ShipDestinations destinations, Predicate<Feature> isOn) {
        this.messages = messages;
        this.fleets = fleets;
        this.destinations = destinations;
        this.isOn = isOn;
    }

    /** Whether any kind is switched on. */
    public boolean isEnabled() {
        return Arrays.stream(ShipKind.values()).map(ShipKind::feature).anyMatch(this.isOn);
    }

    /** The ship this player can fly to other worlds with; planes stay in theirs. On the thread of the player. */
    public Optional<Ship> flownBy(Player player) {
        return this.fleets.values().stream()
                .map(fleet -> fleet.drivenBy(player))
                .filter(Objects::nonNull)
                .filter(ship -> !ship.data().kind().isPlane())
                .findFirst();
    }

    /** The words for {@code /vehicle fly}. */
    public List<String> destinations() {
        return this.destinations.words();
    }

    /** Opens the hold of the ship the player sits in. */
    public void openHold(Player player) {
        Ship ship = shipOf(player);
        if (ship != null && ship.ability() instanceof CargoHold hold) hold.show(player);
        else this.messages.send(player, "vehicle.cargo.no-freighter");
    }

    private @Nullable Ship shipOf(Player player) {
        Entity seat = player.getVehicle();
        if (seat == null) return null;
        for (ShipFleet fleet : this.fleets.values()) {
            Ship ship = fleet.of(seat);
            if (ship != null) return ship;
        }
        return null;
    }
}
