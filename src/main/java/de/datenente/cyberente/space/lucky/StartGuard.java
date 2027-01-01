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

import de.datenente.cyberente.space.build.BuildMode;
import de.datenente.cyberente.space.modes.PlayMode;
import java.util.List;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockBurnEvent;
import org.bukkit.event.block.BlockDispenseEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.block.BlockFromToEvent;
import org.bukkit.event.block.BlockIgniteEvent;
import org.bukkit.event.block.BlockMultiPlaceEvent;
import org.bukkit.event.block.BlockPistonExtendEvent;
import org.bukkit.event.block.BlockPistonRetractEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityChangeBlockEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.player.PlayerBucketEmptyEvent;
import org.bukkit.event.world.StructureGrowEvent;

/**
 * Keeps the {@link StartIsland} as it is and the place where players arrive free. Around it there are no liquids and no fire.
 * Explosions and pistons also leave closed Lucky Blocks alone, everywhere in the world. Players may build beside and on top of it.
 */
final class StartGuard implements Listener {

    private final BuildMode buildMode;

    StartGuard(BuildMode buildMode) {
        this.buildMode = buildMode;
    }

    private static boolean isLucky(Block block) {
        return PlayMode.of(block.getWorld()) == PlayMode.LUCKY;
    }

    private static boolean isPart(Block block) {
        return isLucky(block) && StartIsland.isPart(StartIsland.pos(block));
    }

    private static boolean isReserved(Block block) {
        return isLucky(block) && StartIsland.isReserved(StartIsland.pos(block));
    }

    private static boolean isNear(Block block) {
        return isLucky(block) && StartIsland.isNear(block);
    }

    // region Players
    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        if (isPart(event.getBlock())) protect(event, event.getPlayer());
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        boolean isInTheWay = event instanceof BlockMultiPlaceEvent several
                ? several.getReplacedBlockStates().stream().anyMatch(state -> isReserved(state.getBlock()))
                : isReserved(event.getBlock());
        if (isInTheWay) protect(event, event.getPlayer());
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onBucket(PlayerBucketEmptyEvent event) {
        if (isNear(event.getBlock())) protect(event, event.getPlayer());
    }

    private void protect(Cancellable event, Player player) {
        if (!this.buildMode.isOn(player)) event.setCancelled(true);
    }
    // endregion

    // region Everything else
    @EventHandler(ignoreCancelled = true)
    public void onEntityExplode(EntityExplodeEvent event) {
        spare(event.blockList());
    }

    @EventHandler(ignoreCancelled = true)
    public void onBlockExplode(BlockExplodeEvent event) {
        spare(event.blockList());
    }

    private static void spare(List<Block> blocks) {
        blocks.removeIf(block -> isPart(block) || LuckyItem.isLuckyBlock(block));
    }

    @EventHandler(ignoreCancelled = true)
    public void onFlow(BlockFromToEvent event) {
        if (isNear(event.getToBlock())) event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onDispense(BlockDispenseEvent event) {
        if (isNear(event.getBlock())) event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onIgnite(BlockIgniteEvent event) {
        if (isNear(event.getBlock())) event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onBurn(BlockBurnEvent event) {
        if (isNear(event.getBlock())) event.setCancelled(true);
    }

    /** Falling blocks, endermen. */
    @EventHandler(ignoreCancelled = true)
    public void onChange(EntityChangeBlockEvent event) {
        if (isPart(event.getBlock()) || isReserved(event.getBlock())) event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onExtend(BlockPistonExtendEvent event) {
        if (isReserved(event.getBlock().getRelative(event.getDirection()))
                || moves(event.getBlocks(), event.getDirection())) event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onRetract(BlockPistonRetractEvent event) {
        if (moves(event.getBlocks(), event.getDirection())) event.setCancelled(true);
    }

    private static boolean moves(List<Block> blocks, BlockFace direction) {
        return blocks.stream()
                .anyMatch(block -> isPart(block)
                        || LuckyItem.isLuckyBlock(block)
                        || isReserved(block)
                        || isReserved(block.getRelative(direction)));
    }

    @EventHandler(ignoreCancelled = true)
    public void onGrow(StructureGrowEvent event) {
        event.getBlocks().removeIf(state -> isPart(state.getBlock()) || isReserved(state.getBlock()));
    }
    // endregion
}
