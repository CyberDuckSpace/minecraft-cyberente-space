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
package de.datenente.cyberente.space.scoreboard;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import de.datenente.cyberente.money.MoneyService;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class BalancesTest {

    private static final UUID PLAYER = new UUID(1, 2);

    private final MoneyService money = mock();
    private final Balances balances = new Balances(() -> Optional.of(this.money));

    @BeforeEach
    void theDatabaseIsThere() {
        when(this.money.isAvailable()).thenReturn(true);
        when(this.money.format(5)).thenReturn("5 Space Coins");
    }

    @Test
    void readsOnlyWhenAskedTo() {
        when(this.money.balance(PLAYER)).thenReturn(CompletableFuture.completedFuture(5L));
        assertNull(this.balances.text(PLAYER));
        this.balances.read(PLAYER);
        assertEquals("5 Space Coins", this.balances.text(PLAYER));
        assertEquals("5 Space Coins", this.balances.text(PLAYER));
        verify(this.money).balance(PLAYER);
        this.balances.refresh(List.of());
        assertNull(this.balances.text(PLAYER), "the player has left");
    }

    @Test
    void aSlowDatabaseIsAskedOnce() {
        CompletableFuture<Long> answer = new CompletableFuture<>();
        when(this.money.balance(PLAYER)).thenReturn(answer);
        this.balances.read(PLAYER);
        this.balances.refresh(List.of(PLAYER));
        verify(this.money).balance(PLAYER);
        answer.complete(5L);
        this.balances.refresh(List.of(PLAYER));
        verify(this.money, times(2)).balance(PLAYER);
    }

    @Test
    void anOutageKeepsWhatWasKnown() {
        when(this.money.balance(PLAYER))
                .thenReturn(
                        CompletableFuture.completedFuture(5L),
                        CompletableFuture.failedFuture(new IllegalStateException("no database")));
        this.balances.read(PLAYER);
        this.balances.read(PLAYER);
        assertEquals("5 Space Coins", this.balances.text(PLAYER));
        when(this.money.isAvailable()).thenReturn(false);
        this.balances.read(PLAYER);
        verify(this.money, times(2)).balance(PLAYER);
    }

    @Test
    void withoutMoneyThereIsNothing() {
        Balances none = new Balances(Optional::empty);
        none.read(PLAYER);
        assertNull(none.text(PLAYER));
        verify(this.money, never()).balance(any());
    }
}
