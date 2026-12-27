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

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class StationRoomsTest {

    @Test
    void spawnAndLeaderHaveAir() {
        assertTrue(StationRooms.inMoonStation(StationBlueprint.SPAWN));
        assertTrue(StationRooms.inMoonStation(StationBlueprint.LEADER));
        assertTrue(StationRooms.inMoonStation(StationBlueprint.STARTER_CHEST));
        assertTrue(StationRooms.inMarsStation(PadBlueprint.STATION_SPAWN));
    }

    @Test
    void everyRoomHasAirAndTheGroundOutsideHasNone() {
        int end = StationBlueprint.ROOM_DISTANCE;
        for (BlockPos room : new BlockPos[] {
            new BlockPos(end, 1, 0), new BlockPos(-end, 1, 0), new BlockPos(0, 1, end), new BlockPos(0, 1, -end)
        }) {
            assertTrue(StationRooms.inMoonStation(room), room.toString());
        }
        assertTrue(StationRooms.inMoonStation(new BlockPos(18, 1, 0)));
        assertFalse(StationRooms.inMoonStation(StationBlueprint.LASER));
        assertFalse(StationRooms.inMoonStation(new BlockPos(18, 1, 10)));
        assertFalse(StationRooms.inMoonStation(new BlockPos(0, 20, 0)));
        assertFalse(StationRooms.inMoonStation(new BlockPos(0, 1, 60)));
        assertFalse(StationRooms.inMarsStation(new BlockPos(0, 1, PadBlueprint.STATION_PAD_Z)));
    }
}
