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
package de.datenente.cyberente.space.guns;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import de.datenente.cyberente.scheduler.TaskHandle;
import de.datenente.cyberente.scheduler.TaskScheduler;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeMap;
import java.util.UUID;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class AutoFireTest {

    private final Player player = mock(Player.class);
    private final TaskScheduler scheduler = mock(TaskScheduler.class);
    private final TreeMap<Integer, Runnable> later = new TreeMap<>();
    private final List<Integer> shots = new ArrayList<>();
    private int now;
    private int pause = 2;

    private final AutoFire fire = new AutoFire(this.scheduler, (who, isFirst) -> {
        if (this.pause != AutoFire.Shot.NONE) this.shots.add(this.now);
        return this.pause;
    });

    @BeforeEach
    void time() {
        when(this.player.getUniqueId()).thenReturn(UUID.randomUUID());
        when(this.player.getTicksLived()).thenAnswer(call -> this.now);
        when(this.scheduler.runOnLater(any(), any(), any(), anyLong())).thenAnswer(call -> {
            this.later.put(this.now + (int) (long) call.getArgument(3), call.getArgument(1));
            return mock(TaskHandle.class);
        });
    }

    /** @param clicks the ticks when one arrives */
    private void play(int until, Integer... clicks) {
        for (this.now = 0; this.now <= until; this.now++) {
            Runnable next = this.later.remove(this.now);
            if (next != null) next.run();
            if (List.of(clicks).contains(this.now)) this.fire.click(this.player);
        }
    }

    @Test
    void aTapIsAShortBurst() {
        play(20, 0);
        assertEquals(List.of(0, 2, 4), this.shots);
    }

    /** The client repeats the click every four ticks, the gun is faster. */
    @Test
    void aHeldButtonShootsWithoutAGap() {
        play(20, 0, 4, 8);
        assertEquals(List.of(0, 2, 4, 6, 8, 10, 12), this.shots);
    }

    @Test
    void itStartsAgainAfterABreak() {
        this.pause = 4;
        play(40, 0, 20);
        assertEquals(List.of(0, 4, 20, 24), this.shots);
    }

    /** For example an empty battery: the next click tries again. */
    @Test
    void whoCannotShootStops() {
        this.pause = AutoFire.Shot.NONE;
        play(3, 0);
        assertTrue(this.later.isEmpty());
        this.pause = 4;
        play(0, 0);
        assertEquals(List.of(0), this.shots);
    }

    @Test
    void aNewLifeStartsToCountAgain() {
        assertTrue(AutoFire.isHeld(100, 105));
        assertFalse(AutoFire.isHeld(100, 106));
        assertFalse(AutoFire.isHeld(100, 3));
        assertFalse(AutoFire.isHeld(Integer.MIN_VALUE, 5));
    }
}
