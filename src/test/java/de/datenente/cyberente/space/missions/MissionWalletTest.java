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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.money.Booking;
import de.datenente.cyberente.money.MoneyService;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.missions.SQLPoints.Payment;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Logger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class MissionWalletTest {

    private static final UUID PLAYER = new UUID(1, 2);

    private final MissionDatabase database = mock();
    private final MoneyService money = mock();

    @BeforeEach
    void pointsAreDue() {
        when(this.database.duePayment(PLAYER))
                .thenReturn(CompletableFuture.completedFuture(Optional.of(new Payment("key", 25))));
        when(this.database.finishPayment(any(), anyString())).thenReturn(CompletableFuture.completedFuture(null));
    }

    private MissionWallet wallet(MoneyService service) {
        return new MissionWallet(
                Logger.getAnonymousLogger(),
                mock(TaskScheduler.class),
                mock(Messages.class),
                this.database,
                () -> Optional.ofNullable(service));
    }

    private long payOut(CompletableFuture<Booking> answer) {
        when(this.money.deposit(eq(PLAYER), anyLong(), anyString(), anyString()))
                .thenReturn(answer);
        return wallet(this.money).payOut(PLAYER).join();
    }

    private static CompletableFuture<Booking> answer(Booking.Status status) {
        return CompletableFuture.completedFuture(new Booking(status, null, null));
    }

    @Test
    void aPaymentIsBookedWithItsKeyAndFinished() {
        assertEquals(25, payOut(answer(Booking.Status.BOOKED)));
        verify(this.money).deposit(eq(PLAYER), eq(25L), anyString(), eq("key"));
        verify(this.database).finishPayment(PLAYER, "key");
    }

    @Test
    void aRepeatedPaymentIsFinishedToo() {
        payOut(answer(Booking.Status.ALREADY_BOOKED));
        verify(this.database).finishPayment(PLAYER, "key");
    }

    @Test
    void aFullAccountKeepsThePaymentDue() {
        assertEquals(0, payOut(answer(Booking.Status.ACCOUNT_FULL)));
        verify(this.database, never()).finishPayment(any(), anyString());
    }

    @Test
    void aFailureKeepsThePaymentDue() {
        assertEquals(0, payOut(CompletableFuture.failedFuture(new IllegalStateException("no database"))));
        verify(this.database, never()).finishPayment(any(), anyString());
    }

    @Test
    void withoutMoneyThePointsStay() {
        assertEquals(0, wallet(null).payOut(PLAYER).join());
        verifyNoInteractions(this.database);
    }
}
