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
package de.datenente.cyberente.space.vehicles.ship;

import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.vehicles.ship.LandingQueue.Berth;
import de.datenente.cyberente.space.vehicles.ship.LandingQueue.Choice;
import de.datenente.cyberente.space.vehicles.ship.flight.ShipTrip;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.IntBinaryOperator;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.jspecify.annotations.Nullable;

/**
 * Finds the place where a spaceship comes down: level ground, if possible without another ship. Nothing is built
 * or removed for it.
 */
public final class ShipLanding {

    /** Higher above or below the wanted ground than this it is a roof, a tree or a hole. */
    static final int MAX_STEP = 3;

    private static final int[] RINGS = {8, 16, 24};

    private final TaskScheduler scheduler;
    private final ShipTraffic traffic;
    private final LandingQueue queue;

    ShipLanding(TaskScheduler scheduler, ShipTraffic traffic, LandingQueue queue) {
        this.scheduler = scheduler;
        this.traffic = traffic;
        this.queue = queue;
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
     * Loads the chunks and reserves the best of the places, on the region of the first one. If all are in use, the ship
     * waits above one of them.
     *
     * @param ground half the width of the ground the ship needs
     */
    void reserve(UUID ship, List<Location> spots, int ground, Consumer<Berth> found) {
        look(ship, spots, ground, choices -> {
            // Nowhere is it level: on top of whatever is at the first one
            List<Choice> possible = choices.isEmpty() ? List.of(new Choice(spots.getFirst(), true)) : choices;
            found.accept(this.queue.reserve(ship, possible));
        });
    }

    /** Like {@link #reserve}, but only free ground; null if there is none. */
    void reserveFree(UUID ship, List<Location> spots, int ground, Consumer<@Nullable Berth> found) {
        look(
                ship,
                spots,
                ground,
                choices -> found.accept(this.queue.reserveFree(ship, choices).orElse(null)));
    }

    /** Like {@link #reserveFree}, but only looks and takes nothing. */
    void findFree(UUID ship, List<Location> spots, int ground, Consumer<@Nullable Location> found) {
        look(
                ship,
                spots,
                ground,
                choices ->
                        found.accept(this.queue.free(choices).map(Choice::place).orElse(null)));
    }

    /** Finds the level places among these. */
    private void look(UUID ship, List<Location> spots, int ground, Consumer<List<Choice>> found) {
        double sky = spots.getFirst().getWorld().getMaxHeight() + 2.0 * ShipTrip.LEAVE_ABOVE_TOP;
        withChunks(
                this.scheduler,
                spots,
                ground + 1,
                () -> found.accept(spots.stream()
                        .filter(Bukkit::isOwnedByCurrentRegion)
                        .filter(spot -> isGround(spot, ground))
                        .map(spot -> new Choice(
                                spot.clone(),
                                this.traffic.below(spot, sky, ground, ship).isEmpty()))
                        .toList()));
    }

    /** Runs the task on the region of the first place, when the chunks around all of them are loaded. */
    public static void withChunks(TaskScheduler scheduler, List<Location> spots, int margin, Runnable task) {
        Location first = spots.getFirst();
        World world = first.getWorld();
        int minX = spots.stream().mapToInt(Location::getBlockX).min().orElseThrow() - margin;
        int maxX = spots.stream().mapToInt(Location::getBlockX).max().orElseThrow() + margin;
        int minZ = spots.stream().mapToInt(Location::getBlockZ).min().orElseThrow() - margin;
        int maxZ = spots.stream().mapToInt(Location::getBlockZ).max().orElseThrow() + margin;
        scheduler.runAt(
                first,
                () -> world.getChunksAtAsync(
                        minX >> 4, minZ >> 4, maxX >> 4, maxZ >> 4, true, () -> scheduler.runAt(first, task)));
    }

    public static boolean isGround(Location spot, int ground) {
        World world = spot.getWorld();
        return isLevel(world::getHighestBlockYAt, spot.getBlockX(), spot.getBlockZ(), spot.getBlockY(), ground)
                && !world.getHighestBlockAt(spot).isLiquid();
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
