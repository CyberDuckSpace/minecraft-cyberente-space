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
package de.datenente.cyberente.space.moon.station;

import de.datenente.cyberente.space.moon.terrain.MoonGround;
import de.datenente.cyberente.space.ores.PlanetOre;
import java.util.EnumSet;
import java.util.Set;
import java.util.function.Predicate;
import org.bukkit.Material;

/**
 * Levels the ground: flat below a building, then a 45 degree slope to the natural height.
 *
 * @param radius of the flat area
 * @param transition width of the slope around it
 * @param natural what the ground is made of; anything else was built by players
 * @param fill the material that fills holes
 */
record Terrain(int radius, int transition, Predicate<Material> natural, Material fill) {

    private static final Set<Material> MARS_GROUND = EnumSet.of(
            Material.AIR,
            Material.CAVE_AIR,
            Material.VOID_AIR,
            Material.RED_SANDSTONE,
            PlanetOre.MARS_ORE.material(),
            Material.BEDROCK);

    static Terrain moon(int radius, int transition) {
        return new Terrain(radius, transition, MoonGround::isNatural, Material.END_STONE);
    }

    static Terrain mars(int radius, int transition) {
        return new Terrain(radius, transition, MARS_GROUND::contains, Material.RED_SANDSTONE);
    }

    /** Distance from the center up to which blocks change. */
    int reach() {
        return this.radius + this.transition;
    }

    boolean isAffected(int dx, int dz) {
        return dx * dx + dz * dz <= reach() * reach();
    }

    boolean isFlat(int dx, int dz) {
        return dx * dx + dz * dz <= this.radius * this.radius;
    }

    /**
     * The new height of the ground in this column.
     *
     * @param ground height of the natural ground (highest solid block)
     * @param floor height of the floor
     */
    int height(int dx, int dz, int ground, int floor) {
        if (isFlat(dx, dz)) return floor;
        int slope = (int) Math.ceil(Math.sqrt(dx * dx + dz * dz)) - this.radius;
        return Math.clamp(ground, floor - slope, floor + slope);
    }
}
