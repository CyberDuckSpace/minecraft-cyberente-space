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

import de.datenente.cyberente.space.town.cable.CableTrip.Event;
import org.junit.jupiter.api.Test;

class CableTripTest {

    private static final int SEATS = 4;

    private final CableTrip trip = new CableTrip(CableStation.WEST, SEATS);

    /** @return after how many ticks this happened */
    private int ticksUntil(Event event, int riders) {
        for (int tick = 1; tick <= 1000; tick++) {
            Event now = this.trip.tick(riders);
            if (now == event) return tick;
            assertEquals(Event.NONE, now);
        }
        throw new AssertionError("never " + event);
    }

    private void nothingHappens(int ticks, int riders) {
        for (int tick = 0; tick < ticks; tick++) assertEquals(Event.NONE, this.trip.tick(riders));
    }

    @Test
    void itWaitsForSomebody() {
        nothingHappens(5000, 0);
        assertTrue(this.trip.isWaiting());
        assertEquals(CableStation.WEST.dock(), this.trip.place());
    }

    @Test
    void aWholeRide() {
        assertEquals(CableTrip.BOARDING_TICKS, ticksUntil(Event.LEAVES, 1));
        assertEquals(CableStation.EAST, this.trip.goal());
        assertFalse(this.trip.isWaiting());
        assertEquals(CableMotion.TICKS, ticksUntil(Event.ARRIVES, 1));
        assertEquals(CableStation.EAST.dock(), this.trip.place());
        assertFalse(this.trip.isWaiting(), "one could get in while the others get out");
        assertEquals(CableTrip.ARRIVAL_TICKS, ticksUntil(Event.ENDS, 1));
        nothingHappens(100, 0);
        assertEquals(CableStation.EAST, this.trip.station());
    }

    @Test
    void withAllSeatsTakenNobodyWaits() {
        nothingHappens(5, 1);
        assertEquals(CableTrip.FULL_TICKS - 5, ticksUntil(Event.LEAVES, SEATS));
    }

    @Test
    void theCountdownEndsAtTheStart() {
        assertEquals(4, this.trip.secondsLeft(1));
        nothingHappens(CableTrip.BOARDING_TICKS - 1, 1);
        assertEquals(1, this.trip.secondsLeft(1));
        assertEquals(Event.LEAVES, this.trip.tick(1));
    }

    @Test
    void whoGetsOutAgainStopsIt() {
        nothingHappens(50, 1);
        nothingHappens(500, 0);
        assertEquals(CableTrip.BOARDING_TICKS, ticksUntil(Event.LEAVES, 1), "the next one has the whole time again");
    }

    @Test
    void itComesWhenCalled() {
        assertTrue(this.trip.call(CableStation.WEST), "it is there");
        nothingHappens(100, 0);
        assertFalse(this.trip.call(CableStation.EAST));
        assertEquals(CableTrip.CALL_TICKS, ticksUntil(Event.LEAVES, 0));
        ticksUntil(Event.ARRIVES, 0);
        ticksUntil(Event.ENDS, 0);
        nothingHappens(500, 0);
        assertTrue(this.trip.call(CableStation.EAST));
    }

    @Test
    void aCallDuringTheRideIsNotForgotten() {
        ticksUntil(Event.LEAVES, 1);
        assertFalse(this.trip.call(CableStation.WEST), "it has just left");
        ticksUntil(Event.ARRIVES, 1);
        ticksUntil(Event.ENDS, 1);
        ticksUntil(Event.LEAVES, 0);
        assertEquals(CableStation.WEST, this.trip.goal());
        ticksUntil(Event.ARRIVES, 0);
        ticksUntil(Event.ENDS, 0);
        nothingHappens(500, 0);
    }

    /** Somebody calls it to where it is going anyway. */
    @Test
    void aCallToItsGoalIsDoneThen() {
        ticksUntil(Event.LEAVES, 1);
        assertFalse(this.trip.call(CableStation.EAST));
        ticksUntil(Event.ARRIVES, 1);
        ticksUntil(Event.ENDS, 1);
        nothingHappens(500, 0);
    }

    @Test
    void somethingInTheWay() {
        this.trip.call(CableStation.EAST);
        ticksUntil(Event.LEAVES, 0);
        this.trip.stay();
        nothingHappens(500, 0);
        assertEquals(CableStation.WEST, this.trip.goal());
        assertTrue(this.trip.isWaiting());
    }
}
