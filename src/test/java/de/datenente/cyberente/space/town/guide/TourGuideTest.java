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
package de.datenente.cyberente.space.town.guide;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.datenente.cyberente.space.town.TownLayout.Kind;
import de.datenente.cyberente.space.town.TownLayout.Spot;
import de.datenente.cyberente.space.town.build.TownBlueprint;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

class TourGuideTest {

    private static final List<Spot> STOPS = TownBlueprint.create().layout().spots(Kind.TOUR);

    private static List<String> ids(List<Spot> stops) {
        return stops.stream().map(Spot::id).toList();
    }

    @Test
    void aTourGoesOnAtTheChosenStop() {
        List<String> all = ids(STOPS);
        assertEquals(all, ids(TourGuide.from(null, STOPS)));
        for (TourStop stop : TourStop.values()) {
            List<String> rest = ids(TourGuide.from(stop, STOPS));
            assertEquals(stop.spot(), rest.getFirst());
            assertEquals(all.subList(all.size() - rest.size(), all.size()), rest);
        }
    }

    @Test
    void aStopThatIsGoneMeansTheWholeTour() {
        List<Spot> rest = STOPS.subList(1, STOPS.size());
        assertEquals(rest, TourGuide.from(TourStop.at(STOPS.getFirst().id()).orElseThrow(), rest));
    }

    /** The menu shows them in this order. */
    @Test
    void theStopsAreThoseOfTheTown() {
        assertEquals(
                ids(STOPS), Arrays.stream(TourStop.values()).map(TourStop::spot).toList());
        assertTrue(TourStop.at("").isEmpty());
    }
}
