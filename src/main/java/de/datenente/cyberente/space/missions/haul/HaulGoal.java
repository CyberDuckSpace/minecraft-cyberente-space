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
package de.datenente.cyberente.space.missions.haul;

import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.entity.Player;

/** The marked area where something heavy has to be put down. */
final class HaulGoal {

    /** The middle of the object has to be this close (blocks). */
    static final double RADIUS = 3;

    private static final int POINTS = 24;
    private static final double LIFT = 1.2;
    private static final Particle.DustOptions ORANGE = new Particle.DustOptions(Color.fromRGB(0xFF9A1F), 1.6f);

    private HaulGoal() {}

    static boolean isAt(Location place, Location goal) {
        return place.getWorld().equals(goal.getWorld())
                && Math.hypot(place.getX() - goal.getX(), place.getZ() - goal.getZ()) <= RADIUS;
    }

    /** A circle on the ground, only for this player. On their thread. */
    static void show(Player player, Location goal) {
        World world = goal.getWorld();
        for (int point = 0; point < POINTS; point++) {
            double angle = 2 * Math.PI * point / POINTS;
            double x = goal.getX() + Math.cos(angle) * RADIUS;
            double z = goal.getZ() + Math.sin(angle) * RADIUS;
            int blockX = (int) Math.floor(x);
            int blockZ = (int) Math.floor(z);
            if (!isMine(world, blockX, blockZ)) continue;
            double y = world.getHighestBlockYAt(blockX, blockZ) + LIFT;
            player.spawnParticle(Particle.DUST, x, y, z, 1, 0, 0, 0, 0, ORANGE);
        }
    }

    static boolean isMine(World world, int blockX, int blockZ) {
        return world.isChunkLoaded(blockX >> 4, blockZ >> 4)
                && Bukkit.isOwnedByCurrentRegion(world, blockX >> 4, blockZ >> 4);
    }
}
