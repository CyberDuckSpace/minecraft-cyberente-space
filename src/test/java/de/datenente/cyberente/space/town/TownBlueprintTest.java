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
package de.datenente.cyberente.space.town;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.datenente.cyberente.space.moon.station.BlockPos;
import de.datenente.cyberente.space.town.TownLayout.Kind;
import de.datenente.cyberente.space.town.TownLayout.Movement;
import de.datenente.cyberente.space.town.TownLayout.Spot;
import de.datenente.cyberente.space.town.TownLayout.Way;
import de.datenente.cyberente.space.town.build.TownBlueprint;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.bukkit.Material;
import org.junit.jupiter.api.Test;

class TownBlueprintTest {

    private static final TownBlueprint TOWN = TownBlueprint.create();
    private static final TownLayout LAYOUT = TOWN.layout();

    /** One can walk through these. */
    private static final Pattern FREE = Pattern.compile(
            "air|.*_door|.*carpet|short_grass|fern|poppy|dandelion|oxeye_daisy|" + ".*_tulip|azure_bluet|cornflower");

    private static final List<BlockPos> SIDES =
            List.of(new BlockPos(1, 0, 0), new BlockPos(-1, 0, 0), new BlockPos(0, 0, 1), new BlockPos(0, 0, -1));

    private static String at(BlockPos pos) {
        return TOWN.blocks().getOrDefault(pos, "air").split("\\[")[0];
    }

    private static boolean isFree(BlockPos pos) {
        return FREE.matcher(at(pos)).matches();
    }

    private static boolean canStand(BlockPos feet) {
        return isFree(feet)
                && isFree(feet.up(1))
                && !isFree(feet.up(-1))
                && !at(feet.up(-1)).equals("water");
    }

    private static Spot spot(String id) {
        return LAYOUT.spot(id).orElseThrow(() -> new AssertionError("no " + id));
    }

    @Test
    void allBlocksExistAndLieOnTheGroundOfTheTown() {
        TOWN.blocks().forEach((pos, block) -> {
            assertNotNull(Material.matchMaterial(block.split("\\[")[0]), block);
            assertTrue(TownBlueprint.GROUND.distance(pos.x(), pos.z()) <= 0, block + " " + pos);
        });
    }

    @Test
    void aChargingPadHasRoomBesideTheWorkshop() {
        BlockPos workshop = spot("workshop").feet();
        assertEquals("mud_bricks", at(TOWN.padFloors().getFirst()), "it lies on the street");
        assertTrue(TOWN.padFloors().size() > 1, "no other place if somebody has changed the first one");
        for (BlockPos floor : TOWN.padFloors()) {
            assertTrue(canStand(floor.up(1)), floor.toString());
            assertTrue(Math.hypot(floor.x() - workshop.x(), floor.z() - workshop.z()) <= 6, "far away: " + floor);
            assertTrue(
                    LAYOUT.spots().stream()
                            .map(Spot::feet)
                            .noneMatch(feet -> feet.x() == floor.x() && feet.z() == floor.z()),
                    "somebody stands there");
        }
    }

    /** In every place there is a floor to walk on in front of it, and the ducks still get by. */
    @Test
    void anUpgradeBenchHasRoomInTheWorkshop() {
        assertEquals(3, TownBlueprint.benches().size());
        for (var bench : TownBlueprint.benches()) {
            BlockPos feet = bench.feet();
            assertTrue(at(feet).equals("air") && at(feet.up(1)).equals("air"), feet.toString());
            assertNotNull(TOWN.blocks().get(feet.up(-1)), "no floor");
            BlockPos front =
                    new BlockPos(bench.look().getModX(), 0, bench.look().getModZ()).plus(feet);
            assertTrue(canStand(front) && onFoot().contains(front), "nobody gets to " + feet);
            BlockPos back =
                    new BlockPos(-bench.look().getModX(), 0, -bench.look().getModZ()).plus(feet);
            assertTrue(!isFree(back), "no wall behind " + feet);
            for (Spot spot : LAYOUT.spots()) {
                assertTrue(Math.hypot(spot.feet().x() - feet.x(), spot.feet().z() - feet.z()) > 2, spot.id());
            }
        }
    }

