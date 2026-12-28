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

import java.util.Comparator;
import java.util.List;
import java.util.OptionalInt;
import java.util.stream.Stream;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

/** The blue line on the ground where the zones end, only the part close to a player. */
final class BorderLine {

    /** Blocks to the line, also up and down. */
    static final int RANGE = 12;

    /** The closest ones, so a corner with many of them does not get expensive. */
    static final int MAX_EDGES = 64;

    /** Two points for each block of the line, this far from its middle. */
    private static final double SPREAD = 0.25;

    static final int POINTS_PER_EDGE = 2;

    /** Above the ground, also above a thin layer of snow. */
    private static final double LIFT = 0.2;

    private static final int CHUNK_BITS = 4;

    private static final Particle.DustOptions BLUE = new Particle.DustOptions(Color.fromRGB(0x2F7BFF), 1f);

    /** Blocks on which one can stand. */
    @FunctionalInterface
    interface Ground {
        boolean isSolid(int x, int y, int z);
    }

    private BorderLine() {}

    /** On the thread of the player; sent to nobody else. */
    static void show(Player player, List<ProtectedZone> zones) {
        Location place = player.getLocation();
        for (Vector point : points(zones, place.toVector(), loaded(place.getWorld()))) {
            // Forced: also with few particles in the settings
            player.spawnParticle(Particle.DUST, point.getX(), point.getY(), point.getZ(), 1, 0, 0, 0, 0, BLUE, true);
        }
    }

    /** Never loads chunks; those of other regions of Folia count as empty. */
    private static Ground loaded(World world) {
        return (x, y, z) -> {
            int chunkX = x >> CHUNK_BITS;
            int chunkZ = z >> CHUNK_BITS;
            return Bukkit.isOwnedByCurrentRegion(world, chunkX, chunkZ)
                    && world.isChunkLoaded(chunkX, chunkZ)
                    && !world.getBlockAt(x, y, z).isPassable();
        };
    }

    /** The points of the line around somebody standing at {@code place}. */
    static List<Vector> points(List<ProtectedZone> zones, Vector place, Ground ground) {
        return zones.stream()
                .filter(zone -> zone.isNear(place.getX(), place.getZ(), RANGE))
                .flatMap(zone -> zone.border().stream())
                .filter(edge -> edge.distanceSquared(place.getX(), place.getZ()) <= RANGE * RANGE)
                .sorted(Comparator.comparingDouble(edge -> edge.distanceSquared(place.getX(), place.getZ())))
                .limit(MAX_EDGES)
                .flatMap(edge -> points(zones, edge, place.getBlockY() - 1, ground))
                .toList();
    }

    private static Stream<Vector> points(List<ProtectedZone> zones, BorderEdge edge, int feet, Ground ground) {
        OptionalInt found = height(edge.x(), edge.z(), feet, ground);
        if (found.isEmpty()) return Stream.empty();
        int height = found.getAsInt();
        // Zones reach into each other, and they end above and below as well
        if (!contains(zones, edge.x(), height, edge.z())) return Stream.empty();
        if (contains(zones, edge.outsideX(), height, edge.outsideZ())) return Stream.empty();
        double y = height + (isStep(edge, height, ground) ? 2 : 1) + LIFT;
        double alongX = edge.stepZ() * SPREAD;
        double alongZ = edge.stepX() * SPREAD;
        return Stream.of(
                new Vector(edge.middleX() - alongX, y, edge.middleZ() - alongZ),
                new Vector(edge.middleX() + alongX, y, edge.middleZ() + alongZ));
    }

    static boolean contains(List<ProtectedZone> zones, int x, int y, int z) {
        return zones.stream().anyMatch(zone -> zone.contains(x, y, z));
    }

    /** The highest block of the ground closest to {@code start}: in a cave its floor, not the hill above. */
    private static OptionalInt height(int x, int z, int start, Ground ground) {
        for (int distance = 0; distance <= RANGE; distance++) {
            if (isTop(x, start - distance, z, ground)) return OptionalInt.of(start - distance);
            if (isTop(x, start + distance, z, ground)) return OptionalInt.of(start + distance);
        }
        return OptionalInt.empty();
    }

    private static boolean isTop(int x, int y, int z, Ground ground) {
        return ground.isSolid(x, y, z) && !ground.isSolid(x, y + 1, z);
    }

    /** Outside the ground is one block higher: the line runs on top, seen from both sides. */
    private static boolean isStep(BorderEdge edge, int height, Ground ground) {
        return isTop(edge.outsideX(), height + 1, edge.outsideZ(), ground)
                && !ground.isSolid(edge.x(), height + 2, edge.z());
    }
}
