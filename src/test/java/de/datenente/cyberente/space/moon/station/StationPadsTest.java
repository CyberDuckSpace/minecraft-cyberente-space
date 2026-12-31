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

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class StationPadsTest {

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void onTheMoonItIsInFrontOfTheBench(boolean hasStorageRoom) {
        List<BlockPos> floors = StationPads.onMoon(StationBlueprint.create(hasStorageRoom));

        assertEquals(new BlockPos(31, 0, 5), floors.getFirst());
        assertTrue(floors.size() > 1, "no other place if players have changed the first one");
        assertClearOfAir(AirBlueprint.moonStation(), floors);
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void onMarsItIsInTheDome(boolean hasStorageRoom) {
        List<BlockPos> floors =
                StationPads.onMars(PadBlueprint.station(hasStorageRoom).blocks());

        assertEquals(new BlockPos(-2, 0, PadBlueprint.DOME_Z + 4), floors.getFirst());
        assertClearOfAir(AirBlueprint.marsStation(), floors);
    }

    /** Else the rooms could lose their air. */
    private static void assertClearOfAir(AirBlueprint air, List<BlockPos> floors) {
        Set<BlockPos> needed = new HashSet<>(air.ducts());
        air.spots().forEach(spot -> {
            needed.addAll(spot.ducts());
            needed.addAll(AirBlocks.base(spot.generator()));
        });
        assertTrue(floors.stream().noneMatch(needed::contains));
    }

    @Test
    void lampsAndWhatStandsSomewhereStay() {
        BlockPos beside = new BlockPos(0, 1, 0);
        Map<BlockPos, String> floor = Map.of(
                new BlockPos(0, 0, 0), "sea_lantern",
                new BlockPos(2, 0, 0), "light_gray_concrete",
                new BlockPos(3, 1, 0), "chest[facing=north]",
                new BlockPos(-3, 0, 0), "light_gray_concrete");

        List<BlockPos> floors = PadPlaces.near(floor, beside, List.of(beside));

        assertEquals(List.of(new BlockPos(-3, 0, 0)), floors);
        assertFalse(floors.contains(new BlockPos(2, 0, 0)), "nobody can stand beside the chest");
    }
}
