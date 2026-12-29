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
package de.datenente.cyberente.space.combat;

import java.util.Optional;
import java.util.function.Predicate;
import org.bukkit.Bukkit;
import org.bukkit.FluidCollisionMode;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.util.BoundingBox;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;
import org.jspecify.annotations.Nullable;

/**
 * Looks along a line for the first block or creature. Folia only lets us look into our own region: there it ends.
 *
 * @param end where it stops
 * @param target null if it is a block or nothing
 */
public record RegionRay(Location end, @Nullable LivingEntity target) {

    /** It looks in pieces of this length: one long box around a slanting line would reach into places far beside it. */
    private static final double STEP = 4;

    /** The world looks for entities a little beside the place it is asked about. */
    private static final double MARGIN = 2;

    private static final int CHUNK = 16;

    /**
     * On the region of the start.
     *
     * @param size creatures are found this far beside the line
     * @param isTarget all others are in nobody's way
     */
    public static RegionRay cast(Location from, Vector way, double range, double size, Predicate<Entity> isTarget) {
        Hit hit = look(from, way, range, size, entity -> entity instanceof LivingEntity && isTarget.test(entity));
        return new RegionRay(
                hit.end().toLocation(from.getWorld()), hit.entity() instanceof LivingEntity target ? target : null);
    }

    /** The same for entities of all kinds, also those that are only there to be clicked. */
    public static Optional<Entity> find(
            Location from, Vector way, double range, double size, Predicate<Entity> isTarget) {
        return Optional.ofNullable(look(from, way, range, size, isTarget).entity());
    }

    /**
     * The first block somebody looks at.
     *
     * @param end where it stops
     * @param block null if there is none
     * @param face the side that is hit; null without a block
     */
    public record Aim(
            Location end, @Nullable Block block, @Nullable BlockFace face) {}

    /** On the region of the start. Creatures are in nobody's way. */
    public static Aim aim(Location from, Vector way, double range) {
        Hit hit = look(from, way, range, 0, entity -> false);
        return new Aim(hit.end().toLocation(from.getWorld()), hit.block(), hit.face());
    }

    private record Hit(
            Vector end,
            @Nullable Entity entity,
            @Nullable Block block,
            @Nullable BlockFace face) {}

    private static Hit look(Location from, Vector way, double range, double size, Predicate<Entity> isTarget) {
        World world = from.getWorld();
        Vector direction = way.clone().normalize();
        double reach = 0;
        while (reach < range) {
            double further = Math.min(reach + STEP, range);
            Vector start = along(from, direction, reach);
            BoundingBox piece = BoundingBox.of(start, along(from, direction, further));
            if (!isHere(world, piece.expand(size + MARGIN))) break;
            RayTraceResult hit = world.rayTrace(
                    start.toLocation(world),
                    direction,
                    further - reach,
                    FluidCollisionMode.NEVER,
                    true,
                    size,
                    isTarget);
            if (hit != null) {
                return new Hit(hit.getHitPosition(), hit.getHitEntity(), hit.getHitBlock(), hit.getHitBlockFace());
            }
            reach = further;
        }
        return new Hit(along(from, direction, reach), null, null, null);
    }

    private static Vector along(Location from, Vector direction, double distance) {
        return from.toVector().add(direction.clone().multiply(distance));
    }

    /** Whether all of it is loaded and in the region of this thread. It must not be larger than a chunk. */
    public static boolean isHere(World world, BoundingBox box) {
        for (double x : new double[] {box.getMinX(), box.getMaxX()}) {
            for (double z : new double[] {box.getMinZ(), box.getMaxZ()}) {
                int chunkX = Math.floorDiv((int) Math.floor(x), CHUNK);
                int chunkZ = Math.floorDiv((int) Math.floor(z), CHUNK);
                if (!world.isChunkLoaded(chunkX, chunkZ) || !Bukkit.isOwnedByCurrentRegion(world, chunkX, chunkZ)) {
                    return false;
                }
            }
        }
        return true;
    }
}
