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
package de.datenente.cyberente.space.planets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.datenente.cyberente.space.bases.SmallPad;
import de.datenente.cyberente.space.moon.station.Area;
import de.datenente.cyberente.space.moon.station.BlockPos;
import de.datenente.cyberente.space.moon.station.RoomCheck;
import de.datenente.cyberente.space.planets.PlanetBase.Spot;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/** The blueprints of the stations on earth, in the nether, in the End and on Verdania. */
class PlanetBaseTest {

    private static final List<BlockPos> SIDES =
            List.of(new BlockPos(1, 0, 0), new BlockPos(-1, 0, 0), new BlockPos(0, 0, 1), new BlockPos(0, 0, -1));

    /** One can walk through these. */
    private static final Set<String> FREE = Set.of("air", "stone_button", "iron_door", "nether_portal");

    enum Base {
        EARTH(EarthBase.create(), EarthBase.GROUND),
        NETHER(NetherBase.create(), null),
        END(EndBase.create(), EndBase.GROUND),
        VERDANIA(VerdaniaBase.create(), VerdaniaBase.GROUND);

        private final PlanetBase plan;
        private final Area ground;

        Base(PlanetBase plan, Area ground) {
            this.plan = plan;
            this.ground = ground;
        }

        private String at(BlockPos pos) {
            return this.plan.blocks().getOrDefault(pos, "air").split("\\[")[0];
        }

        private boolean isFree(BlockPos pos) {
            return FREE.contains(at(pos));
        }

        private List<BlockPos> all(String name) {
            return this.plan.blocks().keySet().stream()
                    .filter(pos -> at(pos).equals(name))
                    .toList();
        }

        private Stream<Spot> spots() {
            return Stream.of(
                            this.plan.arrival(),
                            this.plan.portal(),
                            this.plan.leader(),
                            this.plan.shop(),
                            this.plan.buyer())
                    .filter(Objects::nonNull);
        }

        /** Where one gets on foot, on the floor of the station. */
        private Set<BlockPos> way() {
            BlockPos start = this.plan.arrival().feet();
            Set<BlockPos> way = new HashSet<>(Set.of(start));
            List<BlockPos> next = List.of(start);
            while (!next.isEmpty()) {
                next = next.stream()
                        .flatMap(pos -> SIDES.stream().map(pos::plus))
                        .filter(pos -> isFree(pos) && isFree(pos.up(1)) && !isFree(pos.up(-1)))
                        .filter(way::add)
                        .toList();
            }
            return way;
        }
    }

    @ParameterizedTest
    @EnumSource(Base.class)
    void everybodyHasRoomAndCanBeReached(Base base) {
        Set<BlockPos> way = base.way();
        base.spots().forEach(spot -> {
            BlockPos feet = spot.feet();
            assertTrue(base.isFree(feet) && base.isFree(feet.up(1)), spot.toString());
            assertFalse(base.isFree(feet.up(-1)), "no floor: " + spot);
            assertTrue(way.contains(feet), "no way: " + spot);
        });
        base.plan.landing().forEach(pad -> assertTrue(way.contains(pad), "no way: " + pad));
        for (String chest : List.of("chest", "trapped_chest", "ender_chest")) {
            assertFalse(base.all(chest).isEmpty(), chest);
            for (BlockPos pos : base.all(chest)) {
                assertTrue(SIDES.stream().anyMatch(side -> way.contains(pos.plus(side))), chest + " " + pos);
                assertTrue(base.isFree(pos.up(1)), chest + " does not open");
            }
        }
    }

    @ParameterizedTest
    @EnumSource(Base.class)
    void thereIsRoomForTheMarkersOverTheHeads(Base base) {
        Stream.of(base.plan.leader(), base.plan.shop(), base.plan.buyer())
                .filter(Objects::nonNull)
                .map(Spot::feet)
                .forEach(feet -> assertTrue(base.isFree(feet.up(2)), feet.toString()));
    }

    @ParameterizedTest
    @EnumSource(Base.class)
    void nobodyStandsInTheWayOfAnother(Base base) {
        List<BlockPos> places = base.spots().map(Spot::feet).distinct().toList();
        for (BlockPos one : places) {
            for (BlockPos other : places) {
                if (one == other) continue;
                assertTrue(Math.hypot(one.x() - other.x(), one.z() - other.z()) >= 2, one + " " + other);
            }
        }
    }

    /** Also across the corners: a dome is round. */
    private static Stream<BlockPos> around(BlockPos pos) {
        return IntStream.range(0, 27).mapToObj(i -> pos.plus(new BlockPos(i % 3 - 1, i / 3 % 3 - 1, i / 9 - 1)));
    }

