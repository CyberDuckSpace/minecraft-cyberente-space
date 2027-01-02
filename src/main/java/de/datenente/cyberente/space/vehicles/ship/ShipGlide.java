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

import de.datenente.cyberente.space.vehicles.ship.flight.ShipFlight;
import org.bukkit.Location;
import org.bukkit.util.Vector;
import org.jspecify.annotations.Nullable;

/** Flies a {@link Ship} to the side until it is above a place, and over whatever is in its way. On the region of the ship. */
final class ShipGlide {

    /** Blocks per tick upwards at a wall. */
    static final double CLIMB = 0.3;

    /** Slower than this it has flown against something. */
    private static final double STUCK_SPEED = 0.05;

    private final Ship ship;
    private final ShipFlight flight;

    private @Nullable Location before;

    ShipGlide(Ship ship, ShipFlight flight) {
        this.ship = ship;
        this.flight = flight;
    }

    /**
     * One tick.
     *
     * @param speed blocks per tick to the side
     * @param climb blocks per tick upwards, as long as there is no wall
     * @return false if it is above the target
     */
    boolean fly(Location target, double speed, double climb) {
        Location place = this.ship.place();
        Vector way = target.toVector().subtract(place.toVector()).setY(0);
        double distance = way.length();
        if (distance < speed) {
            reset();
            return false;
        }
        boolean isStuck = this.before != null && this.before.distance(place) < STUCK_SPEED;
        this.before = place;
        this.flight.glide(way.multiply(speed / distance), isStuck ? CLIMB : climb);
        return true;
    }

    /** Somebody else has flown meanwhile. */
    void reset() {
        this.before = null;
    }
}
