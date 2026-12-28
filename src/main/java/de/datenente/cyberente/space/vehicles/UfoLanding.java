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
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.IntBinaryOperator;
import java.util.function.Predicate;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Entity;
import org.bukkit.util.BoundingBox;

/**
 * Finds the place where a UFO comes down: level ground without another UFO. Nothing is built or removed for it; if no
 * place is good, the UFO lands on top of whatever is at the first one.
 */
public final class UfoLanding {

    /** Half the width of the ground a UFO needs. */
    static final int HALF_WIDTH = 2;

    /** Higher above or below the wanted ground than this it is a roof, a tree or a hole. */
    static final int MAX_STEP = 3;

    /** Two UFOs stand at least this far apart. */
    static final double UFO_DISTANCE = 5;

    /** Free blocks above the ground a vehicle needs. */
    private static final int ROOM_HEIGHT = 3;

    private static final int[] RINGS = {8, 16, 24};

    private final TaskScheduler scheduler;
    private final Predicate<Entity> isUfo;

    /** @param isUfo whether an entity is the root of a UFO */
    UfoLanding(TaskScheduler scheduler, Predicate<Entity> isUfo) {
        this.scheduler = scheduler;
        this.isUfo = isUfo;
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

    /** Loads the chunks and hands over the best of the places, on the region of the first one. */
    void find(List<Location> spots, Consumer<Location> found) {
        Location first = spots.getFirst();
        withChunks(
                spots,
                () -> found.accept(spots.stream()
                        .filter(Bukkit::isOwnedByCurrentRegion)
                        .filter(this::isFree)
                        .findFirst()
                        .orElse(first)
                        .clone()));
    }

    /**
     * Like {@link #find}, but for somebody who does not come from above: hands over a place on the ground, also below a
     * roof. Empty if there is no ground, not even at the spawn.
     *
     * @param spawn taken if none of the places is free
     */
    void findGround(List<Location> spots, Location spawn, Consumer<Optional<Location>> found) {
        List<Location> all = new ArrayList<>(List.of(spawn));
        all.addAll(spots);
        withChunks(
                all,
                () -> found.accept(spots.stream()
                        .filter(Bukkit::isOwnedByCurrentRegion)
                        .flatMap(spot -> ground(spot).stream())
                        .findFirst()
                        .or(() -> Optional.of(spawn.clone()).filter(UfoLanding::hasGround))));
    }

    /** Runs the task on the region of the first place, when the chunks around all of them are loaded. */
    private void withChunks(List<Location> spots, Runnable task) {
        Location first = spots.getFirst();
        World world = first.getWorld();
        int margin = HALF_WIDTH + 1;
        int minX = spots.stream().mapToInt(Location::getBlockX).min().orElseThrow() - margin;
        int maxX = spots.stream().mapToInt(Location::getBlockX).max().orElseThrow() + margin;
        int minZ = spots.stream().mapToInt(Location::getBlockZ).min().orElseThrow() - margin;
        int maxZ = spots.stream().mapToInt(Location::getBlockZ).max().orElseThrow() + margin;
        this.scheduler.runAt(
                first,
                () -> world.getChunksAtAsync(
                        minX >> 4, minZ >> 4, maxX >> 4, maxZ >> 4, true, () -> this.scheduler.runAt(first, task)));
    }

    private boolean isFree(Location spot) {
        World world = spot.getWorld();
        if (!isLevel(world::getHighestBlockYAt, spot.getBlockX(), spot.getBlockZ(), spot.getBlockY())) return false;
        return !world.getHighestBlockAt(spot).isLiquid() && isApart(spot);
    }

    private Optional<Location> ground(Location spot) {
        if (isFree(spot)) {
            Location ground = spot.clone();
            ground.setY(spot.getWorld().getHighestBlockYAt(spot) + 1.0);
            return Optional.of(ground);
        }
        return isRoom(spot) && isApart(spot) ? Optional.of(spot.clone()) : Optional.empty();
    }

    /** Whether there is an even floor below a roof. */
    private static boolean isRoom(Location spot) {
        for (int dx = -HALF_WIDTH; dx <= HALF_WIDTH; dx++) {
            for (int dz = -HALF_WIDTH; dz <= HALF_WIDTH; dz++) {
                Block feet = spot.clone().add(dx, 0, dz).getBlock();
                if (!feet.getRelative(BlockFace.DOWN).isSolid()) return false;
                for (int up = 0; up < ROOM_HEIGHT; up++) {
                    Block block = feet.getRelative(0, up, 0);
                    if (!block.isPassable() || block.isLiquid()) return false;
                }
            }
        }
        return true;
    }

    static boolean hasGround(Location place) {
        World world = place.getWorld();
        return world.getHighestBlockYAt(place) >= world.getMinHeight();
    }

    /** Whether no other vehicle of this kind stands there or is on its way down. */
    private boolean isApart(Location spot) {
        World world = spot.getWorld();
        BoundingBox column = new BoundingBox(
                spot.getX() - UFO_DISTANCE,
                world.getMinHeight(),
                spot.getZ() - UFO_DISTANCE,
                spot.getX() + UFO_DISTANCE,
                world.getMaxHeight() + 2.0 * UfoTrip.LEAVE_ABOVE_TOP,
                spot.getZ() + UFO_DISTANCE);
        return world.getNearbyEntities(column, this.isUfo).isEmpty();
    }

    /**
     * @param highest the highest block of a column
     * @param y where one would stand
     */
    static boolean isLevel(IntBinaryOperator highest, int x, int z, int y) {
        int lowest = Integer.MAX_VALUE;
        int top = Integer.MIN_VALUE;
        for (int dx = -HALF_WIDTH; dx <= HALF_WIDTH; dx++) {
            for (int dz = -HALF_WIDTH; dz <= HALF_WIDTH; dz++) {
                int ground = highest.applyAsInt(x + dx, z + dz) + 1;
                lowest = Math.min(lowest, ground);
                top = Math.max(top, ground);
            }
        }
        return top - lowest <= 1 && Math.abs(top - y) <= MAX_STEP;
    }
}
