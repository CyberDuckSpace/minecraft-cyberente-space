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
package de.datenente.cyberente.space.planets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

import de.datenente.cyberente.space.moon.station.BlockPos;
import de.datenente.cyberente.space.moon.station.StationCanvas;
import de.datenente.cyberente.space.moon.station.StationPads;
import de.datenente.cyberente.space.planets.PlanetBase.Spot;
import java.util.List;
import java.util.stream.Stream;
import org.bukkit.block.BlockFace;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;

class PlanetBenchTest {

    @TestFactory
    List<DynamicTest> everyStationHasRoomForASuitBench() {
        return PlanetPlan.all(mock()).stream()
                .map(plan -> DynamicTest.dynamicTest(plan.planet().id(), () -> hasRoom(plan.base())))
                .toList();
    }

    private static void hasRoom(PlanetBase base) {
        assertEquals(3, base.benches().size());
        for (Spot bench : base.benches()) {
            BlockPos feet = bench.feet();
            BlockPos front = feet.plus(
                    new BlockPos(bench.look().getModX(), 0, bench.look().getModZ()));
            for (BlockPos free : List.of(feet, feet.up(1), front, front.up(1))) {
                assertEquals(StationCanvas.AIR, at(base, free), free.toString());
            }
            assertNotEquals(StationCanvas.AIR, at(base, feet.up(-1)), "in the air: " + feet);
            assertNotEquals(StationCanvas.AIR, at(base, front.up(-1)), "in the air: " + front);
            Stream.of(base.arrival(), base.portal(), base.leader(), base.shop(), base.buyer())
                    .flatMap(Stream::ofNullable)
                    .map(Spot::feet)
                    .forEach(other -> assertTrue(distance(feet, other) >= 2, "too close to " + other));
            assertFalse(StationPads.onPlanet(base).contains(feet.up(-1)), "it stands on the charging pad");
        }
        Spot best = base.benches().getFirst();
        assertTrue(distance(best.feet(), base.shop().feet()) <= 10, "far from Nova");
    }

    private static String at(PlanetBase base, BlockPos pos) {
        return base.blocks().getOrDefault(pos, StationCanvas.AIR);
    }

    private static double distance(BlockPos one, BlockPos other) {
        return Math.hypot(one.x() - other.x(), one.z() - other.z());
    }

    @Test
    void aSpotLooksToOneSide() {
        BlockPos feet = new BlockPos(0, 1, 0);
        assertEquals(BlockFace.SOUTH, new Spot(feet, 0).look());
        assertEquals(BlockFace.WEST, new Spot(feet, 90).look());
        assertEquals(BlockFace.NORTH, new Spot(feet, 180).look());
        assertEquals(BlockFace.EAST, new Spot(feet, -90).look());
    }
}
