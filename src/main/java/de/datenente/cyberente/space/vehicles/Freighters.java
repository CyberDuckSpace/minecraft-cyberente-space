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

import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import org.bukkit.Location;
import org.bukkit.entity.Entity;

/**
 * The freighters for the rest of the plugin: where one stands and which one it is. What is too heavy for the hold belongs to
 * whoever put it there, by the {@link Freighter#id}.
 */
public final class Freighters {

    /** Behind the middle of the ship: there the hold opens (blocks). */
    private static final float STERN = -4.5f;

    /**
     * One that has landed.
     *
     * @param id of its root: stays the same on trips to other worlds and over restarts, not when the ship is packed
     * @param stern the ground behind it; the yaw points forward
     */
    public record Freighter(UUID id, Location stern) {}

    private final List<ShipFleet> fleets;

    Freighters(Collection<ShipFleet> fleets) {
        this.fleets = List.copyOf(fleets);
    }

    /** One whose hold is this close. On the region of the place. */
    public Optional<Freighter> near(Location place, double distance) {
        double around = distance - STERN;
        return place.getWorld().getNearbyEntities(place, around, around, around).stream()
                .flatMap(entity -> of(entity).stream())
                .filter(freighter -> freighter.stern().distanceSquared(place) <= distance * distance)
                .findFirst();
    }

    /** The one this entity belongs to. On its region. */
    public Optional<Freighter> of(Entity entity) {
        return this.fleets.stream()
                .map(fleet -> fleet.of(entity))
                .filter(Objects::nonNull)
                .filter(ship -> ship.data().kind() == ShipKind.FREIGHTER && ship.isStanding())
                .map(Freighters::freighter)
                .findFirst();
    }

    private static Freighter freighter(Ship ship) {
        Location place = ship.place();
        return new Freighter(ship.root().getUniqueId(), place.add(CarBody.offset(place.getYaw(), 0f, STERN)));
    }
}
