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
package de.datenente.cyberente.space.trash;

import de.datenente.cyberente.messages.Messages;
import java.util.List;
import java.util.function.BooleanSupplier;
import org.bukkit.GameMode;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.Event.Result;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.block.BlockFromToEvent;
import org.bukkit.event.block.BlockPistonExtendEvent;
import org.bukkit.event.block.BlockPistonRetractEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.block.CauldronLevelChangeEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.world.ChunkLoadEvent;
import org.bukkit.inventory.EquipmentSlot;

/**
 * Placing, breaking and using trash cans. Who may place and break them is up to those who protect the place, as with every
 * other block.
 */
final class TrashCanListener implements Listener {

    /** Of CyberEnte, which also says so if somebody may not use it. */
    private static final String COMMAND = "trash";

    private final Messages messages;
    private final BooleanSupplier enabled;

    TrashCanListener(Messages messages, BooleanSupplier enabled) {
        this.messages = messages;
        this.enabled = enabled;
    }

    @EventHandler
    public void onLoad(ChunkLoadEvent event) {
        TrashCan.renew(event.getChunk());
    }

    /** Before the game puts a flower into the pot. Sneaking players place blocks beside it. */
    @EventHandler(priority = EventPriority.HIGH)
    public void onClick(PlayerInteractEvent event) {
        Block block = event.getClickedBlock();
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK || block == null || !this.enabled.getAsBoolean()) return;
        Player player = event.getPlayer();
        if (player.isSneaking() && event.hasItem()) return;
        if (event.useInteractedBlock() == Result.DENY || !TrashCan.isCan(block)) return;
        // Both hands: the other one must not place a block
        event.setCancelled(true);
        if (event.getHand() == EquipmentSlot.HAND) player.performCommand(COMMAND);
    }

    // region Block
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        Block block = event.getBlockPlaced();
        if (TrashCan.isItem(event.getItemInHand())) TrashCan.place(block);
        // A command may have taken one away from here
        else if (TrashCan.isMaterial(block.getType())) TrashCan.forget(block);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        Block block = event.getBlock();
        if (!TrashCan.isCan(block)) return;
        TrashCan.forget(block);
        event.setDropItems(false);
        if (event.getPlayer().getGameMode() == GameMode.CREATIVE) return;
        block.getWorld().dropItemNaturally(block.getLocation().toCenterLocation(), TrashCan.item(this.messages));
    }

    /** Water washes flower pots away. */
    @EventHandler(ignoreCancelled = true)
    public void onFlow(BlockFromToEvent event) {
        if (TrashCan.isCan(event.getToBlock())) event.setCancelled(true);
    }

    /** Rain and dispensers would make another block of one from before. */
    @EventHandler(ignoreCancelled = true)
    public void onFill(CauldronLevelChangeEvent event) {
        if (TrashCan.isCan(event.getBlock())) event.setCancelled(true);
    }

    /** The mark would stay behind. */
    @EventHandler(ignoreCancelled = true)
    public void onExplode(EntityExplodeEvent event) {
        event.blockList().removeIf(TrashCan::isCan);
    }

    @EventHandler(ignoreCancelled = true)
    public void onExplode(BlockExplodeEvent event) {
        event.blockList().removeIf(TrashCan::isCan);
    }

    @EventHandler(ignoreCancelled = true)
    public void onPistonExtend(BlockPistonExtendEvent event) {
        if (movesCan(event.getBlocks())) event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onPistonRetract(BlockPistonRetractEvent event) {
        if (movesCan(event.getBlocks())) event.setCancelled(true);
    }

    private static boolean movesCan(List<Block> blocks) {
        return blocks.stream().anyMatch(TrashCan::isCan);
    }
    // endregion
}