    @Test
    void itIsTheSameEachTime() {
        assertEquals(TOWN, TownBlueprint.create());
    }

    @Test
    void thereIsRoomAtEverySpot() {
        for (Spot spot : LAYOUT.spots()) {
            BlockPos feet = spot.feet();
            switch (spot.kind()) {
                case BUOY -> assertTrue(at(feet).endsWith("concrete"), spot.toString());
                case SWIM ->
                    assertTrue(at(feet).equals("water") && isFree(feet.up(1)) && isFree(feet.up(2)), spot.id());
                case LETTER_BOX -> assertEquals("chiseled_bookshelf", at(feet), spot.toString());
                default -> assertTrue(canStand(feet), spot + ": " + at(feet) + " on " + at(feet.up(-1)));
            }
        }
    }

    /** What the parts of the town that others make rely on. */
    @Test
    void everythingOfTheContractIsThere() {
        assertEquals(18, LAYOUT.spots(Kind.HOME).size());
        for (int i = 1; i <= 18; i++) {
            String home = "home_" + i;
            assertEquals(List.of(new Way(home, "door_" + i, Movement.DOOR)), LAYOUT.waysFrom(home));
        }
        assertEquals(6, LAYOUT.spots(Kind.STALL).size());
        assertEquals(3, LAYOUT.spots(Kind.JETTY).size());
        assertEquals(3, LAYOUT.spots(Kind.HARBOUR).size());
        assertEquals(12, LAYOUT.spots(Kind.HIDE).size());
        assertEquals(15, LAYOUT.spots(Kind.LETTER_BOX).size());
        assertEquals(
                List.of("tour_pond", "tour_harbour", "tour_workshop", "tour_hall", "tour_market"),
                LAYOUT.spots(Kind.TOUR).stream().map(Spot::id).toList());
        assertEquals(
                Set.of("repair_clock", "repair_pump", "repair_crane"),
                Set.copyOf(LAYOUT.spots(Kind.REPAIR).stream().map(Spot::id).toList()));
        Stream.concat(TownBlueprint.GATES.stream(), Stream.of("hall", "bank", "workshop", TownBlueprint.ARRIVAL))
                .forEach(TownBlueprintTest::spot);
        List<Spot> buoys = LAYOUT.spots(Kind.BUOY);
        assertEquals(8, buoys.size());
        for (int i = 0; i < buoys.size(); i += 2) {
            BlockPos one = buoys.get(i).feet();
            BlockPos other = buoys.get(i + 1).feet();
            double wide = Math.hypot(one.x() - other.x(), one.z() - other.z());
            assertTrue(wide >= 5 && wide <= 8, "a gate of " + wide);
        }
    }

    @Test
    void everySpotIsReachedOnTheWays() {
        Set<String> reached = new HashSet<>(Set.of(TownBlueprint.ARRIVAL));
        ArrayDeque<String> next = new ArrayDeque<>(reached);
        while (!next.isEmpty()) {
            String id = next.remove();
            LAYOUT.waysFrom(id).stream()
                    .flatMap(way -> way.other(id).stream())
                    .filter(reached::add)
                    .forEach(next::add);
        }
        for (Spot spot : LAYOUT.spots()) {
            assertEquals(spot.kind().isOnWays(), reached.contains(spot.id()), spot.id());
        }
    }

    /** Along the straight line, up and down by a block at most. */
    @Test
    void waysAreFree() {
        for (Way way : LAYOUT.ways()) {
            BlockPos from = spot(way.from()).feet();
            BlockPos to = spot(way.to()).feet();
            int steps = 2 * Math.max(Math.abs(to.x() - from.x()), Math.abs(to.z() - from.z()));
            int y = from.y();
            for (int i = 1; i <= steps; i++) {
                int x = (int) Math.floor(from.x() + 0.5 + (to.x() - from.x()) * (double) i / steps);
                int z = (int) Math.floor(from.z() + 0.5 + (to.z() - from.z()) * (double) i / steps);
                int before = y;
                y = IntStream.of(before, before + 1, before - 1)
                        .filter(height -> way.movement() == Movement.SWIM
                                ? isSwimmable(new BlockPos(x, height, z))
                                : canStand(new BlockPos(x, height, z)))
                        .findFirst()
                        .orElseThrow(() -> new AssertionError(way + " at " + x + " " + before + " " + z));
            }
            assertEquals(to.y(), y, way.toString());
        }
    }

