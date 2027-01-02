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
package de.datenente.cyberente.space.moon.laser;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.TaskHandle;
import de.datenente.cyberente.scheduler.TaskScheduler;
import java.util.UUID;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;

class LaserRangeTest {

    private static final UUID MOON = UUID.randomUUID();

    private final TaskScheduler scheduler = mock(TaskScheduler.class);
    private final LaserRange range = new LaserRange(this.scheduler, mock(Messages.class), laser -> true);

    @Test
    void aSecondClickSwitchesItOff() {
        Player player = mock(Player.class);
        when(player.getUniqueId()).thenReturn(UUID.randomUUID());
        LaserPos laser = new LaserPos(MOON, 0, 70, 0);
        LaserPos other = new LaserPos(MOON, 50, 70, 0);
        TaskHandle first = mock(TaskHandle.class);
        TaskHandle second = mock(TaskHandle.class);
        when(this.scheduler.runOnTimer(eq(player), any(), any(), anyLong(), anyLong()))
                .thenReturn(first, second);
        assertTrue(this.range.toggle(player, laser, MoonLasers.RANGE));
        assertTrue(this.range.toggle(player, other, MoonLasers.RANGE), "the other one takes over");
        verify(first).cancel();
        assertFalse(this.range.toggle(player, other, MoonLasers.RANGE));
        verify(second).cancel();
        assertTrue(this.range.toggle(player, laser, MoonLasers.RANGE));
    }

    @Test
    void theDistanceTellsInsideFromOutside() {
        LaserPos laser = new LaserPos(MOON, 0, 70, 0);
        assertEquals(
                MoonLasers.RANGE, LaserRange.left(laser, new Location(null, 0.5, 200, 0.5), MoonLasers.RANGE), 0.01);
        assertEquals(
                0, LaserRange.left(laser, new Location(null, 0.5 + MoonLasers.RANGE, 70, 0.5), MoonLasers.RANGE), 0.01);
        assertEquals(
                -10,
                LaserRange.left(laser, new Location(null, 0.5, 70, 10.5 + MoonLasers.RANGE), MoonLasers.RANGE),
                0.01);
    }
}
