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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import de.datenente.cyberente.space.moon.station.StationMarker.Entry;
import de.datenente.cyberente.space.moon.station.StationMarker.Version;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import org.bukkit.World;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class StorageRoomTest {

    private static final Set<String> FREE = Set.of("air", "stone_button", "light_blue_carpet");

    private static StorageRoom room(boolean isMoon) {
        return isMoon ? StorageRoom.MOON : StorageRoom.MARS;
    }

    private static Map<BlockPos, String> station(boolean isMoon) {
        return isMoon ? StationBlueprint.create() : PadBlueprint.station().blocks();
    }

    private static BlockPos spawn(boolean isMoon) {
        return isMoon ? StationBlueprint.SPAWN : PadBlueprint.STATION_SPAWN;
    }

    private static List<BlockPos> chests(StorageRoom room) {
        List<BlockPos> chests = new ArrayList<>(room.ownChests());
        chests.add(room.stationChest());
        chests.add(room.enderChest());
        return chests;
    }

    private static List<BlockPos> all(Map<BlockPos, String> station, String name) {
        return station.keySet().stream()
                .filter(pos -> StationBlueprintTest.name(station.get(pos)).equals(name))
                .toList();
    }

    /** Where somebody can walk from the spawn, two blocks high and without opening a door. */
    private static Set<BlockPos> way(Map<BlockPos, String> station, BlockPos from) {
        Set<BlockPos> way = new HashSet<>(Set.of(from));
        List<BlockPos> next = List.of(from);
        while (!next.isEmpty()) {
            next = next.stream()
                    .flatMap(pos -> sides(pos).stream())
                    .filter(pos -> isFree(station, pos) && isFree(station, pos.up(1)))
                    .filter(way::add)
                    .toList();
        }
        return way;
    }

    private static List<BlockPos> sides(BlockPos pos) {
        return List.of(
                pos.plus(new BlockPos(1, 0, 0)),
                pos.plus(new BlockPos(-1, 0, 0)),
                pos.plus(new BlockPos(0, 0, 1)),
                pos.plus(new BlockPos(0, 0, -1)));
    }

    private static boolean isFree(Map<BlockPos, String> station, BlockPos pos) {
        String block = station.get(pos);
        return block != null && FREE.contains(StationBlueprintTest.name(block));
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void eachKindOfChestIsThere(boolean isMoon) {
        Map<BlockPos, String> station = station(isMoon);
        StorageRoom room = room(isMoon);
        assertEquals(List.of(room.stationChest()), all(station, "trapped_chest"));
        assertEquals(List.of(room.enderChest()), all(station, "ender_chest"));
        Set<BlockPos> own = new HashSet<>(room.ownChests());
        if (isMoon) own.add(StationBlueprint.STARTER_CHEST);
        assertEquals(own, new HashSet<>(all(station, "chest")));
    }

    /** They can be opened, and nothing floats. */
    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void everyChestCanBeReachedAndStandsOnTheFloor(boolean isMoon) {
        Map<BlockPos, String> station = station(isMoon);
        Set<BlockPos> way = way(station, spawn(isMoon));
        for (BlockPos chest : chests(room(isMoon))) {
            assertEquals(StationCanvas.AIR, station.get(chest.up(1)), "closed: " + chest);
            assertTrue(!station.get(chest.up(-1)).equals(StationCanvas.AIR), "floats: " + chest);
            String block = station.get(chest);
            String facing = block.replaceFirst(".*facing=(\\w+).*", "$1");
            BlockPos front = chest.plus(
                    switch (facing) {
                        case "north" -> new BlockPos(0, 0, -1);
                        case "south" -> new BlockPos(0, 0, 1);
                        case "west" -> new BlockPos(-1, 0, 0);
                        default -> new BlockPos(1, 0, 0);
                    });
            assertTrue(way.contains(front), "nobody gets in front of " + chest);
        }
    }

    /** Also what is piled up in the corner. */
    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void nothingFloatsInTheRoom(boolean isMoon) {
        Map<BlockPos, String> station = station(isMoon);
        BlockPos middle = room(isMoon).middle();
        for (int x = -3; x <= 3; x++) {
            for (int z = -3; z <= 3; z++) {
                for (int y = 1; y < 5; y++) {
                    BlockPos pos = middle.plus(new BlockPos(x, y, z));
                    if (isFree(station, pos)) continue;
                    assertFalse(isFree(station, pos.up(-1)), "floats: " + pos);
                }
                assertTrue(station.containsKey(middle.plus(new BlockPos(x, -1, z))));
            }
        }
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void theStationIsTightWithIt(boolean isMoon) {
        Set<BlockPos> air = RoomCheck.air(station(isMoon), spawn(isMoon)).orElseThrow();
        assertTrue(air.contains(room(isMoon).middle().up(1)));
    }

    /** The own chests and the one for all near the door, the ender chest at the other end. */
    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void theEnderChestIsAtTheOtherEnd(boolean isMoon) {
        StorageRoom room = room(isMoon);
        BlockPos entrance = isMoon
                ? new BlockPos(0, 1, StationBlueprint.CORRIDOR_END)
                : new BlockPos(0, 1, PadBlueprint.DOME_Z - PadBlueprint.DOME_RADIUS);
        assertTrue(distance(entrance, room.middle()) < 16);
        BlockPos other = isMoon
                ? new BlockPos(0, 1, -StationBlueprint.GREENHOUSE_DISTANCE - StationBlueprint.GREENHOUSE_RADIUS)
                : new BlockPos(0, 1, PadBlueprint.DOME_Z + PadBlueprint.DOME_RADIUS);
        assertTrue(distance(other, room.enderChest()) < 5);
    }

    private static double distance(BlockPos one, BlockPos other) {
        return Math.hypot(one.x() - other.x(), one.z() - other.z());
    }

    /** What the room replaces is wall, floor and roof of the station, so old and new ones work the same. */
    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void personsAndDevicesKeepTheirPlaces(boolean isMoon) {
        Map<BlockPos, String> station = station(isMoon);
        List<BlockPos> places = new ArrayList<>(
                isMoon
                        ? List.of(StationBlueprint.LEADER, StationBlueprint.SHOP, StationBlueprint.BUYER)
                        : List.of(PadBlueprint.STATION_LEADER, PadBlueprint.STATION_SHOP, PadBlueprint.STATION_BUYER));
        AirBlueprint air = isMoon ? AirBlueprint.moonStation() : AirBlueprint.marsStation();
        air.spots().forEach(spot -> places.add(spot.generator()));
        places.addAll(isMoon ? StationBench.MOON : StationBench.MARS);
        for (BlockPos place : places) {
            assertTrue(isFree(station, place) && isFree(station, place.up(1)), "taken: " + place);
        }
        chests(room(isMoon)).forEach(chest -> assertFalse(places.contains(chest)));
    }

    /** Wings begin at these doors. */
    @Test
    void theWaysToTheWingsStayFree() {
        for (int z = 5; z <= 7; z++) {
            assertFalse(StorageRoom.MARS.enderChest().equals(new BlockPos(1, 1, PadBlueprint.DOME_Z + z)));
        }
        for (StationWing wing : StationWing.MOON) {
            for (StationWing.Place place : wing.places()) free(StorageRoom.MOON, place);
        }
        for (StationWing wing : StationWing.MARS) {
            for (StationWing.Place place : wing.places()) free(StorageRoom.MARS, place);
        }
    }

    private static void free(StorageRoom room, StationWing.Place place) {
        for (BlockPos pos : place.blocks().keySet()) {
            assertFalse(room.contains(pos), "a wing in the room: " + pos);
            assertFalse(room.enderChest().equals(pos), "a wing at the ender chest");
        }
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void onlyNewStationsHaveTheRoom(boolean isMoon) {
        BlockPos inside = room(isMoon).middle().up(1);
        Entry before = new Entry(new StationSite(0, 0, true), 64, true, Version.WITHOUT_STORAGE_ROOM);
        Entry now = new Entry(new StationSite(0, 0, true), 64, true);
        assertTrue(rooms(isMoon, now).test(inside));
        assertFalse(rooms(isMoon, before).test(inside));
        Map<BlockPos, String> old = isMoon
                ? StationBlueprint.create(false)
                : PadBlueprint.station(false).blocks();
        assertFalse(old.containsKey(inside.plus(new BlockPos(2, 0, 0))));
        assertTrue(all(old, "trapped_chest").isEmpty());
    }

    private static Predicate<BlockPos> rooms(boolean isMoon, Entry station) {
        return (isMoon ? StationLayout.moon(station) : StationLayout.mars(station)).rooms();
    }

    /** Worlds from before remember their station with a 1. */
    @Test
    void theWorldRemembersHowItsStationWasBuilt() {
        World world = mock();
        PersistentDataContainer data = mock();
        when(world.getPersistentDataContainer()).thenReturn(data);
        int[][] saved = {null};
        when(data.get(any(), eq(PersistentDataType.INTEGER_ARRAY))).thenAnswer(call -> saved[0]);
        doAnswer(call -> saved[0] = call.getArgument(2))
                .when(data)
                .set(any(), eq(PersistentDataType.INTEGER_ARRAY), any());
        StationMarker marker = new StationMarker("moon_station");

        saved[0] = new int[] {5, 60, -7, 1, 1};
        Entry before = marker.read(world).orElseThrow();
        assertTrue(before.done());
        assertFalse(before.hasStorageRoom());
        marker.write(world, before);
        assertEquals(1, saved[0][4]);

        // Half built by an older version: it goes on as it began
        saved[0] = new int[] {5, 60, -7, 1, 0};
        Entry half = marker.read(world).orElseThrow();
        assertFalse(half.done());
        marker.write(world, half.finished());
        Entry after = marker.read(world).orElseThrow();
        assertTrue(after.done());
        assertEquals(Version.SMALL, after.version());

        Entry large = new Entry(new StationSite(5, -7, true), 60, false);
        marker.write(world, large);
        assertEquals(large, marker.read(world).orElseThrow());
        marker.write(world, large.finished());
        assertEquals(Version.LARGE, marker.read(world).orElseThrow().version());
        assertTrue(marker.read(world).orElseThrow().done());
    }
}
