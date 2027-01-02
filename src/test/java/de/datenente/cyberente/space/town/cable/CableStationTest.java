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
package de.datenente.cyberente.space.town.cable;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.datenente.cyberente.space.moon.station.BlockPos;
import de.datenente.cyberente.space.town.build.CableCar;
import de.datenente.cyberente.space.town.build.LetterBoxes;
import de.datenente.cyberente.space.town.build.Refit;
import de.datenente.cyberente.space.town.build.Refit.Change;
import de.datenente.cyberente.space.town.build.TownBlueprint;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/** The stations of the cable car fit to what is built. */
class CableStationTest {

    private static final Map<BlockPos, String> TOWN = TownBlueprint.create().blocks();

    /** How far a player can reach (blocks). */
    private static final double REACH = 3;

    private static String at(BlockPos pos) {
        return TOWN.getOrDefault(pos, "air").split("\\[")[0];
    }

    @Test
    void theWayIsFree() {
        CableLine.cabinWay().forEach(pos -> assertEquals("air", at(pos), pos.toString()));
        assertTrue(CableLine.cabinWay().count() > 32 * 3 * 3);
    }

    @ParameterizedTest
    @EnumSource(CableStation.class)
    void oneCanStandAtEachExitAndReachTheGondola(CableStation station) {
        assertEquals(GondolaModel.SEATS.size(), new HashSet<>(station.exits()).size());
        for (BlockPos exit : station.exits()) {
            assertEquals("air", at(exit), exit.toString());
            assertEquals("air", at(exit.up(1)), exit.toString());
            assertFalse(at(exit.up(-1)).equals("air"), exit.toString());
        }
        double toCabin = Math.abs(station.dock() - (station.bell().x() + 0.5)) - GondolaModel.HALF_LENGTH;
        assertTrue(toCabin < REACH, "too far away: " + toCabin);
    }

    @ParameterizedTest
    @EnumSource(CableStation.class)
    void signsAndBellCallIt(CableStation station) {
        assertEquals("bell", at(station.bell()));
        assertEquals(Optional.of(station), CableStation.withCallAt(station.bell()));
        for (BlockPos sign : station.signs()) {
            assertTrue(at(sign).endsWith("_wall_sign"), sign + " " + at(sign));
            assertEquals(Optional.of(station), CableStation.withCallAt(sign));
        }
        assertEquals(Optional.empty(), CableStation.withCallAt(station.bell().up(1)));
    }

    /** From the ground to the platform. */
    @ParameterizedTest
    @EnumSource(CableStation.class)
    void aLadderLeadsUp(CableStation station) {
        for (int y = 1; y <= CableStation.PLATFORM; y++) {
            assertEquals("ladder", at(new BlockPos(station.tower() + 1, y, CableStation.MIDDLE + 2)));
        }
        assertEquals("air", at(new BlockPos(station.tower() + 1, CableStation.PLATFORM + 1, CableStation.MIDDLE + 2)));
    }

    @Test
    void theNearestStation() {
        assertEquals(CableStation.WEST, CableStation.nearest(-10));
        assertEquals(CableStation.EAST, CableStation.nearest(10));
    }

    /** Where nobody got a ledge, as somebody has built there. */
    @ParameterizedTest
    @EnumSource(CableStation.class)
    void thePlatformIsStillAnExit(CableStation station) {
        for (BlockPos exit : station.spareExits()) {
            assertEquals("air", at(exit), exit.toString());
            assertFalse(at(exit.up(-1)).equals("air"), exit.toString());
        }
    }

    /** From the ladder to every exit, and nobody falls down. */
    @ParameterizedTest
    @EnumSource(CableStation.class)
    void oneWalksToTheLedge(CableStation station) {
        Set<BlockPos> reached = new HashSet<>();
        List<BlockPos> open = new ArrayList<>(station.spareExits());
        while (!open.isEmpty()) {
            BlockPos feet = open.removeLast();
            if (!at(feet).equals("air") || !reached.add(feet)) continue;
            assertFalse(at(feet.up(-1)).equals("air"), "a hole at " + feet);
            // The way down
            if (at(feet.up(-1)).equals("ladder")) continue;
            for (BlockPos side : List.of(
                    new BlockPos(1, 0, 0), new BlockPos(-1, 0, 0), new BlockPos(0, 0, 1), new BlockPos(0, 0, -1))) {
                open.add(feet.plus(side));
            }
        }
        assertTrue(reached.containsAll(station.exits()), "no way to the ledge");
        for (int step = 1; step <= CableStation.LEDGE; step++) {
            BlockPos gate = new BlockPos(station.alongLedge(step), CableStation.PLATFORM + 1, CableStation.MIDDLE - 2);
            assertEquals("spruce_fence_gate", at(gate));
            assertTrue(Math.abs(gate.x() + 0.5 - station.dock()) < GondolaModel.HALF_LENGTH + 0.5, "beside it");
        }
    }

    @Test
    void ledgesLeadToTheNewTown() {
        leadToTheNewTown(CableCar.ledges());
    }

    @Test
    void letterBoxesLeadToTheNewTown() {
        leadToTheNewTown(LetterBoxes.refits());
    }

    /** What is changed in finished towns is what new ones have. */
    @Test
    void refitsLeadToTheNewTown() {
        leadToTheNewTown(CableCar.refits());
    }

    private static void leadToTheNewTown(List<Refit> refits) {
        Set<BlockPos> changed = new HashSet<>();
        for (Refit refit : refits) {
            assertFalse(refit.changes().isEmpty(), refit.name());
            for (Change change : refit.changes()) {
                assertEquals(change.now(), TOWN.getOrDefault(change.pos(), "air"), refit.name() + " " + change.pos());
                assertTrue(changed.add(change.pos()), "two refits change " + change.pos());
            }
        }
    }
}
