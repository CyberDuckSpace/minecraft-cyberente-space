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
package de.datenente.cyberente.space.payments;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import de.datenente.cyberente.money.Booking;
import de.datenente.cyberente.money.MoneyService;
import de.datenente.cyberente.space.payments.Cashier.Charge;
import de.datenente.cyberente.space.payments.Cashier.Outcome;
import de.datenente.cyberente.space.payments.Cashier.Reservation;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.Test;

class CashierTest {

    private static final Charge CHARGE = new Charge(UUID.randomUUID(), 10, "test", "key");

    private final MoneyService money = mock(MoneyService.class);
    private final Cashier cashier = new Cashier(mock(Payouts.class), () -> Optional.of(this.money));
    private final CompletableFuture<Booking> payment = new CompletableFuture<>();

    /** Writes down which steps were done. */
    private static final class Steps implements Reservation {
        private final List<String> done = new ArrayList<>();
        private boolean isThere = true;

        @Override
        public CompletableFuture<Boolean> reserve() {
            this.done.add("reserve");
            return CompletableFuture.completedFuture(this.isThere);
        }

        @Override
        public CompletableFuture<?> finish() {
            this.done.add("finish");
            return CompletableFuture.completedFuture(null);
        }

        @Override
        public CompletableFuture<?> takeBack() {
            this.done.add("take back");
            return CompletableFuture.completedFuture(null);
        }
    }

    private static Booking booking(boolean isDone) {
        Booking booking = mock(Booking.class);
        when(booking.isDone()).thenReturn(isDone);
        when(booking.balance()).thenReturn(7L);
        return booking;
    }

    private CompletableFuture<Outcome> charge(Steps steps) {
        when(this.money.withdraw(any(), anyLong(), anyString(), anyString())).thenReturn(this.payment);
        return this.cashier.charge(CHARGE, steps).thenApply(Cashier.Receipt::outcome);
    }

    @Test
    void finishesOnlyWhatIsPaid() {
        Steps steps = new Steps();
        CompletableFuture<Outcome> outcome = charge(steps);
        assertEquals(List.of("reserve"), steps.done);
        this.payment.complete(booking(true));
        assertEquals(Outcome.PAID, outcome.join());
        assertEquals(List.of("reserve", "finish"), steps.done);
    }

    @Test
    void takesBackWhatIsRefused() {
        Steps steps = new Steps();
        this.payment.complete(booking(false));
        assertEquals(Outcome.NOT_ENOUGH, charge(steps).join());
        assertEquals(List.of("reserve", "take back"), steps.done);
    }

    /** The money may be gone or not: only another try with the same key can tell. */
    @Test
    void leavesTheReservationIfNobodyKnows() {
        Steps steps = new Steps();
        this.payment.completeExceptionally(new IllegalStateException("no database"));
        assertEquals(Outcome.LATER, charge(steps).join());
        assertEquals(List.of("reserve"), steps.done);
    }

    @Test
    void takesNothingForWhatIsGone() {
        Steps steps = new Steps();
        steps.isThere = false;
        assertEquals(Outcome.GONE, charge(steps).join());
        verify(this.money, never()).withdraw(any(), anyLong(), anyString(), anyString());
    }

    @Test
    void triesOneAtATimeForAKey() {
        Steps first = new Steps();
        Steps second = new Steps();
        CompletableFuture<Outcome> outcome = charge(first);
        assertFalse(outcome.isDone());
        assertEquals(Outcome.LATER, charge(second).join());
        assertTrue(second.done.isEmpty());
        this.payment.complete(booking(true));
        assertEquals(Outcome.PAID, outcome.join());
        assertEquals(Outcome.PAID, charge(second).join());
    }

    @Test
    void doesNothingWithoutMoney() {
        Steps steps = new Steps();
        Cashier without = new Cashier(mock(Payouts.class), Optional::empty);
        assertEquals(Outcome.LATER, without.charge(CHARGE, steps).join().outcome());
        assertTrue(steps.done.isEmpty());
        assertTrue(without.payOut().isDone());
    }
}
