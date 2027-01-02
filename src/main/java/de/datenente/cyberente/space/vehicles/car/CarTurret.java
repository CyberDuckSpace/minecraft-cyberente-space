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
package de.datenente.cyberente.space.vehicles.car;

import de.datenente.cyberente.space.vehicles.model.CarModel;
import de.datenente.cyberente.space.vehicles.model.TurretPose;
import de.datenente.cyberente.space.vehicles.weapons.ArmedVehicle;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;
import org.joml.Vector3f;

/** The turret of an armoured {@link Car}: it follows the view of the driver, and stays as it is without one. */
final class CarTurret {

    /** The rockets hang this far beside the cannon. */
    private static final double ROCKET_SIDE = 0.6;

    private final CarModel.Turret model;
    private TurretPose pose = TurretPose.REST;

    CarTurret(CarModel.Turret model) {
        this.model = model;
    }

    TurretPose pose() {
        return this.pose;
    }

    /** Once per tick. */
    void follow(Player driver, float carYaw) {
        this.pose = this.pose.towards(Car.wrap(driver.getYaw() - carYaw), driver.getPitch());
    }

    /** Where the cannon points in the world, length 1. */
    Vector direction(float carYaw) {
        Vector3f direction = this.pose.direction();
        return CarBody.offset(carYaw, direction.x, direction.z).setY(direction.y);
    }

    /** @param point on the cannon while it points forward, see {@link ArmedVehicle#mount} */
    Location mount(Location car, Vector point) {
        Vector3f moved = point.toVector3f();
        this.model.move(moved, CarModel.TurretPart.GUN, this.pose);
        return car.add(CarBody.offset(car.getYaw(), moved.x, moved.z)).add(0, moved.y, 0);
    }

    Vector muzzle() {
        return Vector.fromJOML(this.model.muzzle());
    }

    Vector rockets() {
        return muzzle().setX(ROCKET_SIDE);
    }
}
