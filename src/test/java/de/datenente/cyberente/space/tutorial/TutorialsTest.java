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
package de.datenente.cyberente.space.tutorial;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

class TutorialsTest {

    private static final List<TutorialStop> ALL = List.of(TutorialStop.values());

    private static final List<TutorialStop> MAIN = List.of(
            TutorialStop.WELCOME,
            TutorialStop.STATION,
            TutorialStop.MENU,
            TutorialStop.SUIT,
            TutorialStop.VEHICLE,
            TutorialStop.FAREWELL);

    @Test
    void itGoesOnAtTheChosenStop() {
        assertEquals(MAIN, Tutorials.from(null, ALL));
        assertEquals(List.of(TutorialStop.VEHICLE, TutorialStop.FAREWELL), Tutorials.from(TutorialStop.VEHICLE, ALL));
    }

    @Test
    void oneOfTheSideStandsAlone() {
        assertEquals(List.of(TutorialStop.MARS), Tutorials.from(TutorialStop.MARS, ALL));
        assertEquals(MAIN, Tutorials.from(TutorialStop.MARS, MAIN));
        List<TutorialStop> sorted = Tutorials.mainFirst(ALL);
        assertEquals(MAIN, sorted.subList(0, MAIN.size()));
        assertEquals(ALL.size(), sorted.size());
    }

    /** Its hall is not built, or its feature is off now. */
    @Test
    void theNextOneIsTakenForAStopThatIsGone() {
        List<TutorialStop> rest = List.of(TutorialStop.WELCOME, TutorialStop.VEHICLE, TutorialStop.FAREWELL);
        assertEquals(List.of(TutorialStop.VEHICLE, TutorialStop.FAREWELL), Tutorials.from(TutorialStop.SUIT, rest));
        List<TutorialStop> start = List.of(TutorialStop.WELCOME);
        assertEquals(start, Tutorials.from(TutorialStop.FAREWELL, start));
    }

    /** They are saved on players. */
    @Test
    void theIdsStay() {
        assertEquals(
                List.of(
                        "welcome",
                        "station",
                        "menu",
                        "suit",
                        "vehicle",
                        "moon",
                        "mars",
                        "earth",
                        "verdania",
                        "farewell"),
                Arrays.stream(TutorialStop.values()).map(TutorialStop::id).toList());
    }
}
