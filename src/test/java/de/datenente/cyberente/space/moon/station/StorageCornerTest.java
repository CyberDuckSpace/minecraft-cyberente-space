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

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.bukkit.Material;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Stations from before there was a {@link StorageRoom}. */
class StorageCornerTest {

    private static StorageCorner corner(boolean isMoon) {
        return isMoon ? StorageCorner.MOON : StorageCorner.MARS;
    }

    private static Map<BlockPos, String> station(boolean isMoon) {
        return isMoon
                ? StationBlueprint.create(false)
                : PadBlueprint.station(false).blocks();
    }

    private static BlockPos up(BlockPos pos, int blocks) {
        return new BlockPos(pos.x(), pos.y() + blocks, pos.z());
    }

    private static Material type(Map<BlockPos, String> station, BlockPos pos) {
        return Material.matchMaterial(station.get(pos).replaceFirst("\\[.*", ""));
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void theLastOnesHaveChestsAndOneEnderChest(boolean isMoon) {
        Map<BlockPos, String> station = station(isMoon);
        corner(isMoon).chests().forEach((pos, chest) -> assertEquals(chest, station.get(pos)));
        List<BlockPos> ender = station.keySet().stream()
                .filter(pos -> type(station, pos) == Material.ENDER_CHEST)
                .toList();
        assertEquals(List.of(corner(isMoon).enderChests().getFirst()), ender);
    }

    /** They stand on a floor in the room and can be opened, also where only the second or third place is free. */
    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void everyPlaceIsFreeFloorInTheRoom(boolean isMoon) {
        Map<BlockPos, String> station = station(isMoon);
        Set<BlockPos> places = new HashSet<>(corner(isMoon).chests().keySet());
        places.addAll(corner(isMoon).enderChests());
        assertEquals(5, places.size());
        BlockPos first = corner(isMoon).enderChests().getFirst();
        for (BlockPos pos : places) {
            boolean isSpare = !pos.equals(first) && !corner(isMoon).chests().containsKey(pos);
            if (isSpare) assertEquals(StationCanvas.AIR, station.get(pos), pos.toString());
            assertEquals(StationCanvas.AIR, station.get(up(pos, 1)), pos.toString());
            assertFalse(station.get(up(pos, -1)).equals(StationCanvas.AIR), pos.toString());
            assertTrue(isMoon ? StationRooms.inMoonStation(pos) : StationRooms.inMarsStation(pos), pos.toString());
        }
    }

    /** Both are put into stations from before, in any order. */
    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void theAirGeneratorHasOtherPlaces(boolean isMoon) {
        AirBlueprint air = isMoon ? AirBlueprint.moonStation() : AirBlueprint.marsStation();
        Set<BlockPos> taken = new HashSet<>(air.ducts());
        air.spots().forEach(spot -> {
            taken.add(spot.generator());
            taken.addAll(AirBlocks.base(spot.generator()));
            taken.addAll(spot.ducts());
        });
        Set<BlockPos> places = new HashSet<>(corner(isMoon).chests().keySet());
        places.addAll(corner(isMoon).enderChests());
        places.retainAll(taken);
        assertEquals(Set.of(), places);
    }

    // region Stations from before
    private static Map<BlockPos, String> missing(Map<BlockPos, Material> present) {
        return StationStorage.missing(StorageCorner.MOON, pos -> present.getOrDefault(pos, Material.AIR));
    }

    @Test
    void whatIsThereStays() {
        BlockPos chest = StorageCorner.MOON.chests().keySet().iterator().next();
        BlockPos ender = StorageCorner.MOON.enderChests().getFirst();
        Map<BlockPos, Material> present = new HashMap<>(Map.of(chest, Material.CHEST, ender, Material.FURNACE));
        Map<BlockPos, String> missing = missing(present);
        assertFalse(missing.containsKey(chest));
        assertFalse(missing.containsKey(ender));
        assertEquals(
                StorageCorner.MOON.enderChest(),
                missing.get(StorageCorner.MOON.enderChests().get(1)));
        assertEquals(2, missing.size());
    }

    @Test
    void oneEnderChestIsEnough() {
        Map<BlockPos, String> missing =
                missing(Map.of(StorageCorner.MOON.enderChests().getLast(), Material.ENDER_CHEST));
        assertEquals(StorageCorner.MOON.chests(), missing);
    }

    @Test
    void withoutAFreePlaceNothingIsReplaced() {
        Map<BlockPos, Material> present = new HashMap<>();
        StorageCorner.MOON.chests().keySet().forEach(pos -> present.put(pos, Material.STONE));
        StorageCorner.MOON.enderChests().forEach(pos -> present.put(pos, Material.STONE));
        assertTrue(missing(present).isEmpty());
    }
    // endregion
}
