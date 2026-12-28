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
package de.datenente.cyberente.space.worlds;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import de.datenente.cyberente.scheduler.TaskHandle;
import de.datenente.cyberente.scheduler.TaskScheduler;
import java.util.function.Consumer;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

class SafeFallTest {

    @Test
    void theFallIsFastAndCaughtOnceBeforeTheGround() {
        assertEquals(SafeFall.FAST, SafeFall.push(100, 0.3, false));
        assertEquals(SafeFall.CAUGHT, SafeFall.push(SafeFall.CATCH_GAP - 1, SafeFall.FAST, true));
        assertEquals(0, SafeFall.push(5, SafeFall.CAUGHT, false));
    }

    @Test
    void whoIsHeldOrLiftedIsNotPushed() {
        assertEquals(0, SafeFall.push(100, 0, false));
        assertEquals(0, SafeFall.push(100, -0.4, false));
    }

    @Test
    void oneStepNeverReachesTheGround() {
        assertTrue(SafeFall.FAST * 4 < SafeFall.CATCH_GAP);
    }

    @Test
    void landingEndsIt() {
        Player player = mock(Player.class);
        assertFalse(SafeFall.hasLanded(player));
        when(player.isInWater()).thenReturn(true);
        assertTrue(SafeFall.hasLanded(player));
    }

    @Test
    @SuppressWarnings("unchecked")
    void itIsRenewedUntilTheGround() {
        TaskScheduler scheduler = mock(TaskScheduler.class);
        TaskHandle task = mock(TaskHandle.class);
        Player player = mock(Player.class);
        try (MockedStatic<SafeFall> fall = Mockito.mockStatic(SafeFall.class, Mockito.CALLS_REAL_METHODS)) {
            // Effects need a running server
            fall.when(() -> SafeFall.slow(any())).thenAnswer(call -> null);
            fall.when(() -> SafeFall.end(any())).thenAnswer(call -> null);
            SafeFall.start(scheduler, player);
            ArgumentCaptor<Consumer<TaskHandle>> renew = ArgumentCaptor.forClass(Consumer.class);
            verify(scheduler).runOnTimer(eq(player), renew.capture(), any(), anyLong(), anyLong());
            renew.getValue().accept(task);
            fall.verify(() -> SafeFall.slow(player), times(2));
            verify(task, never()).cancel();
            when(player.isOnGround()).thenReturn(true);
            renew.getValue().accept(task);
            verify(task).cancel();
            fall.verify(() -> SafeFall.end(player));
            fall.verify(() -> SafeFall.slow(player), times(2));
        }
    }
}
