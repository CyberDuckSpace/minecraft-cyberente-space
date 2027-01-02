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
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.datenente.cyberente.space.missions.Planet;
import java.util.List;
import java.util.Map;
import org.bukkit.block.BlockFace;
import org.junit.jupiter.api.Test;

class RunwayPlaceTest {

    static final BlockPos MIDDLE = new BlockPos(0, 0, 0);

    /** Relative to the middle of the station. */
    static List<BlockPos> blocks(RunwayPlace place, BlockPos pad) {
        BlockPos middle = place.middle().plus(pad);
        return place.blocks().keySet().stream().map(pos -> pos.plus(middle)).toList();
    }

    static List<RunwayPlace> onMoon(BlockFace pad) {
        return RunwayPlace.besides(Planet.MOON, pad.getOppositeFace());
    }

    @Test
    void onTheMoonItLiesSouthOfThePad() {
        RunwayPlace place = onMoon(BlockFace.EAST).getFirst();
        assertEquals(new BlockPos(0, 0, 28), place.middle());
        List<BlockPos> surface = blocks(place, new BlockPos(75, 0, 0)).stream()
                .filter(pos -> pos.y() == 0 && pos.z() >= 24)
                .toList();
        assertEquals(61 * 9, surface.size());
        assertEquals(45, surface.stream().mapToInt(BlockPos::x).min().orElseThrow());
        assertEquals(105, surface.stream().mapToInt(BlockPos::x).max().orElseThrow());
        assertEquals(32, surface.stream().mapToInt(BlockPos::z).max().orElseThrow());
    }

    @Test
    void onMarsItLiesNorthOfThePad() {
        List<RunwayPlace> places = RunwayPlace.besides(Planet.MARS, BlockFace.SOUTH);
        assertEquals(BlockFace.NORTH, places.getFirst().side());
        assertEquals(new BlockPos(0, 0, -28), places.getFirst().middle());
        assertTrue(places.stream().noneMatch(place -> place.side() == BlockFace.SOUTH), "there is the dome");
    }

    /** Neither the station with its wings nor the pad has a block in the same column. */
    @Test
    void itTouchesNoOtherBuilding() {
        for (BlockFace pad : new BlockFace[] {BlockFace.EAST, BlockFace.WEST, BlockFace.NORTH, BlockFace.SOUTH}) {
            BlockPos middle = Turn.outwards(pad).place(new BlockPos(75, 0, 0));
            for (RunwayPlace place : onMoon(pad)) {
                for (BlockPos pos : blocks(place, middle)) {
                    String where = pad + " " + place.side() + " " + pos;
                    assertFalse(MoonStation.TERRAIN.isFlat(pos.x(), pos.z()), where);
                    assertFalse(LandingPads.MOON_TERRAIN.isFlat(pos.x() - middle.x(), pos.z() - middle.z()), where);
                    assertTrue(
                            StationWing.MOON.stream()
                                    .flatMap(wing -> wing.places().stream())
                                    .filter(wing -> wing.direction() != pad)
                                    .noneMatch(wing -> wing.isGround(pos.x(), pos.z())),
                            where);
                }
            }
        }
        BlockPos onMars = new BlockPos(0, 0, PadBlueprint.STATION_PAD_Z);
        Map<BlockPos, String> station = PadBlueprint.station().blocks();
        RunwayPlace first = RunwayPlace.besides(Planet.MARS, BlockFace.SOUTH).getFirst();
        for (BlockPos pos : blocks(first, onMars)) assertFalse(station.containsKey(pos), pos.toString());
    }

    @Test
    void theWayLeadsFromThePadToTheRunway() {
        RunwayPlace place = onMoon(BlockFace.EAST).getFirst();
        List<BlockPos> blocks = blocks(place, MIDDLE);
        for (int z = PadBlueprint.PAD_RADIUS + 1; z <= 28; z++) {
            assertTrue(blocks.contains(new BlockPos(0, 0, z)), "gap at " + z);
        }
    }

    @Test
    void allOfItLiesOnFlatGround() {
        for (RunwayPlace place : RunwayPlace.besides(Planet.MOON, BlockFace.UP)) {
            for (BlockPos pos : place.blocks().keySet()) {
                assertTrue(place.ground().distance(pos.x(), pos.z()) <= 0, place.side() + " " + pos);
            }
            assertTrue(place.blocks().containsKey(place.end(true).plus(new BlockPos(0, -1, 0))));
            assertTrue(place.blocks().containsKey(place.end(false).plus(new BlockPos(0, -1, 0))));
        }
    }

    @Test
    void worldsFindTheirPlaceAgain() {
        Planet.AIRLESS.forEach(planet -> RunwayPlace.besides(planet, BlockFace.UP)
                .forEach(place -> assertEquals(
                        place, RunwayPlace.at(planet, place.middle()).orElseThrow())));
    }

    @Test
    void otherPlanetsHaveNoRunway() {
        assertThrows(IllegalArgumentException.class, () -> RunwayPlace.at(Planet.VERDANIA, MIDDLE));
    }
}
