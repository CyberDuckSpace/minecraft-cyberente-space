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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import de.datenente.cyberente.scheduler.TaskHandle;
import de.datenente.cyberente.scheduler.TaskScheduler;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class FoliaRespawnsTest {

    private final TaskScheduler scheduler = mock();
    private final World moon = mock();
    private final Player player = mock();
    private final List<World> back = new ArrayList<>();
    private final FoliaRespawns respawns = new FoliaRespawns(this.scheduler, (player, world) -> this.back.add(world));

    @Test
    void itWaitsUntilThePlayerIsAliveAndEndsThen() {
        when(this.player.getWorld()).thenReturn(this.moon);
        when(this.player.isDead()).thenReturn(true);
        PlayerDeathEvent event = mock();
        when(event.getEntity()).thenReturn(this.player);
        this.respawns.onDeath(event);

        ArgumentCaptor<Consumer<TaskHandle>> tick = ArgumentCaptor.captor();
        verify(this.scheduler).runOnTimer(eq(this.player), tick.capture(), any(), anyLong(), anyLong());
        TaskHandle task = mock();
        tick.getValue().accept(task);
        assertEquals(List.of(), this.back);
        verify(task, never()).cancel();

        when(this.player.isDead()).thenReturn(false);
        when(this.player.getWorld()).thenReturn(mock(World.class));
        tick.getValue().accept(task);
        assertEquals(List.of(this.moon), this.back, "the world where he died");
        verify(task).cancel();
    }
}
