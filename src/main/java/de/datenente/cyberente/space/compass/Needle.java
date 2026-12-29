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
package de.datenente.cyberente.space.compass;

import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.LodestoneTracker;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.Nullable;

/** Where the needle of a compass on board points: to the destination, or to where the vehicle goes. */
public final class Needle {

    /** So far away that the way there is the same for the next {@link #GRID} blocks. */
    static final int AHEAD = 100_000;

    /** The needle only gets a new place after this many blocks: each one is an item for the client. */
    static final int GRID = 1000;

    /** As many as a compass has pictures. */
    static final int STEPS = 32;

    private Needle() {}

    /** @param vehicle its place, with the yaw it goes to */
    public static Location target(Location vehicle, @Nullable Destination destination) {
        boolean isHere = destination != null
                && vehicle.getWorld().equals(destination.place().getWorld());
        return isHere ? destination.place() : ahead(vehicle);
    }

    private static Location ahead(Location vehicle) {
        double step = 360.0 / STEPS;
        double radians = Math.toRadians(Math.round(vehicle.getYaw() / step) * step);
        return new Location(
                vehicle.getWorld(),
                grid(vehicle.getX()) - Math.round(Math.sin(radians) * AHEAD),
                0,
                grid(vehicle.getZ()) + Math.round(Math.cos(radians) * AHEAD));
    }

    private static double grid(double value) {
        return (double) Math.round(value / GRID) * GRID;
    }

    /** Lets the needle of this item point there; the item has to look like a compass. */
    public static void point(ItemStack compass, Location target) {
        // There is no lodestone
        compass.setData(DataComponentTypes.LODESTONE_TRACKER, LodestoneTracker.lodestoneTracker(target, false));
    }

    /** For a button of a menu. */
    public static ItemStack item(Location target) {
        ItemStack compass = ItemStack.of(Material.COMPASS);
        point(compass, target);
        return compass;
    }
}
