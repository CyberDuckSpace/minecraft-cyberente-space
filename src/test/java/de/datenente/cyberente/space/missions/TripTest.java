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
package de.datenente.cyberente.space.missions;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.Set;
import org.junit.jupiter.api.Test;

class TripTest {

    private static final Way FIELD = new Way.At(210, -95, "moon", Planet.MOON, null);
    private static final Way GARAGE = new Way.At(0, 31, "moon", Planet.MOON, Way.Room.GARAGE);

    @Test
    void bothWaysOnlyWhileSomeAreBroughtAndOthersAreOutThere() {
        assertEquals(Trip.OUT, Trip.of(0, 3));
        assertEquals(Trip.BOTH, Trip.of(1, 3));
        assertEquals(Trip.BACK, Trip.of(3, 3));
        assertEquals(Trip.BACK, Trip.of(4, 3), "more than needed");
    }

    @Test
    void onlyWhatMattersIsShown() {
        assertEquals(FIELD, Trip.OUT.target(FIELD, GARAGE));
        assertNull(Trip.OUT.delivery(FIELD, GARAGE));
        assertNull(Trip.BACK.target(FIELD, GARAGE));
        assertEquals(GARAGE, Trip.BACK.delivery(FIELD, GARAGE));
        assertEquals(FIELD, Trip.BOTH.target(FIELD, GARAGE));
        assertEquals(GARAGE, Trip.BOTH.delivery(FIELD, GARAGE));
    }

    /** For example ore: it can be found anywhere. */
    @Test
    void withoutATargetTheDeliveryStays() {
        Way luna = new Way.By(Set.of(Leader.LUNA));
        for (Trip trip : Trip.values()) {
            assertNull(trip.target(null, luna));
            assertEquals(luna, trip.delivery(null, luna));
        }
    }

    @Test
    void withNowhereToBringItTheTargetStays() {
        for (Trip trip : Trip.values()) assertEquals(FIELD, trip.target(FIELD, new Way.OnSite()));
    }
}
