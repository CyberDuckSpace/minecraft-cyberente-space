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

import de.datenente.cyberente.space.moon.station.AirBlueprint.Spot;
import de.datenente.cyberente.space.moon.station.AirSupply.Part;
import de.datenente.cyberente.space.moon.station.AirSupply.Result;
import java.util.ArrayDeque;
import java.util.Collection;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class AirBlueprintTest {

    static final Map<BlockPos, String> MOON = StationBlueprint.create();

    static Map<BlockPos, String> devices(AirBlueprint air, Spot spot) {
        Map<BlockPos, String> blocks = new HashMap<>();
        air.ducts().forEach(pos -> blocks.put(pos, AirSupplyTest.DUCT));
        spot.ducts().forEach(pos -> blocks.put(pos, AirSupplyTest.DUCT));
        AirBlocks.base(spot.generator()).forEach(pos -> blocks.put(pos, AirSupplyTest.METAL));
        blocks.put(spot.generator(), AirSupplyTest.GENERATOR);
        return blocks;
    }

    /** All ducts that hang together with this one. */
    static Set<BlockPos> line(AirSupply.Devices devices, BlockPos start) {
        Set<BlockPos> line = new HashSet<>(Set.of(start));
        Deque<BlockPos> next = new ArrayDeque<>(line);
        while (!next.isEmpty()) {
            for (BlockPos beside : AirScan.neighbours(next.remove())) {
                if (devices.part(beside) == Part.DUCT && line.add(beside)) next.add(beside);
            }
        }
        return line;
    }

    static void everythingIsFloor(Map<BlockPos, String> building, Collection<BlockPos> places) {
        for (BlockPos pos : places) {
            assertEquals(0, pos.y(), pos.toString());
            String block = building.get(pos);
            assertTrue(block != null && isFullBlock(block), pos + " is " + block);
            assertFalse(block.equals(StationCanvas.LAMP), "a lamp at " + pos);
        }
    }

    /** What the devices may replace. */
    static boolean isFullBlock(String block) {
        String name = StationBlueprintTest.name(block);
        return !AirScanTest.OPEN.contains(name) && !name.equals("farmland");
    }

    @Test
    void oneLineLeadsIntoEveryRoomOfTheMoonStation() {
        AirBlueprint air = AirBlueprint.moonStation();
        everythingIsFloor(MOON, air.ducts());
        for (Spot spot : air.spots()) {
            everythingIsFloor(MOON, AirBlocks.base(spot.generator()));
            everythingIsFloor(MOON, spot.ducts());
            assertEquals(StationCanvas.AIR, MOON.get(spot.generator()));
            AirScanTest.Site site = AirSupplyTest.with(MOON, devices(air, spot));
            AirSupply.Devices devices = new AirSupplyTest.Devices(site, Set.of());
            assertEquals(Part.GENERATOR, devices.part(spot.generator()));

            BlockPos first = spot.ducts().getFirst();
            assertTrue(AirScan.neighbours(first).stream().anyMatch(devices::isBase), "not connected: " + spot);
            Set<BlockPos> line = line(devices, first);
            assertEquals(air.ducts().size() + spot.ducts().size(), line.size(), "in pieces: " + spot);
            assertTrue(line.size() < AirSupply.MAX_DUCTS / 2);

            assertEquals(
                    AirScan.Result.TIGHT,
                    AirScan.from(StationBlueprint.SPAWN, site).result());
            assertEquals(
                    Result.FOUND,
                    AirSupplyTest.supply(site, StationBlueprint.SPAWN).result());
        }
        // The line comes up in each of them, however many doors there may be one day
        for (BlockPos room :
                List.of(StationBlueprintTest.LAB, StationBlueprintTest.QUARTERS, StationBlueprintTest.GREENHOUSE)) {
            assertTrue(
                    air.ducts().stream()
                            .anyMatch(pos -> Math.abs(pos.x() - room.x()) <= StationBlueprint.ROOM_HALF
                                    && Math.abs(pos.z() - room.z()) <= StationBlueprint.ROOM_HALF
                                    && MOON.get(new BlockPos(pos.x(), 1, pos.z()))
                                            .equals(StationCanvas.AIR)),
                    room.toString());
        }
    }

    @Test
    void withoutDevicesTheStationHasNoAir() {
        assertEquals(
                Result.NONE,
                AirSupplyTest.supply(AirScanTest.moon(), StationBlueprint.SPAWN).result());
    }

    @ParameterizedTest
    @CsvSource({"1, 0, 0", "-1, 0, 4", "0, -1, -5", "0, 1, 2", "1, 0, 9", "-1, 0, -9"})
    void ductsLeadIntoTheTunnelPastItsDoor(int dx, int dz, int rise) {
        int distance = TunnelBlueprintTest.DISTANCE;
        Map<BlockPos, String> tunnel =
                TunnelBlueprint.create(dx * distance, dz * distance, rise).orElseThrow();
        Map<BlockPos, String> building = new HashMap<>(MOON);
        building.putAll(tunnel);
        AirBlueprint station = AirBlueprint.moonStation();
        // The tunnel is also built after them, only where nothing has changed
        assertTrue(station.ducts().stream().noneMatch(tunnel::containsKey));

        AirBlueprint air = AirBlueprint.tunnel(TunnelBlueprint.direction(dx * distance, dz * distance));
        everythingIsFloor(building, air.ducts());
        int door = distance - PadBlueprint.PAD_RADIUS - 1;
        BlockPos inside = new BlockPos(dx * (door - 1), rise + 1, dz * (door - 1));
        Map<BlockPos, String> devices = devices(station, station.spots().getFirst());
        AirScanTest.Site site = AirSupplyTest.with(building, devices);
        assertEquals(Result.NONE, AirSupplyTest.supply(site, inside).result());
        air.ducts().forEach(pos -> site.blocks.put(pos, AirSupplyTest.DUCT));
        assertEquals(Result.FOUND, AirSupplyTest.supply(site, inside).result());
    }

    @Test
    void theStationOnMarsHasItsGeneratorInTheDome() {
        AirBlueprint air = AirBlueprint.marsStation();
        Map<BlockPos, String> mars = PadBlueprint.station().blocks();
        assertEquals(
                Result.NONE,
                AirSupplyTest.supply(new AirScanTest.Site(mars), PadBlueprint.STATION_SPAWN)
                        .result());
        for (Spot spot : air.spots()) {
            everythingIsFloor(mars, AirBlocks.base(spot.generator()));
            assertEquals(StationCanvas.AIR, mars.get(spot.generator()));
            for (BlockPos used : List.of(
                    PadBlueprint.STATION_SPAWN,
                    PadBlueprint.STATION_LEADER,
                    PadBlueprint.STATION_SHOP,
                    PadBlueprint.STATION_BUYER)) {
                assertFalse(used.equals(spot.generator()));
            }
            AirScanTest.Site site = AirSupplyTest.with(mars, devices(air, spot));
            assertEquals(
                    Result.FOUND,
                    AirSupplyTest.supply(site, PadBlueprint.STATION_SPAWN).result());
        }
    }
}
