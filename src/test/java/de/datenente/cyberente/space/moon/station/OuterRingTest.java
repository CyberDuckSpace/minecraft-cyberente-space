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
package de.datenente.cyberente.space.moon.station;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.build.BuildMode;
import de.datenente.cyberente.space.moon.station.StationZone.Building;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.data.Ageable;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.Player;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class OuterRingTest {

    private static final int WIDTH = 10;
    private static final int LAST = ZoneShape.MARGIN + WIDTH;

    private final World world = mock(World.class);
    private final Player player = mock(Player.class);
    private final BuildMode buildMode = mock(BuildMode.class);
    private final StationZone zone = new StationZone(mock(TaskScheduler.class), mock(Messages.class), this.buildMode);
    private boolean isOn = true;
    private final OuterRing ring =
            new OuterRing(mock(Messages.class), this.buildMode, this.zone, () -> this.isOn, WIDTH);

    @BeforeEach
    void oneBlock() {
        when(this.world.getUID()).thenReturn(UUID.randomUUID());
        when(this.world.getChunkAtAsync(any(Location.class))).thenReturn(new CompletableFuture<>());
        this.zone.add(any -> Stream.of(
                new Building(new StationSite(0, 0, false), 64, Map.of(new BlockPos(0, 0, 0), Material.STONE))));
        this.zone.refresh(this.world);
    }

    private Block block(int x, int y, Material type) {
        Block block = mock(Block.class);
        when(block.getWorld()).thenReturn(this.world);
        when(block.getX()).thenReturn(x);
        when(block.getY()).thenReturn(64 + y);
        when(block.getType()).thenReturn(type);
        BlockData data = type == Material.WHEAT ? mock(Ageable.class) : mock(BlockData.class);
        when(block.getBlockData()).thenReturn(data);
        return block;
    }

    private BlockBreakEvent breaks(Block block) {
        BlockBreakEvent event = mock(BlockBreakEvent.class);
        when(event.getBlock()).thenReturn(block);
        when(event.getPlayer()).thenReturn(this.player);
        this.ring.onBreak(event);
        return event;
    }

    @Test
    void itBeginsWhereTheZoneEnds() {
        assertFalse(this.ring.isIn(block(ZoneShape.MARGIN, 0, Material.STONE)), "in the zone");
        assertTrue(this.ring.isIn(block(ZoneShape.MARGIN + 1, 0, Material.STONE)));
        assertTrue(this.ring.isIn(block(LAST, 0, Material.STONE)));
        assertFalse(this.ring.isIn(block(LAST + 1, 0, Material.STONE)));
        assertTrue(this.ring.isIn(block(0, LAST, Material.STONE)), "above");
        assertFalse(this.ring.isIn(block(0, LAST + 1, Material.STONE)));
    }

    @Test
    void nobodyDigsThereButFieldsAreHarvested() {
        verify(breaks(block(LAST, 0, Material.STONE))).setCancelled(true);
        verify(breaks(block(LAST, 0, Material.WHEAT)), never()).setCancelled(anyBoolean());
        verify(breaks(block(LAST + 1, 0, Material.STONE)), never()).setCancelled(anyBoolean());
        when(this.buildMode.isOn(this.player)).thenReturn(true);
        verify(breaks(block(LAST, 0, Material.STONE)), never()).setCancelled(anyBoolean());
    }

    @Test
    void whatStandsThereDoesNotExplode() {
        Block outside = block(LAST + 1, 0, Material.STONE);
        List<Block> blocks = new ArrayList<>(List.of(block(LAST, 0, Material.STONE), outside));
        EntityExplodeEvent event = mock(EntityExplodeEvent.class);
        when(event.blockList()).thenReturn(blocks);
        this.ring.onEntityExplode(event);
        assertEquals(List.of(outside), blocks);
    }

    @Test
    void offThereIsNone() {
        this.isOn = false;
        assertFalse(this.ring.isIn(block(LAST, 0, Material.STONE)));
        assertEquals(0, this.ring.width());
    }

    @Test
    void areasOfAdminsHaveNone() {
        this.zone.add(any -> Stream.of(Building.area(new BlockPos(500, 64, 0), new BlockPos(510, 70, 10))));
        this.zone.refresh(this.world);
        assertTrue(this.zone.isProtected(block(505, 2, Material.STONE)));
        assertFalse(this.ring.isIn(block(511, 2, Material.STONE)));
    }
}
