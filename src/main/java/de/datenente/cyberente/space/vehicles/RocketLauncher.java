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
import org.bukkit.FluidCollisionMode;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;

/** The second tool of the fighter: rockets from below its wings, to where the pilot looks. */
final class RocketLauncher {
    /** Two seconds. */
    static final int RELOAD_TICKS = 40;

    /** Where the rockets hang: x to both sides, y, z. */
    private static final Vector RAIL = new Vector(1.5, 0.5, 0.6);
    /** The rocket flies parallel to the view if nothing is there. */
    private static final double AIM_REACH = 60;

    private final Ship ship;
    private final Rockets rockets;
    private int ready;
    private int side = 1;

    RocketLauncher(Ship ship) {
        this.ship = ship;
        this.rockets = ship.services().rockets();
    }

    VehicleTool tool() {
        return VehicleTool.of(VehicleAction.ROCKET, this::count, this::fire).when(this.rockets::isEnabled);
    }

    private int count() {
        Player pilot = this.ship.driver();
        return pilot == null ? 0 : RocketItem.count(pilot);
    }

    /** A held key comes again and again: also a refusal waits. */
    private void fire(Player pilot) {
        if (this.ship.ticks() < this.ready) return;
        this.ready = this.ship.ticks() + RELOAD_TICKS;
        switch (this.rockets.launch(pilot, rail(), target(pilot), this.ship.riders())) {
            case STARTED -> this.side = -this.side;
            case NO_AMMUNITION -> refuse(pilot, "rocket.no-ammunition");
            case PROTECTED -> refuse(pilot, "rocket.protected");
            case BLOCKED -> refuse(pilot, "rocket.blocked");
        }
    }

    private void refuse(Player pilot, String key) {
        this.ship.services().messages().send(pilot, key);
    }

    private Location rail() {
        Location place = this.ship.place();
        return place.add(CarBody.offset(place.getYaw(), (float) (this.side * RAIL.getX()), (float) RAIL.getZ()))
                .add(0, RAIL.getY(), 0);
    }

    private Vector target(Player pilot) {
        Location eye = pilot.getEyeLocation();
        Vector direction = ShipLaser.aim(eye.getDirection(), this.ship.forward());
        double reach = ShipLaser.reach(eye, direction, AIM_REACH);
        RayTraceResult hit =
                reach < 1 ? null : eye.getWorld().rayTraceBlocks(eye, direction, reach, FluidCollisionMode.NEVER, true);
        return hit == null ? eye.toVector().add(direction.multiply(AIM_REACH)) : hit.getHitPosition();
    }
}
