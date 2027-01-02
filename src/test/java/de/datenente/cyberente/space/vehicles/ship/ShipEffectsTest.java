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
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.datenente.cyberente.space.vehicles.car.CarBody;
import de.datenente.cyberente.space.vehicles.ship.flight.ShipFlight;
import org.bukkit.util.Vector;
import org.junit.jupiter.api.Test;

class ShipEffectsTest {

    private static final ShipFlight.Controls AHEAD = new ShipFlight.Controls(true, false, false, false, false, false);

    /** In front of the ship it would be in the view of the pilot. */
    @Test
    void theFireOfAFastShipIsBehindIt() {
        for (float yaw : new float[] {0, 90, 215}) {
            ShipFlight flight = new ShipFlight(yaw, 1.5);
            for (int tick = 0; tick < 200; tick++) flight.steer(AHEAD, ShipFlight.MAX_CLIMB);
            Vector behind = ShipEffects.behind(flight);
            Vector front = CarBody.offset(yaw, 0, 1);
            assertTrue(behind.dot(front) < 0);
            assertEquals(flight.maxSpeed() * ShipEffects.SEEN_LATER_TICKS, behind.length(), 0.01);
        }
    }

    @Test
    void aHoveringShipBurnsWhereItIs() {
        assertEquals(0, ShipEffects.behind(new ShipFlight(30, 1)).length(), 1.0E-6);
    }
}
