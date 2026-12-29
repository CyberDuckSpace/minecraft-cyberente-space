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
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.datenente.cyberente.space.storage.Shelf.Page;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ShelfTest {

    @Test
    void theFirstPageIsAlwaysThere() {
        assertEquals(Map.of(1, new Page(0, 27)), Shelf.EMPTY.pages());
        assertEquals(Map.of(1, new Page(0, 27)), Shelf.EMPTY.withDelivery().pages());
    }

    /** Each row of the table is one shelf. */
    @Test
    void theRowsOfABaseAreAddedUp() {
        Shelf shelf = Shelf.EMPTY
                .with(2, new Page(7, 54))
                .and(Shelf.EMPTY.with(1, new Page(50, 54)))
                .and(Shelf.EMPTY.withDelivery());
        assertEquals(Map.of(1, 54, 2, 54), shelf.sizes());
        assertEquals(57, shelf.used());
        assertEquals(108, shelf.slots());
        assertTrue(shelf.isDelivered());
    }
}