    /** Each block hangs together with the floor. */
    @ParameterizedTest
    @EnumSource(Base.class)
    void nothingFloats(Base base) {
        Map<BlockPos, String> blocks = base.plan.blocks();
        List<BlockPos> next =
                blocks.keySet().stream().filter(pos -> pos.y() == 0).toList();
        Set<BlockPos> held = new HashSet<>(next);
        while (!next.isEmpty()) {
            next = next.stream()
                    .flatMap(PlanetBaseTest::around)
                    .filter(pos -> blocks.containsKey(pos) && !base.at(pos).equals("air"))
                    .filter(held::add)
                    .toList();
        }
        blocks.keySet().stream()
                .filter(pos -> !base.at(pos).equals("air"))
                .forEach(pos -> assertTrue(held.contains(pos), blocks.get(pos) + " " + pos));
    }

    @ParameterizedTest
    @EnumSource(value = Base.class, names = "NETHER", mode = EnumSource.Mode.EXCLUDE)
    void itStandsOnFlatGroundWithFreePads(Base base) {
        for (BlockPos pos : base.plan.blocks().keySet()) {
            assertTrue(base.ground.distance(pos.x(), pos.z()) <= 0, pos.toString());
        }
        for (BlockPos pad : base.plan.landing()) {
            for (BlockPos pos : base.plan.blocks().keySet()) {
                boolean isAbove = pos.y() > 1 && Math.hypot(pos.x() - pad.x(), pos.z() - pad.z()) < SmallPad.RADIUS - 1;
                assertTrue(!isAbove || base.isFree(pos), "in the way of a ship: " + pos);
            }
        }
    }

    @ParameterizedTest
    @EnumSource(
            value = Base.class,
            names = {"NETHER", "END"})
    void domeAndCastleAreTight(Base base) {
        Map<BlockPos, String> blocks = new HashMap<>(base.plan.blocks());
        BlockPos arrival = base.plan.arrival().feet();
        // A room for air needs a door, and the castle has none
        if (base == Base.NETHER) {
            assertTrue(RoomCheck.air(blocks, arrival).isEmpty());
            blocks.put(new BlockPos(-NetherBase.HALF, 1, 0), "iron_door[half=lower]");
            blocks.put(new BlockPos(-NetherBase.HALF, 2, 0), "iron_door[half=upper]");
        }
        Set<BlockPos> air = RoomCheck.air(blocks, arrival).orElseThrow();
        base.spots().forEach(spot -> {
            assertTrue(air.contains(spot.feet()), spot.toString());
            assertTrue(base.plan.isInside(spot.feet()), spot.toString());
        });
    }

    @Test
    void theCastleHasNoDoor() {
        assertTrue(Base.NETHER.all("iron_door").isEmpty());
        assertTrue(Base.NETHER.way().stream()
                .allMatch(pos -> Math.max(Math.abs(pos.x()), Math.abs(pos.z())) < NetherBase.HALF));
    }

    @Test
    void portalsHaveAWholeFrame() {
        for (Base base : List.of(Base.EARTH, Base.NETHER)) {
            List<BlockPos> portal = base.all("nether_portal");
            assertEquals(9, portal.size());
            for (BlockPos pos : portal) {
                for (BlockPos next : List.of(pos.up(1), pos.up(-1), pos.plus(SIDES.get(0)), pos.plus(SIDES.get(1)))) {
                    assertTrue(Set.of("nether_portal", "obsidian").contains(base.at(next)), next.toString());
                }
            }
        }
        assertTrue(Base.END.all("nether_portal").isEmpty());
    }

    /** The road to the town keeps off its floor, see {@link PlanetStation#isFloor}: nothing may stand beside it. */
    @Test
    void theStationOfTheEarthStandsOnItsFloor() {
        Map<BlockPos, String> blocks = Base.EARTH.plan.blocks();
        for (BlockPos pos : blocks.keySet()) {
            assertTrue(blocks.containsKey(new BlockPos(pos.x(), 0, pos.z())), pos.toString());
        }
    }

    /** They explode in the nether and in the End. */
    @Test
    void noBedsInNetherAndEnd() {
        for (Base base : Base.values()) {
            boolean hasBeds = base.plan.blocks().values().stream().anyMatch(block -> block.contains("_bed["));
            assertEquals(base == Base.EARTH || base == Base.VERDANIA, hasBeds);
        }
    }

    /** The towers stand 42 blocks from the portal, the largest is 5 blocks wide to each side. */
    @Test
    void theDomeIsClearOfTheTowers() {
        int toMiddle = EndBase.GROUND.reach();
        assertTrue(PlanetPlan.END_SITE.z() > 47);
        for (int x = -toMiddle; x <= toMiddle; x++) {
            for (int z = -toMiddle; z <= toMiddle; z++) {
                if (EndBase.GROUND.distance(x, z) > 0) continue;
                assertTrue(Math.hypot(x, PlanetPlan.END_SITE.z() + z) > 48, x + " " + z);
            }
        }
    }
}
