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

import de.datenente.cyberente.space.moon.station.AirScan.Kind;
import de.datenente.cyberente.space.moon.station.AirScan.Result;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class AirScanTest {

    /** Blocks without a full side, like {@link AirBlocks} sees them. */
    static final Set<String> OPEN = Set.of(
            "air",
            "water",
            "wheat",
            "carrots",
            "potatoes",
            "oak_sapling",
            "stone_button",
            "chest",
            "brewing_stand",
            "end_rod",
            "light_blue_bed",
            "orange_bed");

    static final BlockPos GARAGE = StationBlueprintTest.GARAGE;

    /** The blocks of a blueprint on flat ground, everything else is open. */
    static final class Site implements AirScan.Blocks {

        final Map<BlockPos, String> blocks;

        Site(Map<BlockPos, String> blocks) {
            this.blocks = new HashMap<>(blocks);
        }

        @Override
        public Kind kind(BlockPos pos) {
            String block = this.blocks.get(pos);
            if (block == null) return pos.y() < 0 ? Kind.WALL : Kind.OPEN;
            String name = StationBlueprintTest.name(block);
            return name.endsWith("_door") ? Kind.DOOR : OPEN.contains(name) ? Kind.OPEN : Kind.WALL;
        }

        @Override
        public boolean isUnderSky(BlockPos pos) {
            for (int y = pos.y(); y < 40; y++) {
                if (kind(new BlockPos(pos.x(), y, pos.z())) != Kind.OPEN) return false;
            }
            return true;
        }
    }

    static Site moon() {
        return new Site(StationBlueprint.create());
    }

    @Test
    void theStationIsTightAndEveryRoomOfItIsOne() {
        AirScan.Found found = AirScan.from(StationBlueprint.SPAWN, moon());
        assertEquals(Result.TIGHT, found.result());
        for (BlockPos room :
                List.of(StationBlueprintTest.LAB, StationBlueprintTest.QUARTERS, StationBlueprintTest.GREENHOUSE)) {
            assertTrue(found.inside().contains(room), room.toString());
        }
        assertFalse(found.inside().contains(GARAGE));
        assertTrue(
                found.inside().size() < AirScan.MAX_BLOCKS / 2,
                "there is room to build on: " + found.inside().size());
        assertEquals(
                Result.TIGHT,
                AirScan.from(
                                PadBlueprint.STATION_SPAWN,
                                new Site(PadBlueprint.station().blocks()))
                        .result());
    }

    @Test
    void theGarageHasAirOnceItsGateIsClosed() {
        Site site = moon();
        assertEquals(Result.OPEN, AirScan.from(GARAGE, site).result());
        int gate = StationBlueprint.ROOM_DISTANCE + StationBlueprint.ROOM_HALF;
        for (int x = -3; x <= 3; x++) {
            for (int y = 1; y <= 4; y++) site.blocks.put(new BlockPos(x, y, gate), "glass");
        }
        assertEquals(Result.TIGHT, AirScan.from(GARAGE, site).result());
    }

    @Test
    void airLeavesThroughAHoleAndComesBack() {
        Site site = moon();
        AirRoom room = new AirRoom(AirScan.from(StationBlueprint.SPAWN, site), 0);
        BlockPos hole = new BlockPos(0, StationBlueprint.HUB_RADIUS, 0);
        assertEquals("white_concrete", site.blocks.remove(hole));
        assertEquals(Result.OPEN, AirScan.from(StationBlueprint.SPAWN, site).result());

        room.leak(site, 5_000);
        assertEquals(List.of(new AirRoom.Hole(hole, new BlockPos(0, hole.y() - 1, 0))), room.holes());
        assertTrue(room.hasAir(5_000 + AirRoom.LASTS_MILLIS - 1));
        assertFalse(room.hasAir(5_000 + AirRoom.LASTS_MILLIS));
        room.leak(site, 9_000);
        assertFalse(room.hasAir(5_000 + AirRoom.LASTS_MILLIS), "looking again gives no more air");

        site.blocks.put(hole, "cobblestone");
        assertEquals(Result.TIGHT, AirScan.from(StationBlueprint.SPAWN, site).result());
    }

    @Test
    void ownRoomsNeedADoor() {
        Site site = new Site(Map.of());
        BlockPos middle = new BlockPos(0, 1, 0);
        for (int x = -2; x <= 2; x++) {
            for (int y = 0; y <= 4; y++) {
                for (int z = -2; z <= 2; z++) {
                    boolean wall = Math.abs(x) == 2 || Math.abs(z) == 2 || y == 0 || y == 4;
                    if (wall) site.blocks.put(new BlockPos(x, y, z), "stone");
                }
            }
        }
        assertEquals(Result.OPEN, AirScan.from(middle, site).result());
        site.blocks.put(new BlockPos(2, 1, 0), "oak_door");
        site.blocks.put(new BlockPos(2, 2, 0), "oak_door");
        AirScan.Found found = AirScan.from(middle, site);
        assertEquals(Result.TIGHT, found.result());
        assertEquals(27, found.inside().size());
    }

    @Test
    void bigCavesAreNoRooms() {
        AirScan.Blocks cave = new AirScan.Blocks() {
            @Override
            public Kind kind(BlockPos pos) {
                return Kind.OPEN;
            }

            @Override
            public boolean isUnderSky(BlockPos pos) {
                return false;
            }
        };
        assertEquals(Result.TOO_BIG, AirScan.from(StationBlueprint.SPAWN, cave).result());
    }
}
