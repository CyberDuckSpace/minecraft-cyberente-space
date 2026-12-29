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
package de.datenente.cyberente.space.moon.air;

import de.datenente.cyberente.messages.Messages;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.Container;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.block.BlockPistonExtendEvent;
import org.bukkit.event.block.BlockPistonRetractEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

/** Placing, breaking and looking at air generators and ducts. */
public final class AirListener implements Listener {

    private final AirItems items;
    private final Messages messages;
    private final BooleanSupplier enabled;
    private final Predicate<World> airless;
    private final Predicate<Block> complete;
    private final Runnable changed;

    /**
     * @param airless whether rooms of this world need a generator
     * @param complete whether a generator has its base
     * @param changed told when rooms may have got or lost their air
     */
    public AirListener(
            AirItems items,
            Messages messages,
            BooleanSupplier enabled,
            Predicate<World> airless,
            Predicate<Block> complete,
            Runnable changed) {
        this.items = items;
        this.messages = messages;
        this.enabled = enabled;
        this.airless = airless;
        this.complete = complete;
        this.changed = changed;
    }

    // region Players
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        Block block = event.getBlockPlaced();
        if (this.items.generator().matches(event.getItemInHand())) {
            AirBlock.markGenerator(block);
            tellStatus(event.getPlayer(), block);
        } else if (this.items.duct().matches(event.getItemInHand())) {
            AirBlock.markDuct(block);
        } else if (AirBlock.canBeDuct(event.getItemInHand().getType())) {
            // A command may have taken a duct away from here. An axe also comes here, but leaves it a duct
            AirBlock.unmarkDuct(block);
        } else if (!AirBlock.isBase(block.getType())) {
            return;
        }
        this.changed.run();
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        Block block = event.getBlock();
        if (AirBlock.isGenerator(block)) {
            dropContents(event.getBlock());
            drop(event, this.items.generator());
        } else if (AirBlock.isDuct(block)) {
            AirBlock.unmarkDuct(block);
            drop(event, this.items.duct());
        } else if (!AirBlock.isBase(block.getType())) {
            return;
        }
        this.changed.run();
    }

    /** Without the drops of the block the items in it would be lost: a hopper may have put some there before. */
    private static void dropContents(Block block) {
        if (!(block.getState(false) instanceof Container container)) return;
        for (ItemStack item : container.getInventory().getContents()) {
            if (item != null && !item.isEmpty()) block.getWorld().dropItemNaturally(center(block), item);
        }
        container.getInventory().clear();
    }

    private static Location center(Block block) {
        return block.getLocation().toCenterLocation();
    }

    /** The item instead of the plain block. */
    private static void drop(BlockBreakEvent event, AirItem item) {
        event.setDropItems(false);
        event.setExpToDrop(0);
        if (event.getPlayer().getGameMode() == GameMode.CREATIVE) return;
        Block block = event.getBlock();
        block.getWorld().dropItemNaturally(center(block), item.create(1));
    }

    /** Shows the status instead of the menu of the block; placing blocks against it (sneaking) stays possible. */
    @EventHandler(ignoreCancelled = true)
    public void onInteract(PlayerInteractEvent event) {
        Block block = event.getClickedBlock();
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK || block == null || !AirBlock.isGenerator(block)) return;
        event.setUseInteractedBlock(Event.Result.DENY);
        if (event.getHand() == EquipmentSlot.HAND && !event.getPlayer().isSneaking()) {
            tellStatus(event.getPlayer(), block);
        }
    }

    private void tellStatus(Player player, Block generator) {
        this.messages.send(player, statusOf(generator));
    }

    private String statusOf(Block generator) {
        if (!this.enabled.getAsBoolean()) return "air.generator.disabled";
        if (!this.airless.test(generator.getWorld())) return "air.generator.not-needed";
        return this.complete.test(generator) ? "air.generator.running" : "air.generator.no-base";
    }
    // endregion

    // region World
    /** Explosions would drop the plain blocks. */
    @EventHandler(ignoreCancelled = true)
    public void onExplode(EntityExplodeEvent event) {
        event.blockList().removeIf(AirListener::isDevice);
    }

    @EventHandler(ignoreCancelled = true)
    public void onExplode(BlockExplodeEvent event) {
        event.blockList().removeIf(AirListener::isDevice);
    }

    private static boolean isDevice(Block block) {
        return AirBlock.isGenerator(block) || AirBlock.isDuct(block);
    }

    /** The mark would stay behind. */
    @EventHandler(ignoreCancelled = true)
    public void onPistonExtend(BlockPistonExtendEvent event) {
        if (movesDuct(event.getBlocks())) event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onPistonRetract(BlockPistonRetractEvent event) {
        if (movesDuct(event.getBlocks())) event.setCancelled(true);
    }

    private static boolean movesDuct(List<Block> blocks) {
        return blocks.stream().anyMatch(AirBlock::isDuct);
    }
    // endregion
}
