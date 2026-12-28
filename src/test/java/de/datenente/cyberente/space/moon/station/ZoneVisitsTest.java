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

import de.datenente.cyberente.space.moon.station.ZoneVisits.Step;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ZoneVisitsTest {

    static final UUID PLAYER = UUID.randomUUID();
    static final UUID MOON = UUID.randomUUID();
    static final UUID MARS = UUID.randomUUID();

    final ZoneVisits visits = new ZoneVisits();

    Step inside() {
        return this.visits.move(PLAYER, MOON, true, true);
    }

    Step close() {
        return this.visits.move(PLAYER, MOON, false, true);
    }

    Step away() {
        return this.visits.move(PLAYER, MOON, false, false);
    }

    @Test
    void eachWayIsToldOnce() {
        assertEquals(Step.NONE, away());
        assertEquals(Step.NONE, close(), "not inside yet");
        assertEquals(Step.ENTERED, inside());
        assertEquals(Step.NONE, inside());
        assertEquals(Step.LEFT, away());
        assertEquals(Step.NONE, away());
        assertEquals(Step.ENTERED, inside());
    }

    @Test
    void walkingAlongTheBorderIsQuiet() {
        inside();
        for (int step = 0; step < 10; step++) {
            assertEquals(Step.NONE, close());
            assertEquals(Step.NONE, inside());
        }
        close();
        assertEquals(Step.LEFT, away());
        assertEquals(Step.NONE, close());
    }

    @Test
    void anotherWorldIsNoWayOut() {
        inside();
        assertEquals(Step.NONE, this.visits.move(PLAYER, MARS, false, false));
        assertEquals(Step.ENTERED, inside(), "back again");
        assertEquals(Step.ENTERED, this.visits.move(PLAYER, MARS, true, true), "from zone to zone");
    }

    @Test
    void forgottenPlayersStartAnew() {
        inside();
        this.visits.forget(PLAYER);
        assertEquals(Step.NONE, away());
        inside();
        this.visits.clear();
        assertEquals(Step.ENTERED, inside());
    }
}
