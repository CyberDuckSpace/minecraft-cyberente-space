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

import de.datenente.cyberente.space.vehicles.ship.flight.ShipTrip;
import org.bukkit.FluidCollisionMode;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Pig;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;

/** What is below and above a {@link Ship}. On its region. */
final class ShipGround {

    private static final Vector DOWN = new Vector(0, -1, 0);

    private final Pig seat;

    /** From the feet of the seat to the top of the ship. */
    private final double height;

    ShipGround(Pig seat, double height) {
        this.seat = seat;
        this.height = height;
    }

    /** Where the ship is. */
    Location place() {
        return this.seat.getLocation();
    }

    /** Whether there is nothing below, only the void. */
    boolean isOverVoid() {
        Location location = this.seat.getLocation();
        World world = location.getWorld();
        return world.getHighestBlockYAt(location.getBlockX(), location.getBlockZ()) < world.getMinHeight();
    }

    /** Whether the ship touches the ground or water. */
    boolean isStanding() {
        return this.seat.isOnGround() || gap() <= 0;
    }

    /** Whether it is so low that it need not sink any further. */
    boolean isLanded() {
        return this.seat.isOnGround() || gap() <= ShipTrip.LANDED_GAP;
    }

    /** Blocks between the ship and the ground below it. */
    double gap() {
        Location location = this.seat.getLocation();
        World world = location.getWorld();
        double open = location.getY() - (world.getHighestBlockYAt(location.getBlockX(), location.getBlockZ()) + 1);
        if (open >= 0) return open;
        // Below a roof, in a cave or under a tree: look for the floor
        double depth = location.getY() - world.getMinHeight();
        if (depth <= 0) return 0;
        RayTraceResult floor = world.rayTraceBlocks(location, DOWN, depth, FluidCollisionMode.ALWAYS, true);
        return floor == null ? depth : location.getY() - floor.getHitPosition().getY();
    }

    /** Whether there is room for the top, this far further up. */
    boolean freeAbove(double climb) {
        return this.seat.getLocation().add(0, this.height + climb, 0).getBlock().isPassable();
    }

    /** Whether the ship is above the sky, where it leaves the world. */
    boolean isAboveSky() {
        return this.seat.getLocation().getY() >= this.seat.getWorld().getMaxHeight() + ShipTrip.LEAVE_ABOVE_TOP;
    }

    boolean isAtBottom() {
        Location place = this.seat.getLocation();
        return place.getY() <= place.getWorld().getMinHeight();
    }
}