    private static boolean isSwimmable(BlockPos feet) {
        boolean isJetty = canStand(feet);
        return isJetty || at(feet).equals("water") && isFree(feet.up(1)) && isFree(feet.up(2));
    }

    /** All a player reaches on foot, also up and down by a block. */
    private static Set<BlockPos> onFoot() {
        BlockPos start = spot(TownBlueprint.ARRIVAL).feet();
        Set<BlockPos> reached = new HashSet<>(Set.of(start));
        ArrayDeque<BlockPos> next = new ArrayDeque<>(reached);
        while (!next.isEmpty()) {
            BlockPos pos = next.remove();
            SIDES.stream()
                    .flatMap(side -> IntStream.rangeClosed(-1, 1)
                            .mapToObj(up -> pos.plus(side).up(up)))
                    .filter(TownBlueprintTest::canStand)
                    .filter(reached::add)
                    .forEach(next::add);
        }
        return reached;
    }

    @Test
    void playersGetToEverySpot() {
        Set<BlockPos> reached = onFoot();
        Set<Kind> others = Set.of(Kind.BUOY, Kind.SWIM, Kind.LETTER_BOX);
        LAYOUT.spots().stream()
                .filter(spot -> !others.contains(spot.kind()))
                .forEach(spot -> assertTrue(reached.contains(spot.feet()), spot.toString()));
        for (Spot box : LAYOUT.spots(Kind.LETTER_BOX)) {
            BlockPos front = front(box);
            assertTrue(isFree(front), box + " looks at " + at(front));
            assertTrue(
                    reached.stream().anyMatch(feet -> distance(feet, front) < 2.5 && feet.y() == 1),
                    "nobody gets to " + box);
        }
    }

    private static BlockPos front(Spot box) {
        double yaw = Math.toRadians(box.yaw());
        return box.feet().plus(new BlockPos((int) Math.round(-Math.sin(yaw)), 0, (int) Math.round(Math.cos(yaw))));
    }

    private static double distance(BlockPos one, BlockPos other) {
        return Math.hypot(one.x() - other.x(), one.z() - other.z());
    }

    /** A boat with a player is 2.6 blocks high. */
    @Test
    void boatsFitUnderTheBridges() {
        for (int x = 14; x <= 25; x++) {
            for (int z = -1; z <= 1; z++) {
                assertEquals("water", at(new BlockPos(x, 0, z)));
                assertTrue(isFree(new BlockPos(x, 1, z)) && isFree(new BlockPos(x, 2, z)), x + " " + z);
            }
        }
    }

    /** Below and beside it there is always something solid, whatever the ground is like. */
    @Test
    void theWaterStaysWhereItIs() {
        TOWN.blocks().forEach((pos, block) -> {
            if (!block.equals("water")) return;
            Stream.concat(SIDES.stream(), Stream.of(new BlockPos(0, -1, 0)))
                    .map(pos::plus)
                    .forEach(next -> assertTrue(TOWN.blocks().containsKey(next), pos + " flows to " + next));
        });
    }

    /** Each home has a room of its own: nobody gets from one into another without a door. */
    @Test
    void housesDoNotOverlap() {
        Map<BlockPos, String> owners = new HashMap<>();
        for (Spot home : LAYOUT.spots(Kind.HOME)) {
            Set<BlockPos> room = new HashSet<>(Set.of(home.feet()));
            ArrayDeque<BlockPos> next = new ArrayDeque<>(room);
            while (!next.isEmpty()) {
                BlockPos pos = next.remove();
                assertTrue(room.size() < 200, home.id() + " is open");
                SIDES.stream()
                        .map(pos::plus)
                        .filter(side -> isFree(side) && !at(side).endsWith("_door"))
                        .filter(room::add)
                        .forEach(next::add);
            }
            for (BlockPos pos : room) {
                String other = owners.put(pos, home.id());
                assertEquals(null, other, home.id() + " and " + other);
            }
        }
    }
}
