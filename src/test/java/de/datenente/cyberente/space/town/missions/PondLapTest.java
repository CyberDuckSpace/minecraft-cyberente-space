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
package de.datenente.cyberente.space.town.missions;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.datenente.cyberente.space.moon.station.BlockPos;
import de.datenente.cyberente.space.town.TownLayout;
import de.datenente.cyberente.space.town.TownLayout.Kind;
import de.datenente.cyberente.space.town.TownLayout.Spot;
import de.datenente.cyberente.space.town.missions.PondCourse.Point;
import de.datenente.cyberente.space.town.missions.PondLap.Event;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class PondLapTest {

    /** Two gates across the way to the east, 20 blocks apart. */
    private static final int[][] BUOYS = {{0, -3}, {0, 3}, {20, -3}, {20, 3}};

    private final PondCourse course = PondCourse.of(layout(BUOYS)).orElseThrow();
    private final PondLap lap = new PondLap(this.course, 10_000);

    private static TownLayout layout(int[][] buoys) {
        List<Spot> spots = new ArrayList<>();
        for (int[] buoy : buoys) {
            spots.add(new Spot("buoy_" + spots.size(), Kind.BUOY, new BlockPos(buoy[0], 0, buoy[1]), 0));
        }
        return new TownLayout(50, spots, List.of());
    }

    private Event at(double x, double z, long millis) {
        return this.lap.move(new Point(x, z), millis);
    }

    @Test
    void theClockStartsAtTheFirstGate() {
        assertEquals(Event.NONE, at(-5, 0, 0));
        assertEquals(Event.NONE, at(-1, 0, 60_000));
        assertTrue(this.lap.leftMillis(60_000).isEmpty());
        assertEquals(Event.STARTED, at(2, 0, 70_000));
        assertEquals(8_000, this.lap.leftMillis(72_000).orElseThrow());
        assertEquals(2, this.lap.nextNumber());
        assertEquals(Event.FINISHED, at(22, 1, 79_000));
        assertEquals(9_000, this.lap.lastMillis());
        assertEquals(1, this.lap.nextNumber());
    }

    @Test
    void theLastGateAloneIsNoLap() {
        at(15, 0, 0);
        assertEquals(Event.NONE, at(22, 0, 1));
        assertEquals(Event.STARTED, at(-2, 0, 2), "from the other side");
        assertEquals(Event.NONE, at(-2, 6, 3));
        assertEquals(Event.NONE, at(22, 6, 4), "around the buoys");
        at(22, 0, 5);
        assertEquals(Event.FINISHED, at(18, 0, 6));
    }

    @Test
    void whoIsTooSlowBeginsAgain() {
        at(-1, 0, 0);
        assertEquals(Event.STARTED, at(1, 0, 0));
        assertEquals(Event.NONE, at(5, 0, 10_000));
        assertEquals(Event.TOO_SLOW, at(22, 0, 10_001), "a moment after the time");
        at(22, 6, 15_000);
        at(-1, 6, 19_000);
        at(-1, 0, 20_000);
        assertEquals(Event.STARTED, at(1, 0, 20_050));
    }

    @Test
    void laterLapsHaveLessTimeButEnough() {
        assertEquals(20, this.course.length(), 1e-6);
        long last = Long.MAX_VALUE;
        for (int number = 0; number < 4; number++) {
            assertTrue(this.course.limitMillis(number) < last);
            last = this.course.limitMillis(number);
        }
        // A boat goes about 8 blocks in a second
        double speed = this.course.length() / (this.course.limitMillis(100) / 1000.0);
        assertTrue(speed < 5, speed + " blocks per second");
    }

    /** As the game counts: south 0, west 90, north 180, east -90. */
    @Test
    void theBoatLooksAtTheFirstGate() {
        assertEquals(-90, this.course.yawFrom(new Point(-5, 0.5)), 0.01);
        assertEquals(90, this.course.yawFrom(new Point(9, 0.5)), 0.01);
        assertEquals(0, this.course.yawFrom(new Point(0.5, -9)), 0.01);
        assertEquals(-135, this.course.yawFrom(new Point(-4.5, 5.5)), 0.01);
    }

    @Test
    void oneGateIsNoCourse() {
        assertFalse(PondCourse.of(layout(new int[][] {{0, 0}, {0, 4}, {5, 5}})).isPresent());
    }
}
