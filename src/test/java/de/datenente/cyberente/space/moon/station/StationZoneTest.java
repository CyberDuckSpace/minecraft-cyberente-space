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
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.build.BuildMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class StationZoneTest {

    static final StationSite SITE = new StationSite(100, -50, true);
    static final int FLOOR = 64;

    final World world = mock(World.class);
    final BuildMode buildMode = mock(BuildMode.class);
    final StationZone zone = new StationZone(mock(Messages.class), this.buildMode);

    @BeforeEach
    void station() {
        when(this.world.getUID()).thenReturn(UUID.randomUUID());
        Map<BlockPos, Material> blocks = StationZone.solid(StationBlueprint.create());
        this.zone.add(any -> Stream.of(new StationZone.Building(SITE, FLOOR, blocks)));
        this.zone.refresh(this.world);
    }

    Block block(BlockPos place, Material type) {
        Block block = mock(Block.class);
        when(block.getWorld()).thenReturn(this.world);
        when(block.getX()).thenReturn(SITE.x() + place.x());
        when(block.getY()).thenReturn(FLOOR + place.y());
        when(block.getZ()).thenReturn(SITE.z() + place.z());
        when(block.getType()).thenReturn(type);
        return block;
    }

    boolean isKept(Block block) {
        BlockBreakEvent event = mock(BlockBreakEvent.class);
        when(event.getBlock()).thenReturn(block);
        Player player = mock(Player.class);
        when(event.getPlayer()).thenReturn(player);
        this.zone.onBreak(event);
        try {
            verify(event, never()).setCancelled(true);
            return false;
        } catch (AssertionError cancelled) {
            return true;
        }
    }

    @Test
    void onlyTheStationItselfIsProtected() {
        BlockPos lamp = new BlockPos(0, 0, 0);
        assertTrue(isKept(block(lamp, Material.SEA_LANTERN)));
        assertFalse(isKept(block(lamp, Material.STONE)), "something else took its place");
        assertFalse(isKept(block(StationBlueprint.SPAWN, Material.STONE)), "put in by players");
        assertFalse(isKept(block(new BlockPos(1, 1, -32), Material.WHEAT)), "the harvest");
        assertFalse(isKept(block(new BlockPos(0, 1, 60), Material.SEA_LANTERN)), "outside");
        assertTrue(isKept(block(StationBlueprint.LASER, Material.BLAST_FURNACE)));
    }

    @Test
    void buildersChangeIt() {
        when(this.buildMode.isOn(any())).thenReturn(true);
        assertFalse(isKept(block(new BlockPos(0, 0, 0), Material.SEA_LANTERN)));
    }

    @Test
    void explosionsSpareIt() {
        Block own = block(StationBlueprint.SPAWN, Material.STONE);
        List<Block> blown = new ArrayList<>(List.of(block(new BlockPos(0, 0, 0), Material.SEA_LANTERN), own));
        EntityExplodeEvent event = mock(EntityExplodeEvent.class);
        when(event.blockList()).thenReturn(blown);
        this.zone.onEntityExplode(event);
        assertEquals(List.of(own), blown);
    }
}
