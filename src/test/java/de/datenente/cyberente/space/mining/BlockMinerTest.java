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
package de.datenente.cyberente.space.mining;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import de.datenente.cyberente.space.combat.RegionRay;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;
import org.bukkit.util.BlockVector;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

/** Which blocks break together; the event of each one is up to the server. */
class BlockMinerTest {

    private static final BlockVector MIDDLE = new BlockVector(0, 0, 0);

    private final Player player = mock(RETURNS_DEEP_STUBS);
    private final World world = mock();
    private final Map<BlockVector, Block> blocks = new HashMap<>();
    private final List<Block> broken = new ArrayList<>();
    private final BlockMiner miner = new BlockMiner();
    private final MockedStatic<MiningRules> rules = mockStatic(MiningRules.class);
    private final MockedStatic<RegionRay> regions = mockStatic(RegionRay.class);

    @BeforeEach
    void prepare() {
        when(this.player.getUniqueId()).thenReturn(new UUID(1, 2));
        when(this.player.isSneaking()).thenReturn(false);
        // As the server: the event of a block that breaks comes back to the miner
        when(this.player.breakBlock(any())).thenAnswer(call -> {
            Block block = call.getArgument(0);
            this.miner.takeAlong(this.player, block, 9);
            return this.broken.add(block);
        });
        this.rules.when(() -> MiningRules.isReachable(any(), any())).thenReturn(true);
        this.rules
                .when(() -> MiningRules.isMinedAlong(any(), anyDouble(), any()))
                .thenReturn(true);
        this.regions.when(() -> RegionRay.isHere(any(), any())).thenReturn(true);
    }

    @AfterEach
    void close() {
        this.rules.close();
        this.regions.close();
    }

    private Block block(int x, int y, int z) {
        return this.blocks.computeIfAbsent(new BlockVector(x, y, z), place -> {
            Block block = mock();
            when(block.getWorld()).thenReturn(this.world);
            when(block.getType()).thenReturn(Material.STONE);
            when(block.getX()).thenReturn(x);
            when(block.getY()).thenReturn(y);
            when(block.getZ()).thenReturn(z);
            when(block.getRelative(anyInt(), anyInt(), anyInt()))
                    .thenAnswer(step -> block(
                            x + step.<Integer>getArgument(0),
                            y + step.<Integer>getArgument(1),
                            z + step.<Integer>getArgument(2)));
            return block;
        });
    }

    private Block middle() {
        return block(MIDDLE.getBlockX(), MIDDLE.getBlockY(), MIDDLE.getBlockZ());
    }

    @Test
    void theOthersTakeNoneWithThem() {
        assertTrue(this.miner.mine(this.player, middle(), BlockFace.UP));
        assertEquals(9, this.broken.size());
        assertEquals(9, this.broken.stream().distinct().count());
        assertTrue(this.broken.stream().allMatch(block -> block.getY() == 0));
    }

    @Test
    void whoSneaksMinesOneBlock() {
        when(this.player.isSneaking()).thenReturn(true);
        assertTrue(this.miner.mine(this.player, middle(), BlockFace.UP));
        assertEquals(List.of(middle()), this.broken);
    }

    /** Broken by something else than a click of the player. */
    @Test
    void withoutAClickOnItNothingComesAlong() {
        this.miner.takeAlong(this.player, middle(), 9);
        this.miner.aim(this.player, block(5, 0, 0), BlockFace.UP);
        this.miner.takeAlong(this.player, middle(), 9);
        assertEquals(List.of(), this.broken);
    }

    @Test
    void whatIsNotAllowedStays() {
        Block chest = block(1, 0, 0);
        Block farAway = block(-1, 0, 0);
        this.rules
                .when(() -> MiningRules.isMinedAlong(any(), anyDouble(), any()))
                .thenAnswer(call -> call.getArgument(0) != chest);
        this.rules.when(() -> MiningRules.isReachable(any(), any())).thenAnswer(call -> call.getArgument(1) != farAway);
        assertTrue(this.miner.mine(this.player, middle(), BlockFace.UP));
        assertEquals(7, this.broken.size());
        assertFalse(this.broken.contains(chest) || this.broken.contains(farAway));
        assertFalse(this.miner.mine(this.player, farAway, BlockFace.UP));
        assertEquals(7, this.broken.size());
    }

    @Test
    void ifTheEventIsCancelledTheBlockStays() {
        doReturn(false).when(this.player).breakBlock(any());
        assertFalse(this.miner.mine(this.player, middle(), BlockFace.UP));
        this.miner.takeAlong(this.player, middle(), 9);
        assertEquals(List.of(), this.broken, "and the click does not count any more");
    }
}
