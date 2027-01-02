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

import org.bukkit.Fluid;
import org.bukkit.Location;
import org.bukkit.World;
import org.jspecify.annotations.Nullable;

/** Keeps a boat at the surface of the water. */
final class BoatFloat {

    /** How deep the hull is in the water (blocks). */
    static final double DRAFT = 0.3;

    /** The part of the way to the right height that a boat goes in one tick. */
    static final double SPRING = 0.3;

    static final double MAX_RISE = 0.25;
    static final double MAX_SINK = 0.3;

    /** So far below the surface a boat still finds it (blocks). */
    private static final int MAX_DEPTH = 8;

    private BoatFloat() {}

    /**
     * On the region of the boat.
     *
     * @param hull the lowest point of the boat
     * @return the height of the water surface above or around it, null if there is no water
     */
    static @Nullable Double surface(Location hull) {
        World world = hull.getWorld();
        int x = hull.getBlockX();
        int z = hull.getBlockZ();
        // A little lower, or a boat that bobs up a bit has lost its water
        int bottom = (int) Math.floor(hull.getY() - DRAFT);
        Double surface = null;
        for (int y = bottom; y <= bottom + MAX_DEPTH; y++) {
            Location block = new Location(world, x, y, z);
            Fluid fluid = world.getFluidData(block).getFluidType();
            if (fluid != Fluid.WATER && fluid != Fluid.FLOWING_WATER) {
                if (surface != null || y > hull.getY()) break;
                continue;
            }
            surface = y + (double) world.getFluidData(block).computeHeight(block);
        }
        return surface;
    }

    /** The speed up or down (blocks per tick) that brings the hull to its place in the water. */
    static double rise(double surface, double hull) {
        return Math.clamp((surface - DRAFT - hull) * SPRING, -MAX_SINK, MAX_RISE);
    }
}
