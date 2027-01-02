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

import de.datenente.cyberente.space.missions.Planet;
import de.datenente.cyberente.space.moon.laser.MoonLasers;
import de.datenente.cyberente.space.moon.station.StationMarker.Version;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Stream;
import org.bukkit.Material;
import org.bukkit.block.BlockFace;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** The large stations: everything that looks for its place in a station finds it where it was in the small ones. */
class StationLayoutTest {

    private static final Set<String> NO_WALL = Set.of(
            "air", "wheat", "carrots", "potatoes", "beetroots", "stone_button", "ladder", "amethyst_cluster", "water");

    private static StationLayout large(boolean isMoon) {
        return layout(isMoon, Version.LARGE);
    }

    private static StationLayout layout(boolean isMoon, Version version) {
        return isMoon ? StationLayout.moon(version) : StationLayout.mars(version);
    }

    private static String name(StationLayout layout, BlockPos pos) {
        return StationBlueprintTest.name(layout.blocks().getOrDefault(pos, "nothing"));
    }

    private static BlockPos spawn(boolean isMoon) {
        return isMoon ? StationBlueprint.SPAWN : PadBlueprint.STATION_SPAWN;
    }

    // region As before
    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void stationsFromBeforeStayAsTheyAre(boolean isMoon) {
        for (boolean hasRoom : new boolean[] {true, false}) {
            Version version = hasRoom ? Version.SMALL : Version.WITHOUT_STORAGE_ROOM;
            Map<BlockPos, String> before = isMoon
                    ? StationBlueprint.create(hasRoom)
                    : PadBlueprint.station(hasRoom).blocks();
            assertEquals(before, layout(isMoon, version).blocks());
        }
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void everybodyStandsWhereTheyStood(boolean isMoon) {
        List<BlockPos> people = isMoon
                ? List.of(
                        StationBlueprint.SPAWN, StationBlueprint.LEADER, StationBlueprint.SHOP, StationBlueprint.BUYER)
                : List.of(
                        PadBlueprint.STATION_SPAWN,
                        PadBlueprint.STATION_LEADER,
                        PadBlueprint.STATION_SHOP,
                        PadBlueprint.STATION_BUYER);
        StationLayout layout = large(isMoon);
        for (BlockPos person : people) {
            for (int y = 0; y <= 2; y++) assertEquals("air", name(layout, person.up(y)), person.toString());
            assertTrue(layout.solid().containsKey(person.up(-1)), person.toString());
        }
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void chestsBenchAndChargingPadHaveTheirPlaces(boolean isMoon) {
        StationLayout layout = large(isMoon);
        StorageRoom storage = isMoon ? StorageRoom.MOON : StorageRoom.MARS;
        assertEquals("trapped_chest", name(layout, storage.stationChest()));
        storage.ownChests().forEach(chest -> assertEquals("chest", name(layout, chest)));
        assertEquals("ender_chest", name(layout, storage.enderChest()));
        for (BlockPos bench : isMoon ? StationBench.MOON : StationBench.MARS) {
            assertEquals("air", name(layout, bench));
            assertEquals("air", name(layout, bench.up(1)));
        }
        Map<BlockPos, String> before = layout(isMoon, Version.SMALL).blocks();
        List<BlockPos> pads = isMoon ? StationPads.onMoon(layout.blocks()) : StationPads.onMars(layout.blocks());
        assertEquals((isMoon ? StationPads.onMoon(before) : StationPads.onMars(before)).getFirst(), pads.getFirst());
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void theAirGeneratorFindsItsPlace(boolean isMoon) {
        StationLayout layout = large(isMoon);
        AirBlueprint air = isMoon ? AirBlueprint.moonStation() : AirBlueprint.marsStation();
        for (AirBlueprint.Spot spot : air.spots()) {
            assertEquals("air", name(layout, spot.generator()));
            AirBlocks.base(spot.generator())
                    .forEach(pos -> assertTrue(layout.solid().containsKey(pos), pos.toString()));
        }
        air.ducts().forEach(duct -> assertTrue(layout.solid().containsKey(duct), duct.toString()));
    }

    @Test
    void theGarageIsOpenInTheSouth() {
        StationLayout moon = large(true);
        for (int z = MoonStation.GARAGE_DISTANCE; z <= StationBlueprint.RADIUS; z++) {
            for (int y = 1; y <= 2; y++) {
                String block = name(moon, new BlockPos(0, y, z));
                assertTrue(Set.of("air", "nothing").contains(block), block + " in the way of the cows at " + z);
            }
        }
    }

    /** The wings stand in the west and north. */
    @Test
    void thePadOfTheMoonLiesInTheEastOrSouth() {
        StationSite station = new StationSite(0, 0, true);
        List<StationSite> sites = LandingPads.besides(station, true);
        assertEquals(LandingPads.besides(station, false).getFirst(), sites.getFirst());
        assertTrue(sites.stream().allMatch(site -> site.x() > 0 || site.z() > 0));
        Terrain ground = large(true).terrain();
        StationSite pad = sites.getFirst();
        for (BlockPos pos : PadBlueprint.pad().blocks().keySet()) {
            assertFalse(ground.isFlat(pos.x() + pad.x(), pos.z() + pad.z()), pos.toString());
        }
    }

    @Test
    void theRunwayOfMarsLiesOutsideOfTheFence() {
        StationLayout mars = large(false);
        RunwayPlace runway = RunwayPlace.besides(Planet.MARS, BlockFace.SOUTH).getFirst();
        BlockPos middle = new BlockPos(0, 0, PadBlueprint.STATION_PAD_Z).plus(runway.middle());
        Map<BlockPos, String> pad = PadBlueprint.station().blocks();
        for (BlockPos pos : runway.blocks().keySet()) {
            BlockPos place = pos.plus(middle);
            assertTrue(!mars.solid().containsKey(place) || pad.containsKey(place), place.toString());
        }
    }
    // endregion

    // region The building
    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void everythingStandsOnLevelGround(boolean isMoon) {
        StationLayout layout = large(isMoon);
        for (BlockPos pos : layout.blocks().keySet()) {
            assertTrue(layout.terrain().isFlat(pos.x(), pos.z()), pos.toString());
        }
        for (String block : new HashSet<>(layout.blocks().values())) {
            String material = StationBlueprintTest.name(block).toUpperCase(Locale.ROOT);
            assertNotNull(Material.getMaterial(material), block);
        }
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void theRoomsAreSealedAndKnown(boolean isMoon) {
        StationLayout layout = large(isMoon);
        for (BlockPos pos : reachable(layout, spawn(isMoon), name -> NO_WALL.contains(name) || isSmall(name))) {
            assertTrue(layout.blocks().containsKey(pos), "a hole at " + pos);
            assertTrue(layout.rooms().test(pos), "not known as a room: " + pos);
        }
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void allRoomsCanBeReached(boolean isMoon) {
        List<BlockPos> middles = isMoon
                ? List.of(
                        new BlockPos(-31, 1, 3),
                        new BlockPos(31, 1, 3),
                        new BlockPos(0, 1, 31),
                        new BlockPos(-73, 1, 0),
                        new BlockPos(-53, 1, -20),
                        new BlockPos(-53, 1, 20),
                        new BlockPos(0, 1, -76),
                        new BlockPos(20, 1, -56),
                        new BlockPos(-20, 1, -56),
                        new BlockPos(28, 1, -28),
                        new BlockPos(-34, 1, 31))
                : List.of(
                        new BlockPos(20, 1, 44),
                        new BlockPos(-15, 1, 44),
                        new BlockPos(0, 1, 64),
                        new BlockPos(-61, 1, 44),
                        new BlockPos(-41, 1, 24),
                        new BlockPos(-41, 1, 64),
                        new BlockPos(61, 1, 44),
                        new BlockPos(41, 1, 24),
                        new BlockPos(41, 1, 64),
                        new BlockPos(0, 1, 72));
        StationLayout layout = large(isMoon);
        Set<BlockPos> reached = reachable(
                layout, spawn(isMoon), name -> NO_WALL.contains(name) || isSmall(name) || name.equals("iron_door"));
        middles.forEach(room -> assertTrue(reached.contains(room), room.toString()));
    }

    /** Through the gates only. */
    @Test
    void nobodyWalksAroundTheWallOfMars() {
        StationLayout mars = large(false);
        Predicate<String> open = name -> !name.equals("nothing") && (NO_WALL.contains(name) || isSmall(name));
        Set<BlockPos> yard = new HashSet<>();
        Deque<BlockPos> next = new ArrayDeque<>(Set.of(new BlockPos(-30, 1, 25)));
        while (!next.isEmpty()) {
            BlockPos pos = next.remove();
            String block = name(mars, pos);
            if (!block.equals("nothing") && !open.test(block) || !yard.add(pos)) continue;
            assertTrue(
                    Math.abs(pos.x()) < MarsFortress.HALF_WIDTH
                            && pos.z() < MarsFortress.SOUTH
                            && pos.z() > MarsFortress.NORTH,
                    "a hole in the wall at " + pos);
            for (BlockFace side : List.of(BlockFace.NORTH, BlockFace.EAST, BlockFace.SOUTH, BlockFace.WEST)) {
                next.add(pos.plus(new BlockPos(side.getModX(), 0, side.getModZ())));
            }
        }
        assertTrue(yard.size() > 2000, "the yards belong together: " + yard.size());
        long gates = mars.blocks().values().stream()
                .filter(block -> block.startsWith("crimson_fence_gate"))
                .count();
        assertEquals(2 * 3 * 5, gates);
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void signsHangOnSomething(boolean isMoon) {
        StationLayout layout = large(isMoon);
        assertTrue(layout.signs().size() > 10);
        layout.signs().keySet().forEach(sign -> {
            String block = layout.blocks().get(sign);
            assertTrue(block.contains("wall_sign"), block + " at " + sign);
            BlockFace facing = BlockFace.valueOf(
                    block.replaceFirst(".*facing=(\\w+).*", "$1").toUpperCase(Locale.ROOT));
            BlockPos behind = sign.plus(new BlockPos(-facing.getModX(), 0, -facing.getModZ()));
            assertFalse(Set.of("air", "nothing").contains(name(layout, behind)), sign.toString());
        });
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void lasersStandUnderTheSky(boolean isMoon) {
        StationLayout layout = large(isMoon);
        assertEquals(2, layout.lasers().size());
        for (LaserTower.Place place : layout.lasers()) {
            assertEquals("blast_furnace", name(layout, place.laser()));
            assertEquals("crafter", name(layout, place.console()));
            assertTrue(name(layout, place.sign()).endsWith("_wall_sign"));
            for (int y = 1; y < 20; y++)
                assertEquals("nothing", name(layout, place.laser().up(y)));
        }
    }

    /** Meteoroids fall on the moon only. The last corner is a block or two farther. */
    @Test
    void theLasersOfTheMoonReachAllRooms() {
        StationLayout moon = large(true);
        for (BlockPos pos : moon.blocks().keySet()) {
            boolean isReached = moon.lasers().stream()
                    .anyMatch(place -> Math.hypot(
                                    pos.x() - place.laser().x(),
                                    pos.z() - place.laser().z())
                            <= MoonLasers.RANGE + 2);
            assertTrue(isReached || !moon.rooms().test(pos), "out of range: " + pos);
        }
    }
    // endregion

    private static boolean isSmall(String name) {
        return Stream.of("sign", "carpet", "banner", "potted", "sapling", "fern", "bluet")
                .anyMatch(name::contains);
    }

    /** Blocks outside of the blueprint are reached, but nothing behind them. */
    private static Set<BlockPos> reachable(StationLayout layout, BlockPos from, Predicate<String> open) {
        Set<BlockPos> reached = new HashSet<>(Set.of(from));
        Deque<BlockPos> next = new ArrayDeque<>(reached);
        while (!next.isEmpty()) {
            BlockPos pos = next.remove();
            if (!layout.blocks().containsKey(pos)) continue;
            for (BlockPos beside : StationBlueprintTest.neighbours(pos)) {
                boolean isOpen = !layout.blocks().containsKey(beside) || open.test(name(layout, beside));
                if (isOpen && reached.add(beside)) next.add(beside);
            }
        }
        return reached;
    }
}
