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

import de.datenente.cyberente.space.mars.MarsGround;
import de.datenente.cyberente.space.moon.terrain.MoonGround;
import java.util.function.Predicate;
import org.bukkit.Material;

/**
 * Levels the ground: flat below a building, then a 45 degree slope to the natural height.
 *
 * @param area the flat ground, for most buildings a circle
 * @param transition width of the slope around it
 * @param natural what the ground is made of; anything else was built by players
 * @param fill the material that fills holes
 * @param open what is no ground: air, and in some landscapes also trees and water
 */
public record Terrain(Area area, int transition, Predicate<Material> natural, Material fill, Predicate<Material> open) {

    /** Nothing but air and a little snow lies on the ground. */
    public Terrain(Area area, int transition, Predicate<Material> natural, Material fill) {
        this(area, transition, natural, fill, type -> isAir(type) || type == Material.SNOW);
    }

    public static Terrain moon(int radius, int transition) {
        return moon(Area.circle(radius), transition);
    }

    public static Terrain moon(Area area, int transition) {
        return new Terrain(area, transition, MoonGround::isNatural, Material.END_STONE);
    }

    public static Terrain mars(int radius, int transition) {
        return mars(Area.circle(radius), transition);
    }

    public static Terrain mars(Area area, int transition) {
        return new Terrain(area, transition, MarsGround::isNatural, Material.RED_SANDSTONE);
    }

    /** Distance from the center up to which blocks change. */
    public int reach() {
        return this.area.reach() + this.transition;
    }

    boolean isAffected(int dx, int dz) {
        return this.area.distance(dx, dz) <= this.transition;
    }

    boolean isFlat(int dx, int dz) {
        return this.area.distance(dx, dz) <= 0;
    }

    /**
     * The new height of the ground in this column.
     *
     * @param ground height of the natural ground (highest solid block)
     * @param floor height of the floor
     */
    int height(int dx, int dz, int ground, int floor) {
        if (isFlat(dx, dz)) return floor;
        int slope = (int) Math.ceil(this.area.distance(dx, dz));
        return Math.clamp(ground, floor - slope, floor + slope);
    }

    /** Like {@link Material#isAir}, for the many blocks of a survey. */
    public static boolean isAir(Material type) {
        return type == Material.AIR || type == Material.CAVE_AIR || type == Material.VOID_AIR;
    }
}
