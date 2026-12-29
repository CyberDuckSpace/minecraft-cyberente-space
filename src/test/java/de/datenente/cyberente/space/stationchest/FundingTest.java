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

import static org.junit.jupiter.api.Assertions.assertEquals;

import de.datenente.cyberente.space.stationchest.Funding.Paid;
import de.datenente.cyberente.space.storage.Growth;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.TreeMap;
import org.junit.jupiter.api.Test;

class FundingTest {

    private static final Growth GROWTH = new Growth(List.of(10L, 20L, 30L), List.of(100L), 2);
    private static final long ALL = 160;

    private static Funding begin() {
        return new Funding(new TreeMap<>(Map.of(1, Growth.FIRST_SLOTS)), 0);
    }

    @Test
    void severalPayForOneRow() {
        Funding now = begin().pay(GROWTH, 4).now();
        assertEquals(Map.of(1, 27), now.sizes());
        assertEquals(Optional.of(6L), now.missing(GROWTH));
        now = now.pay(GROWTH, 6).now();
        assertEquals(Map.of(1, 36), now.sizes());
        assertEquals(0, now.paid());
    }

    /** Two have paid the rest at the same time. */
    @Test
    void tooMuchCountsForTheNextOne() {
        Paid paid = begin().pay(GROWTH, 25);
        assertEquals(new Paid(new Funding(new TreeMap<>(Map.of(1, 36)), 15), 0), paid);
    }

    @Test
    void whenEverythingIsBoughtTheRestComesBack() {
        Paid paid = begin().pay(GROWTH, ALL + 7);
        assertEquals(Map.of(1, 54, 2, 54), paid.now().sizes());
        assertEquals(7, paid.refund());
        assertEquals(Optional.empty(), paid.now().missing(GROWTH));
        assertEquals(5, paid.now().pay(GROWTH, 5).refund());
    }

    @Test
    void noCoinIsLostInAnyOrder() {
        Random random = new Random(1);
        for (int round = 0; round < 200; round++) {
            Funding now = begin();
            long paid = 0;
            long back = 0;
            while (now.missing(GROWTH).isPresent()) {
                long amount = 1 + random.nextInt(70);
                Paid step = now.pay(GROWTH, amount);
                paid += amount;
                back += step.refund();
                now = step.now();
            }
            assertEquals(ALL, paid - back - now.paid());
            assertEquals(0, now.paid());
        }
    }
}
