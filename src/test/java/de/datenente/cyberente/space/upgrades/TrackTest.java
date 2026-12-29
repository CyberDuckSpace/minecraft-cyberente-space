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
package de.datenente.cyberente.space.upgrades;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.datenente.cyberente.space.upgrades.Track.Step;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.Test;

class TrackTest {

    private final AtomicBoolean enabled = new AtomicBoolean(true);
    private final Track<String> track = new Track<>(
            List.of(new Step<>("one", new Price(1, 0, 0)), new Step<>("two", new Price(2, 0, 0))), this.enabled::get);

    @Test
    void everyLevelHasItsValues() {
        assertTrue(this.track.at(0).isEmpty(), "as it was made");
        assertEquals("one", this.track.at(1).orElseThrow());
        assertEquals("two", this.track.at(2).orElseThrow());
        assertEquals("two", this.track.at(3).orElseThrow(), "the file has fewer levels now");
    }

    @Test
    void switchedOffNoLevelCounts() {
        this.enabled.set(false);
        assertTrue(this.track.at(2).isEmpty());
        assertFalse(this.track.isOn());
        this.enabled.set(true);
        assertEquals("two", this.track.at(2).orElseThrow(), "nothing is forgotten");
    }

    @Test
    void withoutLevelsItIsNeverOn() {
        assertFalse(new Track<String>(List.of(), () -> true).isOn());
        assertTrue(Track.none().at(1).isEmpty());
    }
}
