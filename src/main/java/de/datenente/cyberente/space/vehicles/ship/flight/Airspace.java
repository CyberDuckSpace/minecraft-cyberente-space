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
package de.datenente.cyberente.space.vehicles.ship.flight;

import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.util.Vector;

/**
 * Where a plane may fly: it stops in front of the world border, and waits where the world is not loaded yet. Planes are fast
 * enough to get there before the server.
 */
public final class Airspace {

    /** From the middle of a plane to its nose, and a little more (blocks). */
    static final double NOSE = 5;

    /** It looks this many ticks ahead. */
    static final int AHEAD_TICKS = 10;

    /** What there is at a place, by its x and z. */
    public interface Ground {

        boolean isInsideBorder(double x, double z);

        boolean isLoaded(double x, double z);
    }

    public enum Way {
        FREE,
        BORDER,
        NOT_LOADED
    }

    private Airspace() {}

    public static Ground of(World world) {
        return new Ground() {
            @Override
            public boolean isInsideBorder(double x, double z) {
                return world.getWorldBorder().isInside(new Location(world, x, 0, z));
            }

            @Override
            public boolean isLoaded(double x, double z) {
                return world.isChunkLoaded((int) Math.floor(x) >> 4, (int) Math.floor(z) >> 4);
            }
        };
    }

    /**
     * @param velocity in blocks per tick; up and down is always free
     * @return what is in the way
     */
    public static Way ahead(Ground ground, double x, double z, Vector velocity) {
        double speed = Math.hypot(velocity.getX(), velocity.getZ());
        if (speed == 0) return Way.FREE;
        Vector way = velocity.clone().setY(0);
        // Everywhere the plane will be, then its nose
        Vector nose = way.clone().multiply(AHEAD_TICKS + NOSE / speed);
        // Whoever is outside already may come back
        if (!ground.isInsideBorder(x + nose.getX(), z + nose.getZ()) && ground.isInsideBorder(x, z)) return Way.BORDER;
        for (int tick = 1; tick <= AHEAD_TICKS; tick++) {
            if (!ground.isLoaded(x + way.getX() * tick, z + way.getZ() * tick)) return Way.NOT_LOADED;
        }
        if (!ground.isLoaded(x + nose.getX(), z + nose.getZ())) return Way.NOT_LOADED;
        return Way.FREE;
    }
}
