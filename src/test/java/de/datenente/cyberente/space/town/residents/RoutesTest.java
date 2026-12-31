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
package de.datenente.cyberente.space.town.residents;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.datenente.cyberente.space.town.TownLayout.Movement;
import de.datenente.cyberente.space.town.residents.Routes.Leg;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

class RoutesTest {

    private final Routes routes = new Routes(SmallTown.LAYOUT);

    private Optional<List<String>> way(String from, String to, Set<Movement> allowed) {
        return this.routes
                .find(from, to, allowed)
                .map(legs -> legs.stream().map(leg -> leg.to().id()).toList());
    }

    /** 10 blocks through the water take as long as 17 on foot. */
    @Test
    void theShortestWayCountsSwimmingAsSlower() {
        assertEquals(Optional.of(List.of("b", "c", "jetty")), way("a", "jetty", Routes.EVERYWHERE));
        assertEquals(Optional.of(List.of("swim")), way("a", "swim", Routes.EVERYWHERE));
    }

    @Test
    void waysLeadInBothDirectionsAndKnowHowOneMoves() {
        List<Leg> legs = this.routes.find("swim", "b", Routes.EVERYWHERE).orElseThrow();
        assertEquals(
                List.of(Movement.SWIM, Movement.WALK),
                legs.stream().map(Leg::movement).toList());
        assertEquals("b", legs.getLast().to().id());
    }

    @Test
    void onFootNobodyGetsIntoTheWaterOrThroughADoor() {
        assertFalse(this.routes.isReachable("a", "swim", Routes.ON_FOOT));
        assertFalse(this.routes.isReachable("a", "home", Routes.EVERYWHERE));
        assertFalse(this.routes.isReachable("a", "far", Routes.EVERYWHERE));
        assertTrue(this.routes.isReachable("a", "door", Routes.ON_FOOT));
    }

    @Test
    void whoIsThereHasNothingToGo() {
        assertEquals(Optional.of(List.of()), way("a", "a", Routes.ON_FOOT));
    }
}
