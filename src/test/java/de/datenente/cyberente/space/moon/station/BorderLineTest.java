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

import de.datenente.cyberente.space.moon.station.BorderLine.Ground;
import de.datenente.cyberente.space.moon.station.StationZone.Building;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.bukkit.Material;
import org.bukkit.util.Vector;
import org.junit.jupiter.api.Test;

class BorderLineTest {

    static final int FLOOR = 64;
    static final Ground FLAT = (x, y, z) -> y <= FLOOR;

    /** The last column of the zone of {@link #block} east of it. */
    static final int LAST = ZoneShape.MARGIN;

    /** A building of a single block at 0/0. */
    static ProtectedZone block(int x) {
        return zone(new StationSite(x, 0, true), Map.of(new BlockPos(0, 0, 0), Material.SEA_LANTERN));
    }

    static ProtectedZone station() {
        return zone(new StationSite(100, -50, true), StationZone.solid(StationBlueprint.create()));
    }

    private static ProtectedZone zone(StationSite site, Map<BlockPos, Material> blocks) {
        return new ProtectedZone(new Building(site, FLOOR, blocks), new ZoneShape(blocks.keySet()));
    }

    static List<Vector> at(double x, double y, double z, Ground ground, ProtectedZone... zones) {
        return BorderLine.points(List.of(zones), new Vector(x, y, z), ground);
    }

    static List<Vector> besideTheBorder(Ground ground) {
        return at(LAST + 0.5, FLOOR + 1, 0.5, ground, block(0));
    }

    /** The point straight ahead of {@link #besideTheBorder}. */
    static Vector ahead(List<Vector> points) {
        return points.stream()
                .filter(point -> point.getX() == LAST + 1 && point.getZ() == 0.25)
                .findFirst()
                .orElseThrow();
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
    void theLineIsOnTheSideOfTheLastBlock() {
        List<Vector> points = besideTheBorder(FLAT);
        assertEquals(FLOOR + 1.2, ahead(points).getY(), 1e-9);
        for (Vector point : points) {
            boolean alongZ = point.getX() == Math.rint(point.getX());
            boolean alongX = point.getZ() == Math.rint(point.getZ());
            assertTrue(alongX != alongZ, "between two blocks: " + point);
            double dx = alongZ ? 0.5 : 0;
            double dz = alongX ? 0.5 : 0;
            ProtectedZone zone = block(0);
            boolean before = zone.contains(floor(point.getX() - dx), FLOOR, floor(point.getZ() - dz));
            boolean behind = zone.contains(floor(point.getX() + dx), FLOOR, floor(point.getZ() + dz));
            assertTrue(before != behind, "not at the border: " + point);
        }
    }

    static int floor(double value) {
        return (int) Math.floor(value);
    }

    @Test
    void onlyThePartNearbyIsShown() {
        assertTrue(at(LAST - 20, FLOOR + 1, 0.5, FLAT, block(-100)).isEmpty(), "far away");
        List<Vector> points = at(LAST + 10.5, FLOOR + 1, 0.5, FLAT, block(0));
        assertFalse(points.isEmpty());
        for (Vector point : points) {
            assertTrue(Math.hypot(point.getX() - LAST - 10.5, point.getZ() - 0.5) <= BorderLine.RANGE + 1);
        }
        assertTrue(at(LAST + 0.5, FLOOR + 30, 0.5, FLAT, block(0)).isEmpty(), "high above");
    }

    @Test
    void theNumberOfPointsHasALimit() {
        ProtectedZone[] many = {block(0), block(100), block(200)};
        for (int x = -30; x <= 230; x += 3) {
            assertTrue(at(x, FLOOR + 1, 9, FLAT, many).size() <= BorderLine.MAX_EDGES * BorderLine.POINTS_PER_EDGE);
        }
        ProtectedZone station = station();
        int most = 0;
        for (BorderEdge edge : station.border()) {
            most = Math.max(
                    most, at(edge.x(), FLOOR + 1, edge.z(), FLAT, station).size());
        }
        assertTrue(most > 40 && most <= BorderLine.MAX_EDGES * BorderLine.POINTS_PER_EDGE, "points: " + most);
    }

    @Test
    void theLineFollowsTheGround() {
        assertEquals(
                FLOOR + 6.2, ahead(besideTheBorder((x, y, z) -> y <= FLOOR + 5)).getY(), 1e-9, "a hill");
        assertEquals(
                FLOOR - 3.8, ahead(besideTheBorder((x, y, z) -> y <= FLOOR - 5)).getY(), 1e-9, "a hole");
        Ground step = (x, y, z) -> y <= (x > LAST ? FLOOR + 1 : FLOOR);
        assertEquals(FLOOR + 2.2, ahead(besideTheBorder(step)).getY(), 1e-9, "on top of a step");
        Ground roof = (x, y, z) -> y <= FLOOR || y >= FLOOR + 4;
        assertEquals(FLOOR + 1.2, ahead(besideTheBorder(roof)).getY(), 1e-9, "the floor of a cave");
        assertTrue(besideTheBorder((x, y, z) -> false).isEmpty(), "nothing is loaded");
    }

    @Test
    void theZoneEndsAboveAndBelow() {
        int top = FLOOR + ZoneShape.MARGIN;
        assertFalse(
                at(LAST + 0.5, top + 1, 0.5, (x, y, z) -> y <= top, block(0)).isEmpty());
        assertTrue(at(LAST + 0.5, top + 2, 0.5, (x, y, z) -> y <= top + 1, block(0))
                .isEmpty());
    }

    @Test
    void thereIsNoLineInsideOfAnotherZone() {
        ProtectedZone west = block(0);
        ProtectedZone east = block(LAST);
        assertTrue(at(LAST + 0.5, FLOOR + 1, 0.5, FLAT, west, east).isEmpty(), "the border of the western one");
        // Where the two circles meet
        double middle = LAST / 2.0;
        List<Vector> points = at(middle, FLOOR + 1, Math.sqrt(LAST * LAST - middle * middle), FLAT, west, east);
        assertFalse(points.isEmpty());
        for (Vector point : points) {
            boolean inWest = Math.hypot(point.getX() - 0.5, point.getZ() - 0.5) < ZoneShape.MARGIN - 1;
            boolean inEast = Math.hypot(point.getX() - LAST - 0.5, point.getZ() - 0.5) < ZoneShape.MARGIN - 1;
            assertFalse(inWest || inEast, "inside: " + point);
        }
    }
}
