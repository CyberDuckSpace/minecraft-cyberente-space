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

import de.datenente.cyberente.space.moon.station.AirBlueprint.Spot;
import de.datenente.cyberente.space.moon.station.StationWing.Place;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;
import org.bukkit.block.BlockFace;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

class StationWingTest {

    /** A station with its wings, as it stands in a new world. */
    record Base(
            String name, Map<BlockPos, String> station, AirBlueprint air, BlockPos spawn, int flat, List<Place> wings) {

        @Override
        public String toString() {
            return this.name;
        }

        Map<BlockPos, String> withWings() {
            Map<BlockPos, String> blocks = new HashMap<>(this.station);
            this.air.ducts().forEach(pos -> blocks.put(pos, AirSupplyTest.DUCT));
            Spot spot = this.air.spots().getFirst();
            AirBlocks.base(spot.generator()).forEach(pos -> blocks.put(pos, AirSupplyTest.METAL));
            spot.ducts().forEach(pos -> blocks.put(pos, AirSupplyTest.DUCT));
            blocks.put(spot.generator(), AirSupplyTest.GENERATOR);
            this.wings.forEach(wing -> blocks.putAll(wing.blocks()));
            return blocks;
        }
    }

    static Stream<Base> bases() {
        List<Base> bases = new ArrayList<>();
        for (BlockFace pad : new BlockFace[] {BlockFace.EAST, BlockFace.WEST, BlockFace.NORTH, BlockFace.SOUTH}) {
            List<Place> wings = new ArrayList<>();
            for (StationWing wing : StationWing.MOON) {
                wing.places().stream()
                        .filter(place -> place.direction() != pad)
                        .filter(place ->
                                wings.stream().noneMatch(other -> other.gate().equals(place.gate())))
                        .findFirst()
                        .ifPresent(wings::add);
            }
            bases.add(new Base(
                    "moon, pad " + pad,
                    StationBlueprint.create(),
                    AirBlueprint.moonStation(),
                    StationBlueprint.SPAWN,
                    MoonStation.TERRAIN.radius(),
                    wings));
        }
        Place living = StationWing.MARS.getFirst().places().getFirst();
        for (Place operations : StationWing.MARS.getLast().places()) {
            bases.add(new Base(
                    "Mars " + operations.direction(),
                    PadBlueprint.station().blocks(),
                    AirBlueprint.marsStation(),
                    PadBlueprint.STATION_SPAWN,
                    PadBlueprint.STATION_RADIUS,
                    List.of(living, operations)));
        }
        return bases.stream();
    }

    /** In front of the door, on the side of the wing. */
    static BlockPos entrance(Place wing) {
        return Turn.outwards(wing.direction()).place(new BlockPos(2, 1, 0)).plus(wing.gate());
    }

    static List<BlockPos> rooms(Place wing) {
        return Stream.of(
                        new BlockPos(WingBlueprint.DOME_X + 3, 2, 3),
                        new BlockPos(WingBlueprint.DOME_X, 2, WingBlueprint.ROOM_DISTANCE),
                        new BlockPos(WingBlueprint.DOME_X, 2, -WingBlueprint.ROOM_DISTANCE),
                        new BlockPos(WingBlueprint.DOME_X + WingBlueprint.ROOM_DISTANCE, 2, 0))
                .map(pos -> Turn.outwards(wing.direction()).place(pos).plus(wing.gate()))
                .toList();
    }

    @ParameterizedTest
    @MethodSource("bases")
    void eachWingIsTightAndGetsItsAirFromTheStation(Base base) {
        assertEquals(2, base.wings().size());
        AirScanTest.Site site = new AirScanTest.Site(base.withWings());
        assertEquals(AirScan.Result.TIGHT, AirScan.from(base.spawn(), site).result());
        for (Place wing : base.wings()) {
            AirScan.Found found = AirScan.from(entrance(wing), site);
            assertEquals(AirScan.Result.TIGHT, found.result());
            for (BlockPos room : rooms(wing)) assertTrue(found.inside().contains(room), room.toString());
            assertFalse(found.inside().contains(base.spawn()), "the door is between them");
            AirSupply.Found supply = AirSupplyTest.supply(site, entrance(wing));
            assertEquals(AirSupply.Result.FOUND, supply.result());
            assertTrue(supply.looked() < AirSupply.MAX_BLOCKS / 2, "" + supply.looked());
        }
    }

    /** Only the wall where the door comes and the way to it change. */
    @ParameterizedTest
    @MethodSource("bases")
    void theStationStaysAsItIs(Base base) {
        Map<BlockPos, String> before = new HashMap<>(base.station());
        for (Place wing : base.wings()) {
            wing.blocks().forEach((pos, block) -> {
                String old = before.get(pos);
                boolean same = old == null || old.equals(block) || pos.y() < 0;
                int dx = pos.x() - wing.gate().x();
                int dz = pos.z() - wing.gate().z();
                boolean atDoor = Math.max(Math.abs(dx), Math.abs(dz)) <= 3;
                assertTrue(same || atDoor || pos.equals(TunnelBlueprint.STONECUTTER), pos + " " + old + " " + block);
            });
            before.putAll(wing.blocks());
        }
    }

    /** The mission leader, the shopkeeper and everything on the way of the players. */
    @ParameterizedTest
    @MethodSource("bases")
    void theDoorIsNotBlocked(Base base) {
        Map<BlockPos, String> blocks = base.withWings();
        for (Place wing : base.wings()) {
            Turn turn = Turn.outwards(wing.direction());
            for (int x = -6; x <= WingBlueprint.DOME_X - 2; x++) {
                if (x == 0) continue;
                BlockPos pos = turn.place(new BlockPos(x, 1, 0)).plus(wing.gate());
                assertTrue(
                        StationBlueprint.isPlantOrAir(StationBlueprintTest.name(blocks.getOrDefault(pos, "air"))),
                        pos + " " + blocks.get(pos));
            }
        }
    }

    @ParameterizedTest
    @MethodSource("bases")
    void theyStandOnFlatGroundAndNotInEachOther(Base base) {
        for (Place wing : base.wings()) {
            for (BlockPos pos : wing.blocks().keySet()) {
                boolean onStation = pos.x() * pos.x() + pos.z() * pos.z() <= base.flat() * base.flat();
                boolean onWing = base.wings().stream().anyMatch(other -> other.isGround(pos.x(), pos.z()));
                assertTrue(onStation || onWing, pos.toString());
            }
        }
        Set<BlockPos> first = new HashSet<>(base.wings().getFirst().solid().keySet());
        first.retainAll(base.wings().getLast().solid().keySet());
        assertTrue(
                first.stream()
                        .allMatch(pos ->
                                Math.abs(pos.x() - base.wings().getLast().gate().x()) <= 1),
                "" + first);
    }

    @ParameterizedTest
    @MethodSource("bases")
    void worldsFindTheirPlaceAgain(Base base) {
        for (StationWing wing : Stream.concat(StationWing.MOON.stream(), StationWing.MARS.stream())
                .toList()) {
            for (Place place : wing.places())
                assertEquals(place, wing.at(place.gate()).orElseThrow());
        }
    }
}
