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
package de.datenente.cyberente.space.bases;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.datenente.cyberente.space.bases.BaseGrid.Spot;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class BaseGridTest {

    private static final int CELLS = 20;

    private static List<Spot> spots(BaseGrid grid) {
        List<Spot> spots = new ArrayList<>();
        for (int x = -CELLS; x < CELLS; x++) {
            for (int z = -CELLS; z < CELLS; z++) grid.inCell(x, z).ifPresent(spots::add);
        }
        return spots;
    }

    @ParameterizedTest
    @ValueSource(longs = {0, 1, 42, -7_345_678_901L})
    void theyKeepTheirDistance(long seed) {
        List<Spot> spots = spots(new BaseGrid(seed, 100, -40));
        int needed = 2 * (BasePlan.RADIUS + BasePlan.TRANSITION);
        for (Spot spot : spots) {
            assertTrue(spot.distance(100, -40) >= BaseGrid.SPAWN_DISTANCE, spot.toString());
            for (Spot other : spots) {
                double distance = spot.distance(other.x(), other.z()) - 2 * Math.hypot(BaseGrid.SHIFT, BaseGrid.SHIFT);
                assertTrue(spot == other || distance > needed || !areNeighbours(spot, other), spot + " " + other);
            }
        }
    }

    /** Two that moved towards each other from both sides of a border. */
    private static boolean areNeighbours(Spot spot, Spot other) {
        int dx = Math.abs(spot.x() - other.x()) - 2 * BaseGrid.SHIFT;
        int dz = Math.abs(spot.z() - other.z()) - 2 * BaseGrid.SHIFT;
        return Math.max(dx, dz) < 2 * (BaseGrid.MARGIN - BaseGrid.SHIFT);
    }

    /** One of four cells has a side base, most of the others a broken one, and all layouts are used. */
    @ParameterizedTest
    @ValueSource(longs = {0, 1, 42})
    void thereAreEnoughOfBothKinds(long seed) {
        List<Spot> spots = spots(new BaseGrid(seed, 0, 0));
        long side = spots.stream().filter(spot -> spot.kind() == BaseKind.SIDE).count();
        long broken = spots.size() - side;
        int cells = 4 * CELLS * CELLS;
        assertTrue(side > cells / 4 - 10 && side <= cells / 4, "" + side);
        assertTrue(broken > cells / 2 && broken < cells * 3 / 4, "" + broken);
        Set<BaseLayout> layouts = EnumSet.noneOf(BaseLayout.class);
        spots.forEach(spot -> layouts.add(spot.layout()));
        assertEquals(EnumSet.allOf(BaseLayout.class), layouts);
        assertTrue(spots.stream().map(Spot::turn).distinct().count() == 8);
    }

    @Test
    void theChunkOfTheMiddleFindsIt() {
        BaseGrid grid = new BaseGrid(5, 0, 0);
        for (Spot spot : spots(grid)) {
            assertEquals(Optional.of(spot), grid.inChunk(spot.x() >> 4, spot.z() >> 4));
            assertEquals(Optional.empty(), grid.inChunk((spot.x() >> 4) + 1, spot.z() >> 4));
        }
        assertEquals(spots(grid), spots(new BaseGrid(5, 0, 0)), "the same after a restart");
    }

    @Test
    void theNearestSideBasesComeFirst() {
        List<Spot> nearest = new BaseGrid(5, 0, 0).sideBasesAround(5);
        assertTrue(nearest.size() >= 12, "" + nearest.size());
        assertTrue(nearest.getFirst().distance(0, 0) < 1_200, nearest.getFirst().toString());
        for (int index = 1; index < nearest.size(); index++) {
            assertTrue(
                    nearest.get(index - 1).distance(0, 0) <= nearest.get(index).distance(0, 0));
        }
        assertTrue(nearest.stream().allMatch(spot -> spot.kind() == BaseKind.SIDE));
    }

    /** Otherwise it could end up in the way of another base. */
    @Test
    void aPlaceWithBadGroundMovesOnlyALittle() {
        Spot spot = new BaseGrid(5, 0, 0).sideBasesAround(5).getFirst();
        List<Spot> alternatives = spot.alternatives();
        assertEquals(9, alternatives.size());
        assertEquals(spot, alternatives.getFirst());
        for (Spot other : alternatives) {
            assertEquals(Math.floorDiv(spot.x(), BaseGrid.CELL), Math.floorDiv(other.x(), BaseGrid.CELL));
            assertEquals(Math.floorDiv(spot.z(), BaseGrid.CELL), Math.floorDiv(other.z(), BaseGrid.CELL));
        }
    }
}
