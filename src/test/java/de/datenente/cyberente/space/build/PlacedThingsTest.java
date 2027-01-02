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
package de.datenente.cyberente.space.build;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.waiting.PlayerData;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.world.WorldLoadEvent;
import org.bukkit.persistence.PersistentDataContainer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class PlacedThingsTest {

    private final TaskScheduler scheduler = mock();
    private final World world = mock();
    private final Map<NamespacedKey, Object> data = new HashMap<>();
    private final Block chest = mock();
    private final PlacedThings things = new PlacedThings(this.scheduler);

    @BeforeEach
    void prepare() {
        PersistentDataContainer container = PlayerData.container(this.data);
        when(this.world.getPersistentDataContainer()).thenReturn(container);
        when(this.world.getUID()).thenReturn(UUID.randomUUID());
        when(this.chest.getWorld()).thenReturn(this.world);
        when(this.chest.getX()).thenReturn(-5);
        when(this.chest.getY()).thenReturn(70);
        when(this.chest.getZ()).thenReturn(12);
        when(this.scheduler.runGlobal(any())).thenAnswer(call -> {
            call.<Runnable>getArgument(0).run();
            return null;
        });
    }

    @Test
    void theyAreThereAgainAfterARestartUntilSomebodyBreaksThem() {
        this.things.add(PlacedThings.Kind.STATION_CHEST, this.chest);
        PlacedThings restarted = new PlacedThings(this.scheduler);
        assertFalse(restarted.has(PlacedThings.Kind.STATION_CHEST, this.chest));
        restarted.onWorldLoad(new WorldLoadEvent(this.world));
        assertTrue(restarted.has(PlacedThings.Kind.STATION_CHEST, this.chest));
        assertFalse(restarted.has(PlacedThings.Kind.LANDING_PAD, this.chest));

        restarted.onBreak(new BlockBreakEvent(this.chest, mock()));
        assertFalse(restarted.has(PlacedThings.Kind.STATION_CHEST, this.chest));
        assertEquals(Map.of(), this.data);
    }
}
