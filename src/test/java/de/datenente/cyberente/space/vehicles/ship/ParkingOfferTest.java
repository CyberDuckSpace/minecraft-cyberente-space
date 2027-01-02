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
package de.datenente.cyberente.space.vehicles.ship;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.datenente.cyberente.space.vehicles.ship.ParkingOffer.Place;
import de.datenente.cyberente.space.vehicles.ship.flight.ShipFlight;
import org.junit.jupiter.api.Test;

class ParkingOfferTest {

    private final ParkingOffer offer = new ParkingOffer();

    @Test
    void itOpensAtOnceAndStaysWhileSomebodyWalksOverThePad() {
        assertFalse(this.offer.isOpen());
        this.offer.found(Place.PAD);
        assertEquals(Place.PAD, this.offer.place());
        for (int look = 0; look < 5; look++) {
            this.offer.found(Place.NONE);
            assertTrue(this.offer.isOpen(), "it flickers");
            this.offer.found(Place.PAD);
        }
    }

    @Test
    void itClosesWhenThereIsNothingForLonger() {
        this.offer.found(Place.PAD);
        for (int look = 0; look < ParkingOffer.PATIENCE; look++) this.offer.found(Place.NONE);
        assertFalse(this.offer.isOpen());
    }

    @Test
    void thePadAndTheGroundDoNotTakeTurns() {
        this.offer.found(Place.PAD);
        this.offer.found(Place.GROUND);
        assertEquals(Place.PAD, this.offer.place());
        this.offer.found(Place.GROUND);
        assertEquals(Place.GROUND, this.offer.place());
    }

    @Test
    void itReachesFurtherOnceItIsOpen() {
        double near = this.offer.padRange();
        assertFalse(this.offer.allowsGround(0.2, 10));
        assertFalse(this.offer.allowsGround(0, 45));
        this.offer.found(Place.GROUND);
        assertTrue(this.offer.padRange() > near);
        assertTrue(this.offer.allowsGround(-0.2, 10));
        assertTrue(this.offer.allowsGround(0, 45));
        this.offer.close();
        assertEquals(near, this.offer.padRange());
    }

    /** Whoever flies past wants to go somewhere else. */
    @Test
    void groundIsOnlyForSlowAndLowShips() {
        assertTrue(this.offer.allowsGround(0, 10));
        assertFalse(this.offer.allowsGround(ShipFlight.MAX_SPEED, 10));
        assertFalse(this.offer.allowsGround(0, 100));
    }
}
