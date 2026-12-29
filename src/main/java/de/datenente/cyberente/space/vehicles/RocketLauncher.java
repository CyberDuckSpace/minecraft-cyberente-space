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

import de.datenente.cyberente.space.combat.RocketItem;
import de.datenente.cyberente.space.combat.Rockets;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

/** Shoots rockets to where the driver looks, in turns from both sides of the vehicle. */
final class RocketLauncher {
    /** Two seconds. */
    static final int RELOAD_TICKS = 40;

    /** Below the wings of the fighter. */
    static final Vector WINGS = new Vector(1.5, 0.5, 0.6);

    /** The same for the combat plane. */
    static final Vector PLANE_WINGS = new Vector(1.7, 0.5, 0);

    /** After a shot that did not start. */
    static final int REFUSED_TICKS = 10;

    /** Not more often than this the pilot reads why. */
    static final int TELL_PAUSE = 100;

    private final ArmedVehicle vehicle;
    private final GunSight sight;
    private final Rockets rockets;
    private final Vector rail;
    private int ready;
    private int side = 1;
    private int lastTold = -TELL_PAUSE;

    /** @param rail where the rockets hang: x to both sides, y, z */
    RocketLauncher(ArmedVehicle vehicle, GunSight sight, Vector rail) {
        this.vehicle = vehicle;
        this.rail = rail;
        this.sight = sight;
        this.rockets = vehicle.guns().rockets();
    }

    VehicleTool tool() {
        return VehicleTool.of(VehicleAction.ROCKET, this::count, this::fire).when(this.rockets::isEnabled);
    }

    private int count() {
        Player pilot = this.vehicle.driver();
        return pilot == null ? 0 : RocketItem.count(pilot);
    }

    /** A held key comes again and again: also a refusal waits, but not as long. */
    private void fire(Player pilot) {
        if (this.vehicle.ticks() < this.ready) return;
        this.ready = this.vehicle.ticks() + RELOAD_TICKS;
        switch (this.rockets.launch(
                pilot, rail(), this.sight.look(pilot, Rockets.RANGE).end(), this.vehicle.riders())) {
            case STARTED -> this.side = -this.side;
            case NO_AMMUNITION -> refuse(pilot, "rocket.no-ammunition");
            case PROTECTED -> refuse(pilot, "rocket.protected");
            case BLOCKED -> refuse(pilot, "rocket.blocked");
        }
    }

    private void refuse(Player pilot, String key) {
        int tick = this.vehicle.ticks();
        this.ready = tick + REFUSED_TICKS;
        EmptyShot.show(pilot, this.vehicle.guns().scheduler());
        if (tick - this.lastTold < TELL_PAUSE) return;
        this.lastTold = tick;
        this.vehicle.guns().messages().send(pilot, key);
    }

    private Location rail() {
        Location place = this.vehicle.place();
        return place.add(CarBody.offset(
                        place.getYaw(), (float) (this.side * this.rail.getX()), (float) this.rail.getZ()))
                .add(0, this.rail.getY(), 0);
    }
}
