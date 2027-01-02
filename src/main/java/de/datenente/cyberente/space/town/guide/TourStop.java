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

import de.datenente.cyberente.space.tour.TourStep;
import java.util.Arrays;
import java.util.Optional;

/** What Fridolin tells about at a stop of the tour. */
enum TourStop implements TourStep {
    POND("tour_pond", "town.guide.stop.pond", "town.guide.place.pond"),
    HARBOUR("tour_harbour", "town.guide.stop.harbour", "town.guide.place.harbour"),
    WORKSHOP("tour_workshop", "town.guide.stop.workshop", "town.guide.place.workshop"),
    HALL("tour_hall", "town.guide.stop.hall", "town.guide.place.hall"),
    MARKET("tour_market", "town.guide.stop.market", "town.guide.place.market");

    private final String spot;
    private final String textKey;
    private final String nameKey;

    TourStop(String spot, String textKey, String nameKey) {
        this.spot = spot;
        this.textKey = textKey;
        this.nameKey = nameKey;
    }

    /** The spot in the layout of the town. */
    @Override
    public String id() {
        return this.spot;
    }

    @Override
    public String nameKey() {
        return this.nameKey;
    }

    String textKey() {
        return this.textKey;
    }

    /** Empty for a stop of the layout without a text: there he only waits a moment. */
    static Optional<TourStop> at(String spot) {
        return Arrays.stream(values()).filter(stop -> stop.spot.equals(spot)).findFirst();
    }
}
