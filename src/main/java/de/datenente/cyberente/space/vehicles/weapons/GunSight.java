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

import de.datenente.cyberente.space.combat.RegionRay;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;
import org.jspecify.annotations.Nullable;

/** What the driver of an armed vehicle aims at: where its weapons point, see {@link ArmedVehicle#aim}. */
public final class GunSight {
    /** Weapons that only shoot forwards aim this far away from the front of the vehicle (degrees). */
    static final double MAX_ANGLE = 60;

    /** Targets are found this far beside the middle of the ray, the pilot sits in a moving ship. */
    private static final double RAY_SIZE = 0.7;

    private final ArmedVehicle vehicle;

    /**
     * @param end where the ray stops
     * @param target who is there, if the hit rules allow it
     */
    record Aim(Vector end, @Nullable LivingEntity target) {}

    public GunSight(ArmedVehicle vehicle) {
        this.vehicle = vehicle;
    }

    /** @param reach how far the weapon shoots */
    Aim look(Player pilot, double reach) {
        Location eye = pilot.getEyeLocation();
        Vector direction = this.vehicle.aim(eye.getDirection());
        RegionRay ray = RegionRay.cast(eye, direction, reach, RAY_SIZE, target -> isTarget(pilot, target));
        return new Aim(ray.end().toVector(), ray.target());
    }

    /** Where the pilot looks, or straight on if that is not in front of the ship. */
    static Vector direction(Vector view, Vector forward) {
        return Math.toDegrees(view.angle(forward)) <= MAX_ANGLE ? view.clone() : forward.clone();
    }

    /** Nobody shoots at who sits in the same vehicle. */
    private boolean isTarget(Player pilot, Entity entity) {
        return this.vehicle.guns().hits().canHit(pilot, entity)
                && !this.vehicle.riders().contains(entity);
    }
}
