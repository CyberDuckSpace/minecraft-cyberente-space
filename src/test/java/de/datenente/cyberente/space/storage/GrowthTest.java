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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.datenente.cyberente.space.storage.Growth.Step;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.SortedMap;
import java.util.TreeMap;
import org.junit.jupiter.api.Test;

class GrowthTest {

    private static final Growth GROWTH = new Growth(List.of(10L, 20L, 30L), List.of(100L, 200L), 2);

    private static Optional<Step> next(Map<Integer, Integer> pages) {
        return GROWTH.next(new TreeMap<>(pages));
    }

    /** Buys until there is nothing left. */
    @Test
    void itGrowsByRowsAndThenByAPage() {
        SortedMap<Integer, Integer> pages = new TreeMap<>(Map.of(1, Growth.FIRST_SLOTS));
        long paid = 0;
        for (Step step = GROWTH.next(pages).orElseThrow();
                step != null;
                step = GROWTH.next(pages).orElse(null)) {
            assertTrue(StorageDatabase.isNext(pages, step), "refused: " + step);
            pages.put(step.page(), step.slots());
            assertFalse(StorageDatabase.isNext(pages, step), "bought twice: " + step);
            paid += step.price();
        }
        assertEquals(Map.of(1, 54, 2, 54), pages);
        assertEquals(10 + 20 + 30 + 100, paid);
        assertEquals(Growth.ROWS_TO_BUY, GROWTH.rowPrices().size());
    }

    @Test
    void eachRowHasItsPrice() {
        assertEquals(Optional.of(new Step(1, 36, false, 10)), next(Map.of(1, 27)));
        assertEquals(Optional.of(new Step(1, 54, false, 30)), next(Map.of(1, 45)));
        assertEquals(Optional.of(new Step(2, 54, true, 100)), next(Map.of(1, 54)));
    }

    /** What was bought before there was a limit stays, there is only no more. */
    @Test
    void whoeverHasMorePagesKeepsThem() {
        assertEquals(Optional.empty(), next(Map.of(1, 54, 2, 54, 3, 54, 4, 54)));
        assertEquals(Optional.empty(), next(Map.of(1, 54, 2, 54)));
    }

    @Test
    void withoutAPriceNothingIsSold() {
        Growth none = new Growth(List.of(), List.of(), 2);
        assertEquals(Optional.empty(), none.next(new TreeMap<>(Map.of(1, 27))));
        assertEquals(Optional.empty(), none.next(new TreeMap<>(Map.of(1, 54))));
        Growth onlyRow = new Growth(List.of(10L), List.of(5L), 2);
        assertEquals(Optional.empty(), onlyRow.next(new TreeMap<>(Map.of(1, 36))));
    }

    /** An old menu must not sell a page that is there or skip one. */
    @Test
    void onlyTheNextStepIsSold() {
        SortedMap<Integer, Integer> pages = new TreeMap<>(Map.of(1, 36));
        assertFalse(StorageDatabase.isNext(pages, new Step(1, 36, false, 1)));
        assertFalse(StorageDatabase.isNext(pages, new Step(1, 54, false, 1)));
        assertFalse(StorageDatabase.isNext(pages, new Step(3, 54, true, 1)));
        assertTrue(StorageDatabase.isNext(pages, new Step(1, 45, false, 1)));
    }
}
