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
import de.datenente.cyberente.space.town.road.RoadSearch.Place;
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
        return new RoadLand(chunks, (x, z, type) -> !built.contains(type), isTown, 0, 128);
    }

    private static List<Place> road(RoadLand land) {
        return TownRoad.find(START, Set.of(END, new Column(90, 30)), land);
    }

    /** What is there once the road is laid. */
    private static Blocks laid(RoadPlan plan, Blocks blocks) {
        return (x, y, z) -> {
            String placed = plan.way().get(new BlockPos(x, y, z));
            return placed == null ? blocks.at(x, y, z) : Material.matchMaterial(placed.split("\\[")[0]);
        };
    }

    /** From the start to the end with steps of one block, each with something below and nothing in the way. */
    private static void assertWalkable(List<Place> road, Blocks laid) {
        assertEquals(START, road.getFirst().column());
        assertEquals(END, road.getLast().column());
        Place before = road.getFirst();
        for (Place place : road) {
            int x = place.column().x();
            int z = place.column().z();
            int away = Math.abs(x - before.column().x())
                    + Math.abs(z - before.column().z());
            assertTrue(away <= 1 && Math.abs(place.height() - before.height()) <= 1, before + " to " + place);
            assertTrue(laid.at(x, place.height(), z) != Material.AIR, "nothing below " + place);
            for (int up = 1; up <= RoadLand.HEAD_ROOM; up++) {
                assertEquals(Material.AIR, laid.at(x, place.height() + up, z), "over " + place);
            }
            before = place;
        }
    }

    @Test
    void overAMeadowItIsShort() {
        RoadLand land = land(MEADOW);
        List<Place> road = road(land);
        assertWalkable(road, MEADOW);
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
        List<Place> road = road(land);
        assertEquals(END, road.getLast().column());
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
        List<Place> road = road(land);
        assertEquals(END, road.getLast().column());
        assertTrue(road.stream().map(Place::column).anyMatch(column -> column.x() == 52 && column.z() <= -20));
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
        List<Place> road = TownRoad.find(START, Set.of(END), land);
        assertEquals(END, road.getLast().column());
        RoadPlan plan = RoadPlan.of(road, land);
        RoadPlan side = RoadPlan.of(TownRoad.find(START, Set.of(gate), land), land);
        assertFalse(side.way().isEmpty());
        for (RoadPlan each : List.of(plan, side)) {
            List.of(each.way(), each.lamps())
                    .forEach(blocks -> blocks.keySet()
                            .forEach(pos -> assertTrue(ground.distance(pos.x(), pos.z()) > 0, "in the town: " + pos)));
        }
    }

    /** What stands there is no work of players, however high the town lies above the station. */
    @Test
    void itReachesTheGateNextToAHouseOfTheTown() {
        Predicate<Column> isTown = column -> column.x() > END.x();
        Blocks house = (x, y, z) -> x > END.x() && y > GROUND ? Material.OAK_PLANKS : MEADOW.at(x, y, z);
        assertWalkable(road(land(house, isTown)), house);
        assertTrue(road(land(house)).isEmpty(), "too close to a house of a player");
    }

    /** From one edge of the known land to the other, too steep for anybody on foot. */
    @Test
    void whereNoWayLeadsUpACliffItIsCutAndRaised() {
        for (int high : new int[] {2, 7, 14}) {
            Blocks cliff = (x, y, z) -> MEADOW.at(x, x < 40 ? y : y - high, z);
            List<Place> up = road(land(cliff));
            assertWalkable(up, laid(RoadPlan.of(up, land(cliff)), cliff));
            Blocks down = (x, y, z) -> MEADOW.at(x, x < 40 ? y - high : y, z);
            List<Place> road = road(land(down));
            assertWalkable(road, laid(RoadPlan.of(road, land(down)), down));
        }
    }

    /**
     * Too little room for a straight ramp, and a lake around it: the ramp gets longer over the water, but never climbs on the
     * spot, which would be easier.
     */
    @Test
    void aRampInFrontOfACliffDoesNotCrossItself() {
        Blocks cliff = (x, y, z) -> {
            if (x >= 2) return MEADOW.at(x, y - 20, z);
            return y == GROUND && z != 0 ? Material.WATER : MEADOW.at(x, y, z);
        };
        RoadLand land = land(cliff);
        List<Place> road = road(land);
        assertWalkable(road, laid(RoadPlan.of(road, land), cliff));
        assertEquals(road.size(), road.stream().map(Place::column).distinct().count());
    }

    @Test
    void aGorgeGetsABridge() {
        Blocks gorge = (x, y, z) -> x < 38 || x > 44 ? MEADOW.at(x, y, z) : MEADOW.at(x, y + 7, z);
        RoadLand land = land(gorge);
        List<Place> road = road(land);
        RoadPlan plan = RoadPlan.of(road, land);
        assertWalkable(road, laid(plan, gorge));
        assertTrue(plan.way().containsValue("spruce_slab[type=top]"));
    }

    /** A cut is a step lower than the water beside it: that would flow into it. */
    @Test
    void itIsNotCutIntoTheGroundBesideWaterOrACellar() {
        Column column = new Column(40, 0);
        assertTrue(land(MEADOW).lowest(column) < GROUND - 8);
        Blocks pond = (x, y, z) -> x == 41 && z == 0 && y == GROUND - 1 ? Material.WATER : MEADOW.at(x, y, z);
        assertEquals(GROUND - 1, land(pond).lowest(column));
        Blocks cellar = (x, y, z) -> x == 43 && z == 0 && y == GROUND - 8 ? Material.OAK_PLANKS : MEADOW.at(x, y, z);
        assertEquals(GROUND - 3, land(cellar).lowest(column));
        Blocks house = (x, y, z) -> x == 44 && z == 0 && y == GROUND + 1 ? Material.OAK_PLANKS : MEADOW.at(x, y, z);
        assertTrue(land(house).at(column).isEmpty());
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
        Blocks mountain = (x, y, z) -> x == 40 && y <= GROUND + 40 ? Material.STONE : MEADOW.at(x, y, z);
        Blocks wall = (x, y, z) -> x == 40 && y == GROUND + 1 ? Material.OAK_PLANKS : MEADOW.at(x, y, z);
        for (Blocks blocks : List.of(mountain, wall))
            assertTrue(road(land(blocks)).isEmpty());
        assertTrue(RoadPlan.of(List.of(), land(wall)).way().isEmpty());
    }

    /** Also where it leads over water. */
    @Test
    void aBridgeThatIsHalfDoneStaysABridge() {
        Blocks river = (x, y, z) -> x >= 20 && x <= 30 && y == GROUND ? Material.WATER : MEADOW.at(x, y, z);
        RoadPlan first = RoadPlan.of(road(land(river)), land(river));
        Blocks half = (x, y, z) -> (x < 25 ? laid(first, river) : river).at(x, y, z);
        assertEquals(first.way(), RoadPlan.of(road(land(half)), land(half)).way());
    }
}
