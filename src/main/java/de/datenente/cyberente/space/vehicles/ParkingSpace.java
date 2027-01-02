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

import de.datenente.cyberente.space.vehicles.model.VehicleShape;
import de.datenente.cyberente.space.vehicles.model.VehicleShape.Footprint;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import org.bukkit.Bukkit;
import org.bukkit.FluidCollisionMode;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Marker;
import org.bukkit.util.Vector;

/**
 * Keeps vehicles of all kinds from standing inside each other: whoever places one where another stands gets the next
 * free place beside it. On the region of the place.
 */
public final class ParkingSpace {

    /** How far a vehicle evades (blocks). */
    static final int MAX_DISTANCE = 10;

    /** No vehicle reaches farther from its root than this. */
    private static final double MAX_REACH = 6;

    /** Up and down a step, no farther. */
    private static final int[] STEPS = {0, 1, -1};

    /** Places around the clicked one, the nearest first. */
    private static final List<Offset> OFFSETS = offsets();

    private record Offset(int x, int z) {

        private int distanceSquared() {
            return this.x * this.x + this.z * this.z;
        }
    }

    private final Function<Marker, Optional<VehicleShape>> shapes;

    /** @param shapes the shape of the vehicle an entity is the root of; empty for others and for kinds that are off */
    ParkingSpace(Function<Marker, Optional<VehicleShape>> shapes) {
        this.shapes = shapes;
    }

    private static List<Offset> offsets() {
        List<Offset> offsets = new ArrayList<>();
        for (int x = -MAX_DISTANCE; x <= MAX_DISTANCE; x++) {
            for (int z = -MAX_DISTANCE; z <= MAX_DISTANCE; z++) {
                Offset offset = new Offset(x, z);
                int distance = offset.distanceSquared();
                if (distance > 0 && distance <= MAX_DISTANCE * MAX_DISTANCE) offsets.add(offset);
            }
        }
        offsets.sort(Comparator.comparingInt(Offset::distanceSquared));
        return List.copyOf(offsets);
    }

    /** Whether this is what is saved of a vehicle, whatever its kind. */
    boolean isVehicle(Entity entity) {
        return entity instanceof Marker root && this.shapes.apply(root).isPresent();
    }

    /**
     * The block itself if no vehicle is in the way there, else the nearest free one: level ground, or water if the
     * wanted place is in water, and never behind a wall.
     *
     * @param wanted where the root would go
     */
    Optional<Block> near(Block wanted, float yaw, VehicleShape shape) {
        List<Footprint> others = others(wanted);
        if (isFree(footprint(wanted, yaw, shape), others)) return Optional.of(wanted);
        for (Offset offset : OFFSETS) {
            for (int step : STEPS) {
                Block spot = wanted.getRelative(offset.x(), step, offset.z());
                Footprint footprint = footprint(spot, yaw, shape);
                if (isFree(footprint, others) && isGround(spot, footprint, wanted.isLiquid()) && sees(wanted, spot)) {
                    return Optional.of(spot);
                }
            }
        }
        return Optional.empty();
    }

    private static Footprint footprint(Block spot, float yaw, VehicleShape shape) {
        return shape.at(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, yaw);
    }

    private static boolean isFree(Footprint footprint, List<Footprint> others) {
        return others.stream().noneMatch(footprint::overlaps);
    }

    private List<Footprint> others(Block wanted) {
        double radius = MAX_DISTANCE + 2 * MAX_REACH;
        List<Footprint> others = new ArrayList<>();
        Location middle = wanted.getLocation().add(0.5, 0, 0.5);
        for (Entity entity : wanted.getWorld().getNearbyEntities(middle, radius, radius, radius)) {
            if (!(entity instanceof Marker root) || !Bukkit.isOwnedByCurrentRegion(root)) continue;
            Location place = root.getLocation();
            this.shapes
                    .apply(root)
                    .map(shape -> shape.at(place.getX(), place.getY(), place.getZ(), place.getYaw()))
                    .ifPresent(others::add);
        }
        return others;
    }

    /** Whether the whole vehicle has a floor, or water, and room above it. */
    private static boolean isGround(Block spot, Footprint footprint, boolean inWater) {
        int reach = (int) Math.ceil(footprint.reach());
        for (int dx = -reach; dx <= reach; dx++) {
            for (int dz = -reach; dz <= reach; dz++) {
                boolean isBelow = footprint.covers(footprint.x() + dx, footprint.z() + dz);
                if (isBelow && !isGround(spot, dx, dz, footprint.shape().height(), inWater)) return false;
            }
        }
        return true;
    }

    private static boolean isGround(Block spot, int dx, int dz, double height, boolean inWater) {
        World world = spot.getWorld();
        int x = spot.getX() + dx;
        int z = spot.getZ() + dz;
        if (!world.isChunkLoaded(x >> 4, z >> 4) || !Bukkit.isOwnedByCurrentRegion(world, x >> 4, z >> 4)) return false;
        Block feet = spot.getRelative(dx, 0, dz);
        if (feet.isLiquid() != inWater) return false;
        if (!inWater && !feet.getRelative(0, -1, 0).isSolid()) return false;
        for (int up = 0; up < height; up++) {
            if (!feet.getRelative(0, up, 0).isPassable()) return false;
        }
        return true;
    }

    /** Whether no wall is between two places, a block above the ground. */
    private static boolean sees(Block from, Block to) {
        Location start = from.getLocation().add(0.5, 1.5, 0.5);
        Vector way = to.getLocation().add(0.5, 1.5, 0.5).subtract(start).toVector();
        return from.getWorld().rayTraceBlocks(start, way, way.length(), FluidCollisionMode.NEVER, true) == null;
    }
}
