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

import de.datenente.cyberente.space.vehicles.car.CarBody;
import de.datenente.cyberente.space.vehicles.owners.Owners;
import de.datenente.cyberente.space.vehicles.ship.Ship;
import de.datenente.cyberente.space.vehicles.ship.ShipFleet;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.stream.Stream;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;

/**
 * The freighters and cargo planes for the rest of the plugin: where one stands and which one it is. What is too heavy for the hold belongs to
 * whoever put it there, by the {@link Freighter#id}.
 */
public final class Freighters {

    /** Behind the middle of the ship: there the hold opens (blocks). */
    public static final float STERN = -4.5f;

    /**
     * One that has landed.
     *
     * @param id of its root: stays the same on trips to other worlds and over restarts, not when the ship is packed
     * @param cargo what the cargo in it is saved with: stays the same when the ship is packed with boxes in it
     * @param stern the ground behind it; the yaw points forward
     */
    public record Freighter(UUID id, UUID cargo, Location stern) {}

    private final List<ShipFleet> fleets;
    private final Owners owners;

    public Freighters(Collection<ShipFleet> fleets, Owners owners) {
        this.fleets = List.copyOf(fleets);
        this.owners = owners;
    }

    /** One whose hold is this close, no matter whose. On the region of the place. */
    public Optional<Freighter> near(Location place, double distance) {
        return near(place, distance, ship -> true);
    }

    /** The same, but one of these players or their party may load it. */
    public Optional<Freighter> near(Location place, double distance, Collection<Player> loaders) {
        return near(place, distance, ship -> loaders.stream().anyMatch(loader -> this.owners.mayUse(loader, ship)));
    }

    private Optional<Freighter> near(Location place, double distance, Predicate<Ship> wanted) {
        double around = distance - STERN;
        return place.getWorld().getNearbyEntities(place, around, around, around).stream()
                .flatMap(this::standing)
                .distinct()
                .filter(ship -> freighter(ship).stern().distanceSquared(place) <= distance * distance)
                .filter(wanted)
                .map(Freighters::freighter)
                .findFirst();
    }

    /** The one this entity belongs to. On its region. */
    public Optional<Freighter> of(Entity entity) {
        return standing(entity).map(Freighters::freighter).findFirst();
    }

    private Stream<Ship> standing(Entity entity) {
        return this.fleets.stream()
                .map(fleet -> fleet.of(entity))
                .filter(Objects::nonNull)
                .filter(ship -> ship.data().kind().takesHeavyFreight() && ship.isStanding());
    }

    private static Freighter freighter(Ship ship) {
        Location place = ship.place();
        return new Freighter(
                ship.root().getUniqueId(), ship.cargoId(), place.add(CarBody.offset(place.getYaw(), 0f, STERN)));
    }
}
