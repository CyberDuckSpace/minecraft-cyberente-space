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
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class MissionAreaTest {

    /** The landing pad of the moon lies up to this far in one of the four directions, with this radius and slope. */
    private static final int PAD_DISTANCE = 120;

    private static final int PAD_REACH = 26;

    @Test
    void aSeedAlwaysGivesTheSamePlaceAndOthersAnother() {
        for (MissionArea area : MissionArea.values()) {
            assertEquals(area.offset("player/mission/0"), area.offset("player/mission/0"));
            Set<MissionArea.Offset> places = new HashSet<>();
            for (int stage = 0; stage < 50; stage++) places.add(area.offset("player/mission/" + stage));
            assertTrue(places.size() > 45, area + " " + places.size());
        }
    }

    @Test
    void herdsStandInTheSouthBesideThePads() {
        for (int stage = 0; stage < 1000; stage++) {
            MissionArea.Offset place = MissionArea.GARAGE_SIDE.offset("a/" + stage);
            double distance = Math.hypot(place.x(), place.z());
            assertTrue(distance > 79 && distance < 111, place.toString());
            assertTrue(place.z() > PAD_REACH && Math.abs(place.x()) > PAD_REACH, place.toString());
        }
    }

    @Test
    void campsLieBetweenThePads() {
        for (int stage = 0; stage < 1000; stage++) {
            MissionArea.Offset place = MissionArea.OUTSKIRTS.offset("a/" + stage);
            double distance = Math.hypot(place.x(), place.z());
            assertTrue(distance > 99 && distance < 151, place.toString());
            assertTrue(Math.abs(place.z()) > PAD_REACH && Math.abs(place.x()) > PAD_REACH, place.toString());
        }
    }

    @Test
    void probesLieBehindThePads() {
        for (int stage = 0; stage < 1000; stage++) {
            MissionArea.Offset place = MissionArea.WILDERNESS.offset("a/" + stage);
            double distance = Math.hypot(place.x(), place.z());
            assertTrue(distance > PAD_DISTANCE + PAD_REACH && distance < 321, place.toString());
        }
    }
}
