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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.datenente.cyberente.space.moon.ParticleWall;
import de.datenente.cyberente.space.moon.station.StationZone.Building;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.bukkit.Material;
import org.junit.jupiter.api.Test;

class BorderWallTest {

    static final int FLOOR = 64;

    /** The last column of the zone of {@link #block} east of it. */
    static final int LAST = ZoneShape.MARGIN;

    /** A building of a single block at x/0. */
    static ProtectedZone block(int x) {
        return zone(new StationSite(x, 0, true), Map.of(new BlockPos(0, 0, 0), Material.SEA_LANTERN));
    }

    static ProtectedZone station() {
        return zone(new StationSite(100, -50, true), StationZone.solid(StationBlueprint.create()));
    }

    private static ProtectedZone zone(StationSite site, Map<BlockPos, Material> blocks) {
        return new ProtectedZone(new Building(site, FLOOR, blocks), new ZoneShape(blocks.keySet()));
    }

    @Test
    void theBorderIsBetweenProtectedAndFree() {
        ProtectedZone station = station();
        Set<BorderEdge> expected = new HashSet<>();
        for (int x = -40; x <= 240; x++) {
            for (int z = -190; z <= 90; z++) {
                if (!station.contains(x, FLOOR, z)) continue;
                for (int[] step : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                    if (station.contains(x + step[0], FLOOR, z + step[1])) continue;
                    expected.add(new BorderEdge(x, z, step[0], step[1]));
                }
            }
        }
        assertFalse(expected.isEmpty());
        assertEquals(expected, Set.copyOf(station.border()));
        assertEquals(expected.size(), station.border().size(), "nothing twice");
    }

    @Test
    void onlyThePartNearbyIsShown() {
        assertTrue(BorderWall.columns(List.of(block(0)), LAST + 40, 0.5).isEmpty(), "far away");
        List<BorderEdge> columns = BorderWall.columns(List.of(block(0)), LAST + 10.5, 0.5);
        assertTrue(columns.size() > 8, "columns: " + columns.size());
        for (BorderEdge edge : columns) {
            assertTrue(Math.hypot(edge.middleX() - LAST - 10.5, edge.middleZ() - 0.5) <= ParticleWall.DISTANCE);
        }
    }

    @Test
    void theNumberOfColumnsHasALimit() {
        ProtectedZone station = station();
        int most = 0;
        for (BorderEdge edge : station.border()) {
            most = Math.max(
                    most,
                    BorderWall.columns(List.of(station, block(120), block(160)), edge.x(), edge.z())
                            .size());
        }
        assertTrue(most > 12 && most <= BorderWall.MAX_COLUMNS, "columns: " + most);
    }

    @Test
    void theWallHasNoGaps() {
        ProtectedZone station = station();
        for (BorderEdge edge : station.border()) {
            BorderEdge next = BorderWall.columns(List.of(station), edge.middleX(), edge.middleZ())
                    .getFirst();
            double distance = Math.sqrt(next.distanceSquared(edge.middleX(), edge.middleZ()));
            assertTrue(distance <= BorderWall.SPACING, "gap at " + edge + ": " + distance);
        }
    }

    @Test
    void theZoneEndsAboveAndBelow() {
        List<ProtectedZone> zones = List.of(block(0));
        BorderEdge edge = new BorderEdge(LAST, 0, 1, 0);
        assertTrue(BorderWall.isBorder(zones, edge, FLOOR + 0.5));
        assertTrue(BorderWall.isBorder(zones, edge, FLOOR + ZoneShape.MARGIN + 0.9), "also high in the air");
        assertFalse(BorderWall.isBorder(zones, edge, FLOOR + ZoneShape.MARGIN + 1));
        assertFalse(BorderWall.isBorder(zones, edge, FLOOR - ZoneShape.MARGIN - 0.1));
    }

    @Test
    void thereIsNoWallInsideOfAnotherZone() {
        List<ProtectedZone> zones = List.of(block(0), block(LAST));
        assertFalse(BorderWall.isBorder(zones, new BorderEdge(LAST, 0, 1, 0), FLOOR));
        assertTrue(BorderWall.isBorder(zones, new BorderEdge(2 * LAST, 0, 1, 0), FLOOR));
    }
}
