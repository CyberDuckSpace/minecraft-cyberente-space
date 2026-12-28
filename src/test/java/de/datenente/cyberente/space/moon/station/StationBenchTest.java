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
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class StationBenchTest {

    private static List<BlockPos> places(boolean isMoon) {
        return isMoon ? StationBench.MOON : StationBench.MARS;
    }

    private static BlockPos near(BlockPos pos, int up, int north) {
        return new BlockPos(pos.x(), pos.y() + up, pos.z() - north);
    }

    /** On a floor in the room, with air for the sign and for somebody in front of it. */
    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void everyPlaceIsFreeFloorInTheRoom(boolean isMoon) {
        Map<BlockPos, String> station =
                isMoon ? StationBlueprint.create() : PadBlueprint.station().blocks();
        for (BlockPos pos : places(isMoon)) {
            for (BlockPos free : List.of(pos, near(pos, 1, 0), near(pos, 0, 1), near(pos, 1, 1))) {
                assertEquals(StationCanvas.AIR, station.get(free), free.toString());
            }
            assertNotEquals(StationCanvas.AIR, station.get(near(pos, -1, 0)), pos.toString());
            assertTrue(isMoon ? StationRooms.inMoonStation(pos) : StationRooms.inMarsStation(pos), pos.toString());
        }
    }

    /** Chests and air generator also come into finished stations, in any order. */
    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void otherAdditionsHaveOtherPlaces(boolean isMoon) {
        StorageCorner storage = isMoon ? StorageCorner.MOON : StorageCorner.MARS;
        AirBlueprint air = isMoon ? AirBlueprint.moonStation() : AirBlueprint.marsStation();
        Set<BlockPos> others = new HashSet<>(storage.chests().keySet());
        others.addAll(storage.enderChests());
        for (AirBlueprint.Spot spot : air.spots()) {
            for (int x = -1; x <= 1; x++) {
                for (int z = -1; z <= 1; z++) {
                    BlockPos generator = spot.generator();
                    others.add(new BlockPos(generator.x() + x, generator.y(), generator.z() + z));
                }
            }
        }
        for (BlockPos place : places(isMoon)) assertFalse(others.contains(place), place.toString());
    }

    /** The wings may come before or after the bench. */
    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void noWingTouchesTheBench(boolean isMoon) {
        // On the ground of the station nobody looks for what players have built
        Terrain ground = isMoon ? MoonStation.TERRAIN : LandingPads.MARS_TERRAIN;
        for (BlockPos pos : places(isMoon)) assertTrue(ground.isFlat(pos.x(), pos.z()), pos.toString());
        for (StationWing wing : isMoon ? StationWing.MOON : StationWing.MARS) {
            for (StationWing.Place wingPlace : wing.places()) {
                for (BlockPos pos : places(isMoon)) {
                    for (BlockPos used : List.of(pos, near(pos, 1, 0), near(pos, 0, 1), near(pos, 1, 1))) {
                        assertFalse(wingPlace.blocks().containsKey(used), wing.id() + " " + used);
                    }
                }
            }
        }
    }
}
