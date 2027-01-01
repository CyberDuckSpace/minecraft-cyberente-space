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
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.destroystokyo.paper.event.entity.EntityAddToWorldEvent;
import de.datenente.cyberente.scheduler.TaskScheduler;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import org.bukkit.World;
import org.bukkit.entity.Cow;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class WorldChangesTest {

    private final World earth = mock(World.class);
    private final World moon = mock(World.class);
    private final Player player = mock(Player.class);
    private final TaskScheduler scheduler = mock(TaskScheduler.class);
    private final List<World> left = new ArrayList<>();
    private final List<Runnable> nextTick = new ArrayList<>();
    private final WorldChanges changes = new WorldChanges(this.scheduler, event -> this.left.add(event.getFrom()));

    @BeforeEach
    void setUp() {
        when(this.player.getUniqueId()).thenReturn(UUID.randomUUID());
        when(this.scheduler.runOn(any(), any(), any())).thenAnswer(call -> {
            this.nextTick.add(call.getArgument(1));
            return null;
        });
    }

    private void appears(World world) {
        when(this.player.getWorld()).thenReturn(world);
        this.changes.onAppear(new EntityAddToWorldEvent(this.player, world));
    }

    private void tick() {
        List.copyOf(this.nextTick).forEach(Runnable::run);
        this.nextTick.clear();
    }

    @Test
    void onFoliaItIsToldOnceThePlayerIsThere() {
        appears(this.earth);
        tick();
        appears(this.moon);
        assertEquals(List.of(), this.left);
        tick();
        assertEquals(List.of(this.earth), this.left);
    }

    @Test
    void onPaperItIsToldOnlyOnce() {
        appears(this.earth);
        tick();
        appears(this.moon);
        this.changes.onChangedWorld(new PlayerChangedWorldEvent(this.player, this.earth));
        assertEquals(List.of(this.earth), this.left);
        tick();
        assertEquals(List.of(this.earth), this.left);
    }

    @Test
    void joiningAndRespawningInTheSameWorldIsNoChange() {
        appears(this.earth);
        tick();
        appears(this.earth);
        tick();
        this.changes.onQuit(
                new PlayerQuitEvent(this.player, (Component) null, PlayerQuitEvent.QuitReason.DISCONNECTED));
        appears(this.moon);
        tick();
        assertEquals(List.of(), this.left);
    }

    @Test
    void mobsDoNotCount() {
        this.changes.onAppear(new EntityAddToWorldEvent(mock(Cow.class), this.moon));
        verifyNoInteractions(this.scheduler);
    }
}
