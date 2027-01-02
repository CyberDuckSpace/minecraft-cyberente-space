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
package de.datenente.cyberente.space.suit.effects;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import de.datenente.cyberente.scheduler.TaskHandle;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.suit.modules.SuitModule;
import java.util.UUID;
import java.util.function.Consumer;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class SwimmingTest {

    private final Player player = mock(Player.class);
    private final TaskScheduler scheduler = mock(TaskScheduler.class);
    private final TaskHandle task = mock(TaskHandle.class);
    private final Worn worn = mock(Worn.class);
    private boolean isBedrock = true;
    private final Swimming swimming = new Swimming(this.scheduler, who -> this.isBedrock, who -> this.worn);

    @BeforeEach
    void water() {
        when(this.player.getUniqueId()).thenReturn(UUID.randomUUID());
        when(this.player.isSwimming()).thenReturn(true);
        when(this.player.isInWater()).thenReturn(true);
        when(this.player.getLocation()).thenReturn(new Location(null, 0, 0, 0));
        when(this.worn.level(SuitModule.SWIMMING)).thenReturn(3);
        when(this.worn.scaled(any(), anyDouble())).thenAnswer(call -> (double) call.getArgument(1));
        when(this.scheduler.runOnTimer(any(), any(), any(), anyLong(), anyLong()))
                .thenReturn(this.task);
    }

    @Test
    void onlyBedrockPlayersWithTheModuleArePushed() {
        this.isBedrock = false;
        this.swimming.start(this.player);
        this.isBedrock = true;
        when(this.worn.level(SuitModule.SWIMMING)).thenReturn(0);
        this.swimming.start(this.player);
        verify(this.scheduler, never()).runOnTimer(any(), any(), any(), anyLong(), anyLong());
    }

    @Test
    void theyGoWhereTheyLookUntilTheyStopSwimming() {
        this.swimming.start(this.player);
        ArgumentCaptor<Consumer<TaskHandle>> step = ArgumentCaptor.captor();
        verify(this.scheduler).runOnTimer(any(), step.capture(), any(), anyLong(), anyLong());
        step.getValue().accept(this.task);
        ArgumentCaptor<Vector> speed = ArgumentCaptor.captor();
        verify(this.player).setVelocity(speed.capture());
        assertEquals(0.4, speed.getValue().getZ(), 1e-9);
        when(this.player.isInWater()).thenReturn(false);
        step.getValue().accept(this.task);
        verify(this.task).cancel();
    }
}
