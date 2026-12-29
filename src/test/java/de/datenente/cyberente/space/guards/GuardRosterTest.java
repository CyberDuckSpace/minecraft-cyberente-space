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
package de.datenente.cyberente.space.guards;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.datenente.cyberente.space.guards.GuardRoster.Duty;
import de.datenente.cyberente.space.moon.station.StationSite;
import de.datenente.cyberente.space.moon.station.StationZone.Station;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class GuardRosterTest {

    private static final UUID MOON = UUID.randomUUID();
    private static final Station MAIN = new Station(MOON, null);
    private static final Station SIDE = new Station(MOON, new StationSite(500, 0, false));

    private final GuardRoster roster = new GuardRoster();

    private Duty send(Station station, UUID monster) {
        return this.roster.send(station, monster).orElseThrow();
    }

    @Test
    void onlyOneComesForAMonster() {
        UUID monster = UUID.randomUUID();
        send(MAIN, monster);
        assertFalse(this.roster.isNeeded(MAIN, monster));
        assertTrue(this.roster.send(MAIN, monster).isEmpty());
        assertTrue(this.roster.isNeeded(MAIN, UUID.randomUUID()));
    }

    @Test
    void everyStationHasItsOwnFour() {
        for (int guard = 0; guard < GuardRoster.PER_STATION; guard++) send(MAIN, UUID.randomUUID());
        assertTrue(this.roster.send(MAIN, UUID.randomUUID()).isEmpty());
        assertTrue(this.roster.send(SIDE, UUID.randomUUID()).isPresent());
        Station elsewhere = new Station(UUID.randomUUID(), null);
        assertTrue(this.roster.send(elsewhere, UUID.randomUUID()).isPresent());
    }

    @Test
    void whoRestsStillCountsAndTakesTheNext() {
        UUID next = UUID.randomUUID();
        Duty duty = send(MAIN, UUID.randomUUID());
        for (int guard = 1; guard < GuardRoster.PER_STATION; guard++) send(MAIN, UUID.randomUUID());
        this.roster.rest(duty);
        assertFalse(this.roster.isNeeded(MAIN, next), "the station is full");
        assertTrue(this.roster.take(duty, next));
        this.roster.dismiss(duty);
        assertTrue(this.roster.isNeeded(MAIN, next), "the place is free and the monster too");
    }

    @Test
    void nobodyTakesTheMonsterOfAnother() {
        UUID monster = UUID.randomUUID();
        send(MAIN, monster);
        Duty other = send(MAIN, UUID.randomUUID());
        this.roster.rest(other);
        assertFalse(this.roster.take(other, monster));
    }

    @Test
    void whoIsGoneTakesNothing() {
        Duty duty = send(MAIN, UUID.randomUUID());
        this.roster.dismiss(duty);
        assertFalse(this.roster.take(duty, UUID.randomUUID()));
    }
}
