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

import de.datenente.cyberente.space.moon.ParticleWall;
import java.util.Comparator;
import java.util.List;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.entity.Player;
import org.bukkit.util.NumberConversions;

/** The wall where the zones end, blue, and where the rings around them end, orange. Only the part close to a player. */
final class BorderWall {

    /** The closest ones: with {@link ParticleWall#POINTS_PER_COLUMN} this limits the particles of a player. */
    static final int MAX_COLUMNS = 40;

    /** Blocks between two columns. They stand still while the player walks. */
    static final int SPACING = 3;

    /** The laser has green and red. */
    private static final Particle.DustOptions BLUE =
            new Particle.DustOptions(Color.fromRGB(0x2F7BFF), ParticleWall.DUST_SIZE);

    private static final Particle.DustOptions ORANGE =
            new Particle.DustOptions(Color.fromRGB(0xFF9A2F), ParticleWall.DUST_SIZE);

    private BorderWall() {}

    /** On the thread of the player; sent to nobody else. */
    static void show(Player player, List<ProtectedZone> zones) {
        show(player, zones, BLUE);
    }

    /** The same for the {@link OuterRing}. */
    static void showRings(Player player, List<ProtectedZone> rings) {
        show(player, rings, ORANGE);
    }

    private static void show(Player player, List<ProtectedZone> zones, Particle.DustOptions dust) {
        Location place = player.getLocation();
        for (BorderEdge edge : columns(zones, place.getX(), place.getZ())) {
            ParticleWall.column(player, edge.middleX(), edge.middleZ(), dust, height -> isBorder(zones, edge, height));
        }
    }

    /** Where the wall stands around somebody at this place. */
    static List<BorderEdge> columns(List<ProtectedZone> zones, double x, double z) {
        double range = ParticleWall.DISTANCE * ParticleWall.DISTANCE;
        return zones.stream()
                .filter(zone -> zone.isNear(x, z, (int) ParticleWall.DISTANCE))
                .flatMap(zone -> zone.border().stream())
                .filter(BorderWall::isColumn)
                .filter(edge -> edge.distanceSquared(x, z) <= range)
                .sorted(Comparator.comparingDouble(edge -> edge.distanceSquared(x, z)))
                .limit(MAX_COLUMNS)
                .toList();
    }

    /** Counted along the edge. */
    private static boolean isColumn(BorderEdge edge) {
        return Math.floorMod(edge.stepX() == 0 ? edge.x() : edge.z(), SPACING) == 0;
    }

    /** Zones reach into each other, and they end above and below as well. */
    static boolean isBorder(List<ProtectedZone> zones, BorderEdge edge, double height) {
        int y = NumberConversions.floor(height);
        return contains(zones, edge.x(), y, edge.z()) && !contains(zones, edge.outsideX(), y, edge.outsideZ());
    }

    static boolean contains(List<ProtectedZone> zones, int x, int y, int z) {
        return zones.stream().anyMatch(zone -> zone.contains(x, y, z));
    }
}
