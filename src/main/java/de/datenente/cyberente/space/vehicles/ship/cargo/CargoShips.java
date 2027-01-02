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
package de.datenente.cyberente.space.vehicles.ship.cargo;

import de.datenente.cyberente.space.vehicles.owners.Owners;
import de.datenente.cyberente.space.vehicles.ship.Ship;
import de.datenente.cyberente.space.vehicles.ship.ShipCargo;
import de.datenente.cyberente.space.vehicles.ship.ShipFleet;
import de.datenente.cyberente.space.vehicles.ship.ShipItems;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.stream.Stream;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.Nullable;

/** The ships for the {@link ShipCargo}: which one is where, and who may load it. */
public final class CargoShips {

    /** Every part of a ship is this close to its middle (blocks). */
    private static final double SIZE = 6;

    private final List<ShipFleet> fleets;
    private final Owners owners;

    public CargoShips(Collection<ShipFleet> fleets, Owners owners) {
        this.fleets = List.copyOf(fleets);
        this.owners = owners;
    }

    /** One that has landed with its opening at the back this close, and that one of these players may load. */
    public Optional<Ship> openAt(Location place, double distance, Collection<Player> loaders) {
        return around(place, distance + SIZE)
                .filter(Ship::isStanding)
                .filter(ship -> isAt(ship.stern(), place, distance))
                .filter(ship -> loaders.stream().anyMatch(loader -> mayUse(loader, ship)))
                .findFirst();
    }

    private static boolean isAt(@Nullable Location stern, Location place, double distance) {
        return stern != null && stern.distanceSquared(place) <= distance * distance;
    }

    /** @param cargo see {@link Ship#cargoId}. On the region of the place */
    public boolean isNear(UUID cargo, Location place, double distance) {
        return around(place, distance).anyMatch(ship -> ship.cargoId().equals(cargo));
    }

    private Stream<Ship> around(Location place, double distance) {
        Predicate<Ship> isThere = ship -> !ship.isRemoved();
        return place.getWorld().getNearbyEntities(place, distance, distance, distance).stream()
                .flatMap(entity -> this.fleets.stream().map(fleet -> fleet.of(entity)))
                .filter(Objects::nonNull)
                .filter(isThere)
                .distinct();
    }

    public boolean mayUse(Player player, Ship ship) {
        return this.owners.mayUse(player, ship);
    }

    /** Tells the player whose it is. */
    public void refuse(Player player, Ship ship) {
        this.owners.refuse(player, ship);
    }

    /** Whether something is in this packed ship. */
    public static boolean isLoaded(@Nullable ItemStack item) {
        return ShipItems.isLoaded(item);
    }
}
