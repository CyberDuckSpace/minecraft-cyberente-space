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
package de.datenente.cyberente.space.storage;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

/** Every slot of a compartment is somewhere in the window, and only once. */
class StorageLayoutTest {

    private static void showsEverySlotOnce(StorageLayout layout) {
        int[] shown = IntStream.range(0, layout.pages())
                .flatMap(page -> IntStream.range(0, layout.size()).map(slot -> layout.slotAt(page, slot)))
                .filter(slot -> slot != StorageLayout.NONE)
                .toArray();
        assertEquals(layout.slots(), shown.length);
        assertEquals(layout.slots(), IntStream.of(shown).distinct().count());
    }

    @Test
    void withoutButtonsTheWindowIsTheCompartment() {
        StorageLayout layout = new StorageLayout(27, false);
        assertEquals(27, layout.size());
        assertEquals(1, layout.pages());
        showsEverySlotOnce(layout);
    }

    @Test
    void aSmallBoxHasOneRowMore() {
        StorageLayout layout = new StorageLayout(27, true);
        assertEquals(36, layout.size());
        assertEquals(1, layout.pages());
        showsEverySlotOnce(layout);
    }

    @Test
    void aLargeBoxHasASecondPage() {
        StorageLayout layout = new StorageLayout(54, true);
        assertEquals(54, layout.size());
        assertEquals(2, layout.pages());
        assertEquals(45, layout.slotAt(1, 0));
        assertEquals(StorageLayout.NONE, layout.slotAt(1, 9));
        assertEquals(StorageLayout.NONE, layout.slotAt(0, 45));
        showsEverySlotOnce(layout);
    }
}
