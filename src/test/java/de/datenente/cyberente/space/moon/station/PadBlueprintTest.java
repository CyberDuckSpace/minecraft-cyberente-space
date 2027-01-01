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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.bukkit.Material;
import org.junit.jupiter.api.Test;

class PadBlueprintTest {

    static final PadBlueprint.Building PAD = PadBlueprint.pad();
    static final PadBlueprint.Building STATION = PadBlueprint.station();

    /** Half the width of a UFO, with some room. */
    static final int UFO = 3;

    @Test
    void everythingIsInsideTheLevelledArea() {
        inside(PAD, LandingPads.MOON_TERRAIN);
        inside(STATION, LandingPads.MARS_TERRAIN);
    }

    static void inside(PadBlueprint.Building building, Terrain terrain) {
        building.blocks().keySet().forEach(pos -> assertTrue(terrain.isFlat(pos.x(), pos.z()), pos.toString()));
    }

    @Test
    void everyMaterialExistsAndMarsHasNoEndStone() {
        for (PadBlueprint.Building building : new PadBlueprint.Building[] {PAD, STATION}) {
            building.blocks().values().forEach(block -> {
                String name = StationBlueprintTest.name(block).toUpperCase(Locale.ROOT);
                assertNotNull(Material.getMaterial(name), block);
            });
        }
        assertFalse(STATION.blocks().containsValue(StationCanvas.FOUNDATION));
    }

    @Test
    void aUfoFitsOnEveryLandingPlace() {
        fits(PAD);
        fits(STATION);
    }

    static void fits(PadBlueprint.Building building) {
        Map<BlockPos, String> blocks = building.blocks();
        assertEquals(5, building.landing().size());
        for (BlockPos place : building.landing()) {
            for (int dx = -UFO; dx <= UFO; dx++) {
                for (int dz = -UFO; dz <= UFO; dz++) {
                    int x = place.x() + dx;
                    int z = place.z() + dz;
                    assertTrue(blocks.containsKey(new BlockPos(x, 0, z)), "no floor at " + x + " " + z);
                    for (int y = 1; y < 40; y++) {
                        assertFalse(blocks.containsKey(new BlockPos(x, y, z)), "in the way: " + x + " " + y + " " + z);
                    }
                }
            }
        }
    }

    /** By warp, also while UFOs are parked on all places. */
    @Test
    void whoArrivesWithoutAUfoStandsFreeBesideTheUfos() {
        BlockPos arrival = PadBlueprint.PAD_ARRIVAL;
        assertTrue(PAD.blocks().containsKey(new BlockPos(arrival.x(), 0, arrival.z())), "no floor");
        for (int y = 1; y < 40; y++) {
            assertFalse(PAD.blocks().containsKey(new BlockPos(arrival.x(), y, arrival.z())), "in the way at " + y);
        }
        for (BlockPos ufo : PAD.landing()) {
            double distance = Math.hypot(ufo.x() - arrival.x(), ufo.z() - arrival.z());
            assertTrue(distance > UFO + 2, "too near to " + ufo);
        }
    }

    @Test
    void theMissionLeaderStandsFreeInTheDome() {
        BlockPos leader = PadBlueprint.STATION_LEADER;
        assertTrue(StationRooms.inMarsStation(leader));
        for (int y = 0; y < 2; y++) {
            BlockPos body = new BlockPos(leader.x(), leader.y() + y, leader.z());
            assertEquals(StationCanvas.AIR, STATION.blocks().get(body));
        }
        String floor = STATION.blocks().get(new BlockPos(leader.x(), 0, leader.z()));
        assertFalse(floor.equals(StationCanvas.AIR));
    }

    @Test
    void theShopkeeperStandsFreeInTheDomeAwayFromTheLeader() {
        BlockPos leader = PadBlueprint.STATION_LEADER;
        for (BlockPos shop : List.of(PadBlueprint.STATION_SHOP, PadBlueprint.STATION_BUYER)) {
            assertTrue(StationRooms.inMarsStation(shop));
            assertEquals(StationCanvas.AIR, STATION.blocks().get(shop));
            assertEquals(StationCanvas.AIR, STATION.blocks().get(new BlockPos(shop.x(), shop.y() + 1, shop.z())));
            assertEquals("smooth_quartz", STATION.blocks().get(new BlockPos(shop.x(), 0, shop.z())));
            assertTrue(Math.hypot(shop.x() - leader.x(), shop.z() - leader.z()) > 6);
            // The way from the door to the middle
            assertTrue(Math.abs(shop.x()) > 2);
        }
    }

    @Test
    void thereIsRoomForTheMarkersOverTheHeads() {
        for (BlockPos person :
                List.of(PadBlueprint.STATION_LEADER, PadBlueprint.STATION_SHOP, PadBlueprint.STATION_BUYER)) {
            assertEquals(StationCanvas.AIR, STATION.blocks().get(person.up(2)), person.toString());
        }
    }

    @Test
    void theDomeHasRoomForTheSpawnAndADoor() {
        BlockPos spawn = PadBlueprint.STATION_SPAWN;
        assertEquals(StationCanvas.AIR, STATION.blocks().get(spawn));
        assertEquals(StationCanvas.AIR, STATION.blocks().get(new BlockPos(spawn.x(), spawn.y() + 1, spawn.z())));
        // From the pad through the door to the spawn
        for (int z = PadBlueprint.STATION_PAD_Z + PadBlueprint.PAD_RADIUS; z < spawn.z(); z++) {
            String block = STATION.blocks().getOrDefault(new BlockPos(0, 1, z), StationCanvas.AIR);
            assertTrue(block.equals(StationCanvas.AIR) || block.startsWith("iron_door"), z + " " + block);
        }
    }
}
