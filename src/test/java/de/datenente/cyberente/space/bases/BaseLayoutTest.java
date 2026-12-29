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
package de.datenente.cyberente.space.bases;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.datenente.cyberente.space.missions.Planet;
import de.datenente.cyberente.space.moon.station.BlockPos;
import de.datenente.cyberente.space.moon.station.RoomCheck;
import de.datenente.cyberente.space.moon.station.Terrain;
import de.datenente.cyberente.space.moon.station.Turn;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class BaseLayoutTest {

    private static final List<BlockPos> SIDES =
            List.of(new BlockPos(1, 0, 0), new BlockPos(-1, 0, 0), new BlockPos(0, 0, 1), new BlockPos(0, 0, -1));

    private static final Set<String> ON_THE_WAY = Set.of("air", "stone_button", "wheat", "potatoes");

    private static Map<BlockPos, String> blocks(BaseLayout layout) {
        return layout.blocks(BasePlan.palette(Planet.MOON), false);
    }

    private static List<BlockPos> all(Map<BlockPos, String> blocks, String name) {
        return blocks.keySet().stream()
                .filter(pos -> Ruin.name(blocks.get(pos)).equals(name))
                .toList();
    }

    @ParameterizedTest
    @EnumSource(BaseLayout.class)
    void itIsTightAndHasAir(BaseLayout layout) {
        Map<BlockPos, String> blocks = blocks(layout);
        Set<BlockPos> air = RoomCheck.air(blocks, layout.arrival()).orElseThrow();
        assertTrue(RoomCheck.isSupplied(blocks, layout.arrival()));
        assertEquals(1, all(blocks, BaseLayout.GENERATOR).size());
        for (String furniture : List.of(
                "light_blue_bed", "chest", "trapped_chest", "ender_chest", "barrel", "crafting_table", "furnace")) {
            for (BlockPos pos : all(blocks, furniture)) {
                assertTrue(
                        air.contains(pos) || SIDES.stream().anyMatch(side -> air.contains(pos.plus(side))),
                        furniture + pos);
            }
        }
    }

    @ParameterizedTest
    @EnumSource(BaseLayout.class)
    void ithasBedsAndStorage(BaseLayout layout) {
        Map<BlockPos, String> blocks = blocks(layout);
        assertTrue(all(blocks, "light_blue_bed").size() >= 4);
        assertEquals(1, all(blocks, "chest").size());
        assertEquals(1, all(blocks, "trapped_chest").size());
        assertEquals(1, all(blocks, "ender_chest").size());
        assertEquals(1, all(blocks, "barrel").size());
        assertEquals(2, all(blocks, "iron_door").size());
        assertEquals(2, all(blocks, "stone_button").size());
        assertTrue(all(blocks, BaseLayout.DUCT).size() > 5);
        // Mars has other colours
        assertTrue(all(layout.blocks(BasePlan.palette(Planet.MARS), false), "light_blue_bed")
                .isEmpty());
    }

    /** From the arrival to every bed, chest and workbench. */
    @ParameterizedTest
    @EnumSource(BaseLayout.class)
    void everythingCanBeReached(BaseLayout layout) {
        Map<BlockPos, String> blocks = blocks(layout);
        Set<BlockPos> way = new HashSet<>(Set.of(layout.arrival()));
        List<BlockPos> next = List.of(layout.arrival());
        while (!next.isEmpty()) {
            next = next.stream()
                    .flatMap(pos -> SIDES.stream().map(pos::plus))
                    .filter(pos -> isFree(blocks, pos) && isFree(blocks, pos.up(1)))
                    .filter(way::add)
                    .toList();
        }
        for (String name : List.of(
                "light_blue_bed",
                "chest",
                "trapped_chest",
                "ender_chest",
                "barrel",
                "crafting_table",
                "furnace",
                "crafter")) {
            for (BlockPos pos : all(blocks, name)) {
                boolean isPart = blocks.get(pos).contains("part=head");
                assertTrue(isPart || SIDES.stream().anyMatch(side -> way.contains(pos.plus(side))), name + " " + pos);
            }
        }
        // Chests do not open under a block
        for (String chest : List.of("chest", "trapped_chest", "ender_chest")) {
            all(blocks, chest).forEach(pos -> assertEquals("air", blocks.get(pos.up(1))));
        }
    }

    private static boolean isFree(Map<BlockPos, String> blocks, BlockPos pos) {
        return ON_THE_WAY.contains(Ruin.name(blocks.getOrDefault(pos, "stone")));
    }

    @ParameterizedTest
    @EnumSource(BaseLayout.class)
    void itFitsOnItsGround(BaseLayout layout) {
        for (Planet planet : Planet.values()) {
            for (Turn turn : Turn.ALL) {
                BasePlan plan = BasePlan.of(planet, layout, turn, false);
                for (BlockPos pos : plan.blocks().keySet()) {
                    assertTrue(Math.hypot(pos.x(), pos.z()) <= BasePlan.RADIUS, pos.toString());
                    assertTrue(pos.y() >= -1 && pos.y() <= 12, pos.toString());
                }
                assertTrue(RoomCheck.air(plan.blocks(), plan.arrival()).isPresent());
                assertTrue(plan == BasePlan.of(planet, layout, turn, false), "made only once");
            }
        }
    }

    // region Ruins
    @ParameterizedTest
    @EnumSource(BaseLayout.class)
    void ruinsAreBrokenAndEachIsDifferent(BaseLayout layout) {
        Map<BlockPos, String> whole = blocks(layout);
        Set<Map<BlockPos, String>> different = new HashSet<>();
        for (long seed = 0; seed < 50; seed++) {
            Ruin ruin = Ruin.of(whole, seed);
            assertEquals(ruin, Ruin.of(whole, seed), "the same after a restart");
            different.add(ruin.blocks());
            assertEquals(whole.keySet(), ruin.blocks().keySet());
            assertTrue(RoomCheck.air(ruin.blocks(), layout.arrival()).isEmpty(), "holes: " + seed);
            assertTrue(all(ruin.blocks(), "ender_chest").isEmpty());
            assertTrue(all(ruin.blocks(), "cobweb").size() > 0, layout + " " + seed);
            assertTrue(all(ruin.blocks(), "white_concrete").size()
                    > all(whole, "white_concrete").size() / 3);
            assertFalse(ruin.blocks().containsValue("farmland[moisture=7]"));
        }
        assertEquals(50, different.size());
    }

    @ParameterizedTest
    @EnumSource(BaseLayout.class)
    void ruinsHaveLootInEveryChest(BaseLayout layout) {
        int generators = 0;
        for (long seed = 0; seed < 200; seed++) {
            Ruin ruin = Ruin.of(blocks(layout), seed);
            assertTrue(ruin.chests().size() == 1 || ruin.chests().size() == 2);
            assertEquals(new HashSet<>(ruin.chests()), new HashSet<>(all(ruin.blocks(), "chest")));
            assertTrue(ruin.chests().contains(ruin.coins()));
            assertEquals(
                    all(ruin.blocks(), BaseLayout.GENERATOR).size(),
                    ruin.generator().isPresent() ? 1 : 0);
            if (ruin.generator().isPresent()) generators++;
        }
        assertTrue(generators > 20 && generators < 180, "" + generators);
    }

    /** A bed has two halves, and nothing hangs in the air. */
    @ParameterizedTest
    @EnumSource(BaseLayout.class)
    void whatIsLeftOfTheFurnitureStands(BaseLayout layout) {
        for (long seed = 0; seed < 100; seed++) {
            Map<BlockPos, String> ruin = Ruin.of(blocks(layout), seed).blocks();
            long heads = ruin.values().stream()
                    .filter(block -> block.contains("part=head"))
                    .count();
            long feet = ruin.values().stream()
                    .filter(block -> block.contains("part=foot"))
                    .count();
            assertEquals(heads, feet);
            for (String name : List.of("quartz_pillar", "furnace", "crafting_table", "bookshelf")) {
                for (BlockPos pos : all(ruin, name)) assertNotEquals("air", ruin.get(pos.up(-1)), name + pos + seed);
            }
        }
    }
    // endregion

    @Test
    void thePadLiesOnFlatGroundInFrontOfTheBase() {
        for (BaseLayout layout : BaseLayout.values()) {
            for (Turn turn : Turn.ALL) {
                BasePlan plan = BasePlan.of(Planet.MARS, layout, turn, true);
                Terrain ground = BasePlan.terrain(Planet.MARS, layout, turn, true);
                for (BlockPos pos : plan.blocks().keySet()) {
                    assertTrue(ground.area().distance(pos.x(), pos.z()) <= 0, layout + " " + turn + " " + pos);
                }
                Map<BlockPos, String> without =
                        BasePlan.of(Planet.MARS, layout, turn, false).blocks();
                assertTrue(plan.blocks().entrySet().containsAll(without.entrySet()), "the base stays as it is");
                assertEquals("sea_lantern", plan.blocks().get(turn.place(layout.pad())));
            }
        }
    }

    @Test
    void theCoinsAreRoundAndNotTooMany() {
        Set<Integer> amounts = new HashSet<>();
        for (long seed = 0; seed < 1_000; seed++) amounts.add(BaseLoot.amount(seed));
        assertEquals(10, amounts.size());
        assertTrue(amounts.contains(BaseLoot.MIN_COINS) && amounts.contains(BaseLoot.MAX_COINS));
        assertTrue(amounts.stream().allMatch(amount -> amount % 10 == 0));
    }
}
