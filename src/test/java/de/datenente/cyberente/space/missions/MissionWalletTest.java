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
import de.datenente.cyberente.money.CoinItems;
import de.datenente.cyberente.money.CoinItems.Outcome;
import de.datenente.cyberente.money.MoneyService;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.missions.SQLPoints.Payment;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Logger;
import org.bukkit.entity.Player;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class MissionWalletTest {

    private static final UUID PLAYER = new UUID(1, 2);

    private final MissionDatabase database = mock();
    private final MoneyService money = mock();
    private final Player player = mock();
    private @Nullable CoinItems coins = mock();

    @BeforeEach
    void pointsAreDue() {
        when(this.database.duePayment(PLAYER))
                .thenReturn(CompletableFuture.completedFuture(Optional.of(new Payment("key", 25))));
        when(this.database.finishPayment(any(), anyString())).thenReturn(CompletableFuture.completedFuture(null));
        when(this.player.getUniqueId()).thenReturn(PLAYER);
        when(this.database.dueCoinItems(PLAYER))
                .thenReturn(CompletableFuture.completedFuture(
                        List.of(new CoinReward("one", 30), new CoinReward("two", 40))));
        when(this.database.finishCoinItem(any(), anyString())).thenReturn(CompletableFuture.completedFuture(null));
    }

    private MissionWallet wallet(MoneyService service) {
        return new MissionWallet(
                Logger.getAnonymousLogger(),
                mock(TaskScheduler.class),
                mock(Messages.class),
                this.database,
                () -> Optional.ofNullable(service),
                () -> Optional.ofNullable(this.coins));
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

    // region Items with money
    private List<Long> handOut(CompletableFuture<Outcome> first, CompletableFuture<Outcome> second) {
        when(this.coins.give(eq(this.player), eq(30L), anyString(), eq("one"))).thenReturn(first);
        when(this.coins.give(eq(this.player), eq(40L), anyString(), eq("two"))).thenReturn(second);
        List<Long> given = new ArrayList<>();
        wallet(this.money).handOutItems(this.player, given::add).join();
        return given;
    }

    private static CompletableFuture<Outcome> outcome(Outcome outcome) {
        return CompletableFuture.completedFuture(outcome);
    }

    @Test
    void everyDueItemIsGivenWithItsKey() {
        assertEquals(List.of(30L), handOut(outcome(Outcome.ITEM), outcome(Outcome.ACCOUNT)));
        verify(this.database).finishCoinItem(PLAYER, "one");
        verify(this.database).finishCoinItem(PLAYER, "two");
    }

    /** After a crash in between: it was given, but nobody could write that down. */
    @Test
    void anItemFromBeforeIsNotGivenAgain() {
        assertEquals(List.of(), handOut(outcome(Outcome.ALREADY_GIVEN), outcome(Outcome.ALREADY_GIVEN)));
        verify(this.database).finishCoinItem(PLAYER, "one");
    }

    @Test
    void withoutTheDatabaseItStaysDue() {
        CompletableFuture<Outcome> failed = CompletableFuture.failedFuture(new IllegalStateException("no database"));
        assertEquals(List.of(40L), handOut(failed, outcome(Outcome.ITEM)));
        verify(this.database, never()).finishCoinItem(PLAYER, "one");
        verify(this.database).finishCoinItem(PLAYER, "two");
    }

    @Test
    void whileThereAreNoSuchItemsTheMoneyGoesOntoTheAccount() {
        this.coins = null;
        when(this.money.deposit(eq(PLAYER), anyLong(), anyString(), eq("one")))
                .thenReturn(answer(Booking.Status.BOOKED));
        when(this.money.deposit(eq(PLAYER), anyLong(), anyString(), eq("two")))
                .thenReturn(answer(Booking.Status.ACCOUNT_FULL));
        wallet(this.money).handOutItems(this.player, amount -> {}).join();
        verify(this.database).finishCoinItem(PLAYER, "one");
        verify(this.database, never()).finishCoinItem(PLAYER, "two");
    }

    @Test
    void withoutMoneyTheItemsStayDue() {
        wallet(null).handOutItems(this.player, amount -> {}).join();
        verifyNoInteractions(this.database);
    }
    // endregion
}
