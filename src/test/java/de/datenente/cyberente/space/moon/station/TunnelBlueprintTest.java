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

import de.datenente.cyberente.space.moon.station.AirScan.Kind;
import de.datenente.cyberente.space.moon.station.AirScan.Result;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import org.bukkit.Material;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class TunnelBlueprintTest {

    static final int DISTANCE =
            LandingPads.besides(new StationSite(0, 0, true), false).getFirst().x();

    static AirScanTest.Site site(int x, int z, int rise) {
        Map<BlockPos, String> blocks = new HashMap<>(StationBlueprint.create());
        blocks.putAll(TunnelBlueprint.create(x, z, rise).orElseThrow());
        return new AirScanTest.Site(blocks);
    }

    /** In all directions, level, up and down, near and far. */
    @ParameterizedTest
    @CsvSource({"1, 0, 0", "-1, 0, 4", "0, -1, -5", "0, 1, 2", "1, 0, 9", "-1, 0, -9"})
    void theTunnelIsTightBetweenItsDoors(int dx, int dz, int rise) {
        for (int distance : new int[] {DISTANCE, 120}) {
            AirScanTest.Site site = site(dx * distance, dz * distance, rise);
            int door = distance - PadBlueprint.PAD_RADIUS - 1;
            BlockPos inside = new BlockPos(dx * (door - 1), rise + 1, dz * (door - 1));
            AirScan.Found tunnel = AirScan.from(inside, site);
            assertEquals(Result.TIGHT, tunnel.result());
            assertFalse(tunnel.inside().contains(StationBlueprint.SPAWN));
            assertEquals(Kind.DOOR, site.kind(new BlockPos(dx * door, rise + 1, dz * door)));
            // The way on is free on both sides
            assertEquals(Kind.OPEN, site.kind(new BlockPos(dx * (door + 1), rise + 1, dz * (door + 1))));
            // The station is as tight as before
            assertEquals(
                    Result.TIGHT, AirScan.from(StationBlueprint.SPAWN, site).result());
        }
    }

    @Test
    void stairsLeadUpAndDown() {
        for (int rise : new int[] {5, -5}) {
            Map<BlockPos, String> blocks =
                    TunnelBlueprint.create(DISTANCE, 0, rise).orElseThrow();
            String facing = rise > 0 ? "facing=east" : "facing=west";
            long stairs = blocks.entrySet().stream()
                    .filter(entry -> entry.getKey().z() == 0)
                    .filter(entry -> entry.getValue().startsWith("smooth_quartz_stairs[" + facing))
                    .count();
            assertEquals(5, stairs);
        }
    }

    /** A player on a step is almost two blocks high and still stands over the step before. */
    @ParameterizedTest
    @ValueSource(ints = {5, -5, 1, -1})
    void thereAreThreeFreeBlocksOverTheStairs(int rise) {
        Map<BlockPos, String> blocks = TunnelBlueprint.create(DISTANCE, 0, rise).orElseThrow();
        blocks.forEach((pos, block) -> {
            if (!block.startsWith("smooth_quartz_stairs")) return;
            for (int up = 1; up <= 3; up++) {
                assertEquals("air", blocks.get(new BlockPos(pos.x(), pos.y() + up, pos.z())), pos + " +" + up);
            }
        });
    }

    /** The rebuilding of older ones only touches the roof and the walls below it. */
    @Test
    void theHigherRoofOnlyChangesTheTop() {
        Map<BlockPos, String> old =
                TunnelBlueprint.createWithLowRoof(DISTANCE, 0, 5).orElseThrow();
        Map<BlockPos, String> changed =
                new HashMap<>(TunnelBlueprint.create(DISTANCE, 0, 5).orElseThrow());
        assertTrue(changed.keySet().containsAll(old.keySet()));
        changed.entrySet().removeAll(old.entrySet());
        // Five steps: the new roof and what was the old one, the walls stay below it
        assertEquals(5 * (StationCanvas.CORRIDOR_HALF_WIDTH * 2 + 1) + 5 * 3, changed.size());
        assertTrue(TunnelBlueprint.create(DISTANCE, 0, 0).equals(TunnelBlueprint.createWithLowRoof(DISTANCE, 0, 0)));
    }

    @Test
    void thereIsNoTunnelToElsewhereOrTooSteep() {
        assertTrue(TunnelBlueprint.create(DISTANCE, 10, 0).isEmpty());
        assertTrue(TunnelBlueprint.create(0, 0, 0).isEmpty());
        assertTrue(TunnelBlueprint.create(DISTANCE, 0, 40).isEmpty());
    }

    @Test
    void theStonecutterMakesWay() {
        Map<BlockPos, String> tunnel = TunnelBlueprint.create(DISTANCE, 0, 0).orElseThrow();
        assertEquals("air", tunnel.get(new BlockPos(38, 1, 0)));
        assertEquals(StationBlueprint.STONECUTTER, tunnel.get(TunnelBlueprint.STONECUTTER));
        assertEquals(StationBlueprint.STONECUTTER, StationBlueprint.create().get(TunnelBlueprint.STONECUTTER));
        assertEquals(
                "stonecutter[facing=west]",
                StationBlueprint.createWithOldLab(false).get(new BlockPos(38, 1, 0)));
        for (String block : tunnel.values()) {
            assertNotNull(Material.getMaterial(StationBlueprintTest.name(block).toUpperCase(Locale.ROOT)), block);
        }
    }
}
