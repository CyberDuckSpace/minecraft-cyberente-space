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
package de.datenente.cyberente.space.town.pond;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.datenente.cyberente.space.moon.station.BlockPos;
import de.datenente.cyberente.space.race.run.RaceProgress;
import de.datenente.cyberente.space.race.run.RaceProgress.Step;
import de.datenente.cyberente.space.race.track.Gate;
import de.datenente.cyberente.space.race.track.Point;
import de.datenente.cyberente.space.race.track.Spot;
import de.datenente.cyberente.space.town.TownLayout;
import de.datenente.cyberente.space.town.TownLayout.Kind;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.Location;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

class PondCourseTest {

    /** Two gates across the way to the east, 20 blocks apart, and one behind the start. */
    private static final int[][] BUOYS = {{0, -3}, {0, 3}, {20, -3}, {20, 3}, {-15, -3}, {-15, 3}};

    private final PondCourse course = PondCourse.of(layout(BUOYS)).orElseThrow();
    private final RaceProgress lap = new RaceProgress(this.course.track(), 1, this.course.berth(new Point(-5, 0.5)));

    private static TownLayout layout(int[][] buoys) {
        List<TownLayout.Spot> spots = new ArrayList<>();
        for (int[] buoy : buoys) {
            spots.add(new TownLayout.Spot("buoy_" + spots.size(), Kind.BUOY, new BlockPos(buoy[0], 0, buoy[1]), 0));
        }
        return new TownLayout(50, spots, List.of());
    }

    private Step at(double x, double z) {
        return this.lap.move(new Point(x, z));
    }

    @Test
    void thereAndBackAndOnceBehindTheStart() {
        List<Double> places = this.course.track().gates().stream()
                .map(gate -> gate.spot().at().x())
                .toList();
        assertEquals(List.of(0.5, 20.5, 0.5, -14.5), places);
        // They look to the next gate, for those who begin again there
        List<Long> headings = this.course.track().gates().stream()
                .map(Gate::spot)
                .map(spot -> Math.round(Math.cos(spot.heading())))
                .toList();
        assertEquals(List.of(1L, -1L, -1L, 1L), headings);
        assertEquals(70, this.course.length(), 1e-6);
    }

    @Test
    void theClockStartsAtTheFirstGateAndEndsThere() {
        for (int tick = 0; tick < 100; tick++) assertEquals(Step.NOTHING, at(-4, 0));
        assertEquals(0, this.lap.lapTicks());
        assertEquals(Step.GATE, at(2, 0));
        assertEquals(Step.NOTHING, at(2, 6), "no gate");
        assertEquals(Step.GATE, at(22, 1));
        assertEquals(2, this.lap.passedInLap());
        assertEquals(Step.GATE, at(-1, 1));
        assertEquals(Step.NOTHING, at(3, 1), "the last gate is missing");
        assertEquals(Step.NOTHING, at(-1, 1));
        assertEquals(Step.GATE, at(-16, 1));
        assertEquals(this.lap.gatesInLap(), this.lap.passedInLap());
        assertEquals(Step.FINISH, at(1, 1));
        assertTrue(this.lap.bestLap() > 7 && this.lap.bestLap() < 9, this.lap.bestLap() + " ticks");
    }

    @Test
    void aroundTheBuoysDoesNotCount() {
        assertEquals(Step.NOTHING, at(-1, 8));
        assertEquals(Step.NOTHING, at(3, 8));
        assertEquals(Step.GATE, at(-3, -5), "through the gate from the other side");
    }

    @Test
    void laterLapsHaveLessTimeButEnough() {
        long last = Long.MAX_VALUE;
        for (int number = 0; number < 3; number++) {
            assertTrue(this.course.limitMillis(number) < last);
            last = this.course.limitMillis(number);
        }
        // A boat goes about 8 blocks in a second, but not around the turns
        double speed = this.course.length() / (this.course.limitMillis(100) / 1000.0);
        assertTrue(speed < 4.5, speed + " blocks per second");
    }

    /** As the game counts: south 0, west 90, north 180, east -90. */
    @Test
    void aBoatLooksAtTheFirstGate() {
        assertEquals(-90, this.course.berth(new Point(-5, 0.5)).yaw(), 0.01);
        assertEquals(90, this.course.berth(new Point(9, 0.5)).yaw(), 0.01);
        assertEquals(0, this.course.berth(new Point(0.5, -9)).yaw(), 0.01);
        assertEquals(-135, this.course.berth(new Point(-4.5, 5.5)).yaw(), 0.01);
    }

    @Test
    void theBoatsStandBesideEachOtherInFrontOfTheLine() {
        List<Spot> grid = this.course.track().grid();
        for (Spot spot : grid) {
            assertTrue(spot.at().x() < -2, "over the line: " + spot);
            assertEquals(-90, spot.yaw(), 0.01);
            for (Spot other : grid) {
                assertTrue(spot == other || spot.at().distance(other.at()) > 1.6, spot + " in " + other);
            }
        }
    }

    @Test
    void twoGatesAreNoCourse() {
        assertFalse(PondCourse.of(layout(new int[][] {{0, 0}, {0, 4}, {5, 0}, {5, 4}, {9, 9}}))
                .isPresent());
    }

    @Test
    void theArrowPointsToTheGate() {
        // Looks to the south; the west is on the right
        Location viewer = new Location(null, 0, 0, 0, 0, 30);
        assertEquals(0, PointingArrow.turn(viewer, new Location(null, 0, 0, 9)), 1e-4);
        float right = PointingArrow.turn(viewer, new Location(null, -9, 0, 0));
        assertEquals(Math.PI / 2, right, 1e-4);
        Vector3f tip = PointingArrow.transformation(right).getLeftRotation().transform(new Vector3f(0, 1, 0));
        assertEquals(1, tip.x, 1e-4, "on the screen the right is +x");
    }
}
