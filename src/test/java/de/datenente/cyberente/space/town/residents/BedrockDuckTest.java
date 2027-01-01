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

import de.datenente.cyberente.space.town.residents.DuckAnimation.Activity;
import de.datenente.cyberente.updater.Version;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class BedrockDuckTest {

    /** The numbers of the resource pack, see {@code docs/quakenburg.md} there. */
    @Test
    void theLegTellsWhatItDoes() {
        List<Double> legs = Stream.of(Activity.STAND, Activity.WALK, Activity.SWIM, Activity.QUACK, Activity.SIT)
                .map(activity -> BedrockDuck.leg(activity).z())
                .toList();
        assertEquals(List.of(0.0, 15.0, 25.0, 35.0, 45.0), legs);
    }

    @Test
    void anOlderPackHasNoDucks() {
        assertFalse(Ducks.isIn(Version.of(6, 6, 0)));
        assertTrue(Ducks.isIn(Version.of(6, 7, 0)));
        assertTrue(Ducks.isIn(Version.of(7, 0, 0)));
    }
}
