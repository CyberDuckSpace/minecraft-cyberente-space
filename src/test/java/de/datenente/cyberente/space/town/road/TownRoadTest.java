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
package de.datenente.cyberente.space.town.road;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.datenente.cyberente.space.moon.station.Area;
import de.datenente.cyberente.space.moon.station.BlockPos;
import de.datenente.cyberente.space.moon.station.StationSite.ChunkPos;
import de.datenente.cyberente.space.town.road.RoadSearch.Column;
import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import org.bukkit.ChunkSnapshot;
import org.bukkit.Material;
import org.junit.jupiter.api.Test;

class TownRoadTest {

    private static final int GROUND = 64;
    private static final Column START = new Column(0, 0);
    private static final Column END = new Column(80, 10);

    private interface Blocks {
        Material at(int x, int y, int z);
    }

    private static final Blocks MEADOW =
            (x, y, z) -> y > GROUND ? Material.AIR : y == GROUND ? Material.GRASS_BLOCK : Material.DIRT;

    private static RoadLand land(Blocks blocks) {
        return land(blocks, column -> false);
    }

    private static RoadLand land(Blocks blocks, Predicate<Column> isTown) {
        Map<ChunkPos, ChunkSnapshot> chunks = new HashMap<>();
        BlockPos end = new BlockPos(END.x(), 0, END.z());
        for (ChunkPos pos : TownRoad.chunks(new BlockPos(0, 0, 0), List.of(end))) {
            chunks.put(pos, (ChunkSnapshot) Proxy.newProxyInstance(
                    TownRoadTest.class.getClassLoader(),
                    new Class<?>[] {ChunkSnapshot.class},
                    (proxy, method, args) ->
                            blocks.at((pos.x() << 4) + (int) args[0], (int) args[1], (pos.z() << 4) + (int) args[2])));
        }
        Set<Material> built = Set.of(Material.OAK_PLANKS, Material.FARMLAND);
        return new RoadLand(chunks, type -> !built.contains(type), column -> false, isTown, 0, 128);
    }

    private static List<Column> road(RoadLand land) {
        return RoadSearch.find(START, Set.of(END, new Column(90, 30)), land);
    }

    @Test
    void overAMeadowItIsShort() {
        RoadLand land = land(MEADOW);
        List<Column> road = road(land);
        assertEquals(START, road.getFirst());
        assertEquals(END, road.getLast());
        assertEquals(91, road.size());
        RoadPlan plan = RoadPlan.of(road, land);
        plan.way().keySet().forEach(pos -> assertEquals(GROUND, pos.y(), "only the ground changes"));
        assertTrue(plan.way().size() > 2 * road.size(), "it is wide");
        assertFalse(plan.lamps().isEmpty());
        plan.lamps()
                .keySet()
                .forEach(pos -> assertFalse(plan.way().containsKey(new BlockPos(pos.x(), GROUND, pos.z()))));
    }

    /** A wall with a house across the straight line. */
    @Test
    void itKeepsAwayFromWhatPlayersBuilt() {
        Blocks village = (x, y, z) -> {
            boolean isHouse = x >= 30 && x <= 40 && z >= -10 && z <= 22;
            return isHouse && y > GROUND - 2 && y < GROUND + 5 ? Material.OAK_PLANKS : MEADOW.at(x, y, z);
        };
        RoadLand land = land(village);
        List<Column> road = road(land);
        assertEquals(END, road.getLast());
        RoadPlan plan = RoadPlan.of(road, land);
        List.of(plan.way(), plan.lamps())
                .forEach(blocks -> blocks.keySet()
                        .forEach(pos -> assertFalse(
                                pos.x() > 25 && pos.x() < 45 && pos.z() > -15 && pos.z() < 27, "too close: " + pos)));
    }

    @Test
    void itGoesAroundACliffAndBridgesARiver() {
        Blocks river = (x, y, z) -> {
            if (x >= 20 && x <= 24) return y > GROUND ? Material.AIR : y > 60 ? Material.WATER : Material.SAND;
            boolean isCliff = x >= 50 && x <= 55 && z > -20;
            return isCliff && y <= GROUND + 6 ? Material.STONE : MEADOW.at(x, y, z);
        };
        RoadLand land = land(river);
        List<Column> road = road(land);
        assertEquals(END, road.getLast());
        assertTrue(road.stream().anyMatch(column -> column.x() == 52 && column.z() <= -20));
        RoadPlan plan = RoadPlan.of(road, land);
        assertTrue(plan.way().entrySet().stream()
                .filter(block -> block.getKey().x() >= 20 && block.getKey().x() <= 24)
                .allMatch(block -> block.getValue().startsWith("spruce_slab")
                        && block.getKey().y() == GROUND));
    }

    /** The straight line touches the edge of the town: its blocks belong to the blueprint. */
    @Test
    void itChangesNothingInTheTown() {
        int radius = 20;
        Area ground = Area.circle(END.x(), END.z() + radius + 1, radius);
        Column gate = new Column(END.x() - radius - 1, END.z() + radius + 1);
        RoadLand land = land(MEADOW, column -> ground.distance(column.x(), column.z()) <= 0);
        List<Column> road = RoadSearch.find(START, Set.of(END), land);
        assertEquals(END, road.getLast());
        RoadPlan plan = RoadPlan.of(road, land);
        RoadPlan side = RoadPlan.of(RoadSearch.find(START, Set.of(gate), land), land);
        assertFalse(side.way().isEmpty());
        for (RoadPlan each : List.of(plan, side)) {
            List.of(each.way(), each.lamps())
                    .forEach(blocks -> blocks.keySet()
                            .forEach(pos -> assertTrue(ground.distance(pos.x(), pos.z()) > 0, "in the town: " + pos)));
        }
    }

    /** After a restart in the middle the same road is found again. */
    @Test
    void aRoadThatIsHalfDoneIsFinished() {
        RoadPlan first = RoadPlan.of(road(land(MEADOW)), land(MEADOW));
        Blocks half = (x, y, z) -> {
            String placed = x < 40 ? first.way().get(new BlockPos(x, y, z)) : null;
            return placed == null ? MEADOW.at(x, y, z) : Material.matchMaterial(placed.split("\\[")[0]);
        };
        assertEquals(first.way(), RoadPlan.of(road(land(half)), land(half)).way());
    }

    @Test
    void withoutAWayThereIsNone() {
        Blocks walled = (x, y, z) -> x == 40 && y <= GROUND + 10 ? Material.STONE : MEADOW.at(x, y, z);
        RoadLand land = land(walled);
        assertTrue(road(land).isEmpty());
        assertTrue(RoadPlan.of(List.of(), land).way().isEmpty());
    }
}
