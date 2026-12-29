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
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.Test;

class TrackTest {

    private static final Figure POWER = Figure.whole("power", 0, 9);
    private static final Figure WIDTH = Figure.whole("width", 5, 0);
    private static final DeviceValue DAMAGE = new DeviceValue(ValueKind.DAMAGE, 3, POWER);
    private static final DeviceValue RANGE = new DeviceValue(ValueKind.RANGE, 3, WIDTH);
    private static final Device DEVICE = new Device("any", "any", DAMAGE, RANGE);

    private final AtomicBoolean enabled = new AtomicBoolean(true);
    private final Track<List<Integer>> track = track(Map.of(DAMAGE, List.of(step(POWER, 1), step(POWER, 2))));

    private Track<List<Integer>> track(Map<DeviceValue, List<Step>> steps) {
        return new Track<>(
                DEVICE, steps, this.enabled::get, strength -> List.of(strength.whole(POWER), strength.whole(WIDTH)));
    }

    private static Step step(Figure figure, double number) {
        return new Step(Map.of(figure, number), new Price(1, 0, 0));
    }

    @Test
    void everyLevelHasItsFigures() {
        assertEquals(List.of(0, 5), this.track.at(Levels.NONE), "as it was made");
        assertEquals(List.of(1, 5), this.track.at(Levels.NONE.with(DAMAGE, 1)));
        assertEquals(List.of(2, 5), this.track.at(Levels.NONE.with(DAMAGE, 2)));
        assertEquals(List.of(2, 5), this.track.at(Levels.NONE.with(DAMAGE, 3)), "the file has fewer levels now");
        assertEquals(List.of(2, 5), this.track.at(Levels.single(2)), "the other one has no levels at all");
    }

    @Test
    void theValuesAreIndependent() {
        Track<List<Integer>> both =
                track(Map.of(DAMAGE, List.of(step(POWER, 1)), RANGE, List.of(step(WIDTH, 4), step(WIDTH, 3))));
        assertEquals(List.of(0, 3), both.at(Levels.NONE.with(RANGE, 2)));
        assertEquals(List.of(1, 3), both.at(Levels.NONE.with(RANGE, 2).with(DAMAGE, 1)));
    }

    @Test
    void switchedOffNoLevelCounts() {
        this.enabled.set(false);
        assertEquals(List.of(0, 5), this.track.at(Levels.single(2)));
        assertFalse(this.track.isOn());
        this.enabled.set(true);
        assertEquals(List.of(2, 5), this.track.at(Levels.single(2)), "nothing is forgotten");
    }

    @Test
    void withoutLevelsItIsNeverOn() {
        assertTrue(this.track.isOn());
        assertFalse(track(Map.of()).isOn());
        assertFalse(track(Map.of(DAMAGE, List.of())).isOn());
    }
}
