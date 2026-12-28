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

import de.datenente.cyberente.scheduler.TaskScheduler;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.IntBinaryOperator;
import java.util.function.Predicate;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.util.BoundingBox;

/**
 * Finds the place where a spaceship comes down: level ground without another ship. Nothing is built or removed for it; if
 * no place is good, the ship lands on top of whatever is at the first one.
 */
public final class ShipLanding {

    /** Higher above or below the wanted ground than this it is a roof, a tree or a hole. */
    static final int MAX_STEP = 3;

    /** Two ships stand at least this far apart, whatever their kinds. */
    static final double SHIP_DISTANCE = 7;

    private static final int[] RINGS = {8, 16, 24};

    private final TaskScheduler scheduler;
    private final Predicate<Entity> isShip;

    /** @param isShip whether an entity is the root of a ship */
    ShipLanding(TaskScheduler scheduler, Predicate<Entity> isShip) {
        this.scheduler = scheduler;
        this.isShip = isShip;
    }

    /** The place itself, then places around it, the nearest first. */
    public static List<Location> around(Location center) {
        List<Location> spots = new ArrayList<>();
        Location middle = center.toBlockLocation().add(0.5, 0, 0.5);
        spots.add(middle);
        for (int ring : RINGS) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (dx != 0 || dz != 0) spots.add(middle.clone().add(dx * ring, 0, dz * ring));
                }
            }
        }
        return spots;
    }

    /**
     * Loads the chunks and hands over the best of the places, on the region of the first one.
     *
     * @param ground half the width of the ground the ship needs
     */
    void find(List<Location> spots, int ground, Consumer<Location> found) {
        Location first = spots.getFirst();
        World world = first.getWorld();
        int margin = ground + 1;
        int minX = spots.stream().mapToInt(Location::getBlockX).min().orElseThrow() - margin;
        int maxX = spots.stream().mapToInt(Location::getBlockX).max().orElseThrow() + margin;
        int minZ = spots.stream().mapToInt(Location::getBlockZ).min().orElseThrow() - margin;
        int maxZ = spots.stream().mapToInt(Location::getBlockZ).max().orElseThrow() + margin;
        Runnable choose = () -> found.accept(spots.stream()
                .filter(Bukkit::isOwnedByCurrentRegion)
                .filter(spot -> isFree(spot, ground))
                .findFirst()
                .orElse(first)
                .clone());
        this.scheduler.runAt(
                first,
                () -> world.getChunksAtAsync(
                        minX >> 4, minZ >> 4, maxX >> 4, maxZ >> 4, true, () -> this.scheduler.runAt(first, choose)));
    }

    private boolean isFree(Location spot, int ground) {
        World world = spot.getWorld();
        if (!isLevel(world::getHighestBlockYAt, spot.getBlockX(), spot.getBlockZ(), spot.getBlockY(), ground))
            return false;
        if (world.getHighestBlockAt(spot).isLiquid()) return false;
        BoundingBox column = new BoundingBox(
                spot.getX() - SHIP_DISTANCE,
                world.getMinHeight(),
                spot.getZ() - SHIP_DISTANCE,
                spot.getX() + SHIP_DISTANCE,
                world.getMaxHeight() + 2.0 * ShipTrip.LEAVE_ABOVE_TOP,
                spot.getZ() + SHIP_DISTANCE);
        return world.getNearbyEntities(column, this.isShip).isEmpty();
    }

    /**
     * @param highest the highest block of a column
     * @param y where one would stand
     * @param half half the width of the ground that is needed
     */
    static boolean isLevel(IntBinaryOperator highest, int x, int z, int y, int half) {
        int lowest = Integer.MAX_VALUE;
        int top = Integer.MIN_VALUE;
        for (int dx = -half; dx <= half; dx++) {
            for (int dz = -half; dz <= half; dz++) {
                int ground = highest.applyAsInt(x + dx, z + dz) + 1;
                lowest = Math.min(lowest, ground);
                top = Math.max(top, ground);
            }
        }
        return top - lowest <= 1 && Math.abs(top - y) <= MAX_STEP;
    }
}
