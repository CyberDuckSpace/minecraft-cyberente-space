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
import de.datenente.cyberente.space.vehicles.ship.ShipLanding;
import de.datenente.cyberente.space.vehicles.ship.flight.ShipTrip;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Predicate;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Entity;
import org.bukkit.util.BoundingBox;

/**
 * Finds the place for a vehicle that fell out of its world. It does not come from above like a landing spaceship
 * ({@link ShipLanding}), so it may also stand below a roof.
 */
final class HomeGround {

    /** Half the width of the ground a vehicle needs. */
    private static final int HALF_WIDTH = 2;

    /** Free blocks above it. */
    private static final int ROOM_HEIGHT = 3;

    /** Two vehicles stand at least this far apart. */
    private static final double DISTANCE = 5;

    private final TaskScheduler scheduler;
    private final Predicate<Entity> isVehicle;

    /** @param isVehicle whether an entity is a vehicle of any kind */
    HomeGround(TaskScheduler scheduler, Predicate<Entity> isVehicle) {
        this.scheduler = scheduler;
        this.isVehicle = isVehicle;
    }

    /**
     * Hands over the best of the places, on the region of the spawn. Empty if there is no ground, not even at the spawn.
     *
     * @param spawn taken if none of the places is free
     */
    void find(List<Location> spots, Location spawn, Consumer<Optional<Location>> found) {
        List<Location> all = new ArrayList<>(List.of(spawn));
        all.addAll(spots);
        ShipLanding.withChunks(
                this.scheduler,
                all,
                HALF_WIDTH + 1,
                () -> found.accept(spots.stream()
                        .filter(Bukkit::isOwnedByCurrentRegion)
                        .flatMap(spot -> ground(spot).stream())
                        .findFirst()
                        .or(() -> Optional.of(spawn.clone()).filter(HomeGround::hasGround))));
    }

    private Optional<Location> ground(Location spot) {
        if (!isApart(spot)) return Optional.empty();
        Location ground = spot.clone();
        if (ShipLanding.isGround(spot, HALF_WIDTH)) {
            ground.setY(spot.getWorld().getHighestBlockYAt(spot) + 1.0);
            return Optional.of(ground);
        }
        return isRoom(spot) ? Optional.of(ground) : Optional.empty();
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

    /** Whether no other vehicle stands there or is on its way down. */
    private boolean isApart(Location spot) {
        World world = spot.getWorld();
        BoundingBox column = new BoundingBox(
                spot.getX() - DISTANCE,
                world.getMinHeight(),
                spot.getZ() - DISTANCE,
                spot.getX() + DISTANCE,
                world.getMaxHeight() + 2.0 * ShipTrip.LEAVE_ABOVE_TOP,
                spot.getZ() + DISTANCE);
        return world.getNearbyEntities(column, this.isVehicle).isEmpty();
    }
}
