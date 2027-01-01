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
package de.datenente.cyberente.space.lucky;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.moon.station.BlockPos;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.junit.jupiter.api.Test;

class LuckyRefillTest {

    @Test
    void aSpotComesBackAfterAMinuteAndAtOnceAfterARestart() {
        AtomicLong clock = new AtomicLong(1000);
        LuckyRefill refill = new LuckyRefill(mock(TaskScheduler.class), () -> true, clock::get, mock(LuckyLook.class));
        World world = mock(World.class);
        UUID id = UUID.randomUUID();
        when(world.getUID()).thenReturn(id);
        BlockPos spot = StartIsland.SPOTS.getFirst();
        assertTrue(refill.isDue(id, spot), "nobody knows when it was opened");

        Block block = mock(Block.class);
        when(block.getWorld()).thenReturn(world);
        when(block.getX()).thenReturn(spot.x());
        when(block.getY()).thenReturn(spot.y());
        when(block.getZ()).thenReturn(spot.z());
        refill.opened(block);
        assertFalse(refill.isDue(id, spot));
        assertTrue(refill.isDue(id, StartIsland.SPOTS.getLast()));
        assertTrue(refill.isDue(UUID.randomUUID(), spot), "another world");
        clock.addAndGet(LuckyRefill.PAUSE_MILLIS);
        assertTrue(refill.isDue(id, spot));
    }
}
