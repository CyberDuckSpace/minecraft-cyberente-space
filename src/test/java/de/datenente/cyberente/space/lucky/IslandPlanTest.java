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
package de.datenente.cyberente.space.lucky;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.datenente.cyberente.space.moon.station.BlockPos;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.bukkit.Material;
import org.junit.jupiter.api.Test;

class IslandPlanTest {

    private static final int CELLS = 12;
    private static final List<Long> SEEDS = List.of(1L, 42L, -7_000_000_000L);

    @Test
    void islandsAreTheSameEveryTime() {
        for (long seed : SEEDS) {
            Island island = new IslandPlan(seed).at(1, 0).orElseThrow();
            assertEquals(island, new IslandPlan(seed).at(1, 0).orElseThrow());
            assertEquals(island.blocks(), island.blocks());
        }
    }

    @Test
    void everyIslandHasGroundAndALuckyBlockOnIt() {
        for (Island island : islands()) {
            Map<BlockPos, Material> blocks = island.blocks();
            List<BlockPos> lucky = blocks.entrySet().stream()
                    .filter(block -> block.getValue() == LuckyItem.BLOCK)
                    .map(Map.Entry::getKey)
                    .toList();
            assertFalse(lucky.isEmpty(), island.toString());
            for (BlockPos pos : lucky) {
                assertTrue(blocks.containsKey(pos.up(-1)), "in the air: " + pos);
                assertFalse(blocks.containsKey(pos.up(1)), "covered: " + pos);
            }
        }
    }

    @Test
    void islandsNeitherTouchEachOtherNorTheStart() {
        for (long seed : SEEDS) {
            Map<BlockPos, Island> owners = new HashMap<>();
            for (Island island : islands(seed)) {
                for (BlockPos pos : island.blocks().keySet()) {
                    assertFalse(StartIsland.isNear(pos.x(), pos.z()), island + " reaches the start");
                    Island other = owners.putIfAbsent(new BlockPos(pos.x(), 0, pos.z()), island);
                    assertTrue(other == null || other == island, island + " touches " + other);
                }
            }
        }
    }

    @Test
    void theFourNextIslandsAreAlwaysThereAndInReachOfABridge() {
        for (long seed = 0; seed < 200; seed++) {
            IslandPlan plan = new IslandPlan(seed);
            for (int[] cell : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                BlockPos top = plan.at(cell[0], cell[1]).orElseThrow().top();
                double gap = Math.hypot(top.x(), top.z()) - StartIsland.RADIUS;
                assertTrue(gap > 0 && gap < IslandPlan.CELL, "gap " + gap);
            }
        }
    }

    /** Every chunk gets all blocks that are in it, whatever islands they belong to. */
    @Test
    void noIslandIsCutOffAtTheEdgeOfAChunk() {
        for (Island island : islands()) {
            for (BlockPos pos : island.blocks().keySet()) {
                assertTrue(new IslandPlan(42).in(pos.x() >> 4, pos.z() >> 4).contains(island), island + " at " + pos);
            }
        }
    }

    private static List<Island> islands() {
        return islands(42);
    }

    private static List<Island> islands(long seed) {
        IslandPlan plan = new IslandPlan(seed);
        List<Island> islands = new ArrayList<>();
        for (int x = -CELLS; x <= CELLS; x++) {
            for (int z = -CELLS; z <= CELLS; z++) plan.at(x, z).ifPresent(islands::add);
        }
        return islands;
    }
}
