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

import java.util.function.Predicate;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.jspecify.annotations.Nullable;

/** Finds a place next to a car where a player can stand. Minecraft would put them into the middle of it. */
public final class CarExit {

    /** From the middle of the car to somebody next to it. */
    static final float SIDE_DISTANCE = 1.5f;

    /** From the bumper to somebody behind or in front of the car. */
    static final float END_DISTANCE = 0.6f;

    /** Level ground first, then a step up or down. */
    private static final int[] HEIGHTS = {0, 1, -1};

    private CarExit() {}

    /**
     * @param center the middle of the vehicle on the ground
     * @param places relative to the vehicle (x to the left, z to the front), the best first
     * @return the place (dry if there is one, or else in the water), or null if everything is blocked
     */
    public static @Nullable Location find(Location center, float yaw, float[][] places) {
        Location dry = find(center, yaw, places, CarExit::isFree);
        return dry != null ? dry : find(center, yaw, places, CarExit::isWaterSurface);
    }

    private static @Nullable Location find(Location center, float yaw, float[][] places, Predicate<Block> feet) {
        for (float[] place : places) {
            Location beside = center.clone().add(CarBody.offset(yaw, place[0], place[1]));
            for (int height : HEIGHTS) {
                Location spot = beside.clone().add(0, height, 0);
                if (Bukkit.isOwnedByCurrentRegion(spot) && feet.test(spot.getBlock())) return spot;
            }
        }
        return null;
    }

    /** Relative to the car (x to the left, z to the front): own side, other side, behind, in front. */
    static float[][] places(float length, boolean left) {
        float side = left ? SIDE_DISTANCE : -SIDE_DISTANCE;
        float end = length / 2 + END_DISTANCE;
        return new float[][] {{side, 0}, {-side, 0}, {0, -end}, {0, end}};
    }

    private static boolean isFree(Block feet) {
        Block head = feet.getRelative(BlockFace.UP);
        return feet.isPassable()
                && !feet.isLiquid()
                && head.isPassable()
                && !head.isLiquid()
                && !feet.getRelative(BlockFace.DOWN).isPassable();
    }

    /** Out on the water people swim next to the boat. */
    private static boolean isWaterSurface(Block feet) {
        Block head = feet.getRelative(BlockFace.UP);
        return feet.getType() == Material.WATER && head.isPassable() && !head.isLiquid();
    }
}
