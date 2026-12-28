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

import java.util.function.Predicate;
import org.bukkit.Bukkit;
import org.bukkit.FluidCollisionMode;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;
import org.jspecify.annotations.Nullable;

/**
 * Looks along a line for the first block or creature.
 *
 * @param end where it stops
 * @param target null if it is a block or nothing
 */
public record RegionRay(Location end, @Nullable LivingEntity target) {

    /** The way is checked in pieces of this length. */
    private static final int STEP = 4;

    /**
     * On the region of the start. Folia only lets us look into our own region: there it ends.
     *
     * @param size creatures are found this far beside the line
     * @param isTarget all others are in nobody's way
     */
    public static RegionRay cast(Location from, Vector way, double range, double size, Predicate<Entity> isTarget) {
        Vector direction = way.clone().normalize();
        double reach = reach(from, direction, range);
        RayTraceResult hit = reach <= 0
                ? null
                : from.getWorld()
                        .rayTrace(
                                from,
                                direction,
                                reach,
                                FluidCollisionMode.NEVER,
                                true,
                                size,
                                entity -> entity instanceof LivingEntity && isTarget.test(entity));
        if (hit == null) return new RegionRay(from.clone().add(direction.multiply(reach)), null);
        return new RegionRay(
                hit.getHitPosition().toLocation(from.getWorld()),
                hit.getHitEntity() instanceof LivingEntity target ? target : null);
    }

    private static double reach(Location from, Vector direction, double range) {
        double reach = 0;
        while (reach < range) {
            double further = Math.min(reach + STEP, range);
            Location next = from.clone().add(direction.clone().multiply(further));
            if (!next.isChunkLoaded() || !Bukkit.isOwnedByCurrentRegion(next)) break;
            reach = further;
        }
        return reach;
    }
}
