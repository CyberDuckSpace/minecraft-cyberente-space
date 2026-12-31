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
package de.datenente.cyberente.space.missions;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.datenente.cyberente.space.missions.SQLPoints.Payment;
import org.junit.jupiter.api.Test;

class SQLPointsTest {

    private final SQLPoints points = new SQLPoints("server", "player");

    @Test
    void nothingEarnedNothingDue() {
        assertTrue(this.points.duePayment().isEmpty());
    }

    @Test
    void anUnfinishedPaymentStaysTheSame() {
        this.points.add(10);
        Payment first = this.points.duePayment().orElseThrow();
        assertEquals(10, first.amount());
        this.points.add(25);
        assertEquals(first, this.points.duePayment().orElseThrow());
    }

    @Test
    void theRestGetsItsOwnPayment() {
        this.points.add(10);
        Payment first = this.points.duePayment().orElseThrow();
        this.points.add(25);
        this.points.finishPayment(first.key());
        Payment second = this.points.duePayment().orElseThrow();
        assertEquals(25, second.amount());
        assertNotEquals(first.key(), second.key());
        this.points.finishPayment(second.key());
        assertTrue(this.points.duePayment().isEmpty());
    }

    @Test
    void anOldKeyEndsNothing() {
        this.points.add(10);
        Payment first = this.points.duePayment().orElseThrow();
        this.points.finishPayment(first.key());
        this.points.add(5);
        Payment second = this.points.duePayment().orElseThrow();
        this.points.finishPayment(first.key());
        assertEquals(second, this.points.duePayment().orElseThrow());
    }

    @Test
    void theKeyFitsTheMoneyLog() {
        this.points.add(1);
        String key = this.points.duePayment().orElseThrow().key();
        assertTrue(key.length() <= 64 && key.chars().allMatch(c -> c > ' ' && c < 127), key);
    }
}
