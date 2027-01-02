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
package de.datenente.cyberente.space.stationchest;

import static de.datenente.cyberente.space.shop.TestItems.item;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import de.datenente.cyberente.space.stationchest.ClickQueue.Click;
import org.junit.jupiter.api.Test;

class ClickQueueTest {

    private static final String DIAMOND = "diamond";

    private final ClickQueue clicks = new ClickQueue();

    private static Click click(boolean isOwn, boolean isPart, int seen) {
        return new Click(0, isOwn, isPart, item(DIAMOND, seen));
    }

    @Test
    void oneAfterTheOtherAndNotTooMany() {
        for (int slot = 0; slot < ClickQueue.LIMIT + 5; slot++) {
            this.clicks.add(new Click(slot, true, false, item(DIAMOND, 1)));
        }
        for (int slot = 0; slot < ClickQueue.LIMIT; slot++) {
            Click next = this.clicks.next();
            assertNotNull(next);
            assertEquals(slot, next.slot());
        }
        assertNull(this.clicks.next());
    }

    @Test
    void nothingStaysAfterClearing() {
        this.clicks.add(click(true, false, 1));
        this.clicks.clear();
        assertNull(this.clicks.next());
    }

    @Test
    void onlyWhatWasSeenIsMoved() {
        Click whole = click(true, false, 10);
        assertEquals(10, whole.amount(item(DIAMOND, 10)));
        assertEquals(10, whole.amount(item(DIAMOND, 30)));
        assertEquals(4, whole.amount(item(DIAMOND, 4)));
        assertEquals(0, whole.amount(item("dirt", 10)));
        assertEquals(0, whole.amount(null));
    }

    @Test
    void aPartIsOneOfTheOwnItemsOrHalfOfThoseInTheChest() {
        assertEquals(1, click(true, true, 10).amount(item(DIAMOND, 10)));
        assertEquals(5, click(false, true, 9).amount(item(DIAMOND, 9)));
        // The click before has taken half of it
        assertEquals(3, click(false, true, 9).amount(item(DIAMOND, 5)));
        assertEquals(0, click(false, true, 9).amount(null));
    }
}
