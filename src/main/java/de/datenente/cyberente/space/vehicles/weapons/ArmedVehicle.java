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
package de.datenente.cyberente.space.vehicles.weapons;

import de.datenente.cyberente.space.vehicles.Vehicle;
import de.datenente.cyberente.space.vehicles.car.CarBody;
import org.bukkit.Location;
import org.bukkit.util.Vector;

/** A vehicle that shoots: with a {@link VehicleLaser}, a {@link RocketLauncher} or both. */
public interface ArmedVehicle extends Vehicle {

    /** The middle of the vehicle on its lowest level; the yaw is where its front points. */
    Location place();

    /** The direction of the front, length 1. */
    Vector forward();

    /**
     * Where the weapons point when the driver looks there, length 1. How far they turn is up to the vehicle; most only
     * shoot forwards.
     */
    default Vector aim(Vector view) {
        return GunSight.direction(view, forward());
    }

    /**
     * Where a point of the weapons is in the world.
     *
     * @param point while they point forward: x to the left, y above the ground, z to the front
     */
    default Location mount(Vector point) {
        Location place = place();
        return place.add(CarBody.offset(place.getYaw(), (float) point.getX(), (float) point.getZ()))
                .add(0, point.getY(), 0);
    }

    GunServices guns();
}
