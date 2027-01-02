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
package de.datenente.cyberente.space.moon.laser;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.TaskScheduler;
import net.kyori.adventure.text.Component;
import org.bukkit.Chunk;
import org.bukkit.GameMode;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.world.ChunkLoadEvent;
import org.bukkit.event.world.ChunkUnloadEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

/** Placing, breaking and looking at lasers. */
public final class LaserListener implements Listener {

    private final MoonLasers lasers;
    private final LaserItem item;
    private final LaserConsole console;
    private final TaskScheduler scheduler;
    private final Messages messages;
    private final LaserRange range;

    public LaserListener(
            MoonLasers lasers, LaserItem item, LaserConsole console, TaskScheduler scheduler, Messages messages) {
        this.lasers = lasers;
        this.item = item;
        this.console = console;
        this.scheduler = scheduler;
        this.messages = messages;
        this.range = new LaserRange(scheduler, messages, lasers::contains);
    }

    // region Players
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        if (!this.item.isLaser(event.getItemInHand())) return;
        Block block = event.getBlockPlaced();
        this.lasers.install(block);
        tellStatus(event.getPlayer(), block);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        Block block = event.getBlock();
        if (!this.item.isLaser(block)) return;
        event.setDropItems(false);
        event.setExpToDrop(0);
        this.lasers.remove(block);
        if (event.getPlayer().getGameMode() != GameMode.CREATIVE) {
            ItemStack laser = this.item.create();
            LaserGunner gunner = this.lasers.gunner();
            if (gunner != null) gunner.pack(block, laser);
            block.getWorld().dropItemNaturally(block.getLocation().add(0.5, 0.5, 0.5), laser);
        }
    }

    /** On the laser or its console: shows the status and switches the view of the range, instead of the furnace menu; placing blocks against it (sneaking) stays possible. */
    @EventHandler(ignoreCancelled = true)
    public void onInteract(PlayerInteractEvent event) {
        Block clicked = event.getClickedBlock();
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK || clicked == null) return;
        Block block = this.item.isLaser(clicked)
                ? clicked
                : this.console.laser(clicked).orElse(null);
        if (block == null) return;
        event.setUseInteractedBlock(Event.Result.DENY);
        if (event.getHand() == EquipmentSlot.HAND && !event.getPlayer().isSneaking()) {
            click(event.getPlayer(), block);
        }
    }

    private void click(Player player, Block block) {
        LaserGunner gunner = this.lasers.gunner();
        boolean hasMenu = gunner != null && gunner.open(player, block, status(block), () -> showRange(player, block));
        if (hasMenu) return;
        tellStatus(player, block);
        showRange(player, block);
    }

    /** Also for a laser that is not ready: good to find a place for it. */
    private void showRange(Player player, Block block) {
        MoonLasers.Status status = this.lasers.status(block);
        if (status == MoonLasers.Status.OFF || status == MoonLasers.Status.NO_MOON) return;
        boolean shown = this.range.toggle(player, LaserPos.of(block), rangeOf(block));
        this.messages.send(player, shown ? "laser.range.on" : "laser.range.off");
    }

    private int rangeOf(Block block) {
        LaserGunner gunner = this.lasers.gunner();
        return gunner == null ? MoonLasers.RANGE : gunner.rangeOf(block);
    }

    private void tellStatus(Player player, Block block) {
        player.sendMessage(status(block));
    }

    private Component status(Block block) {
        return switch (this.lasers.status(block)) {
            case READY -> this.messages.text("laser.ready", rangeOf(block));
            case OFF -> this.messages.text("laser.disabled");
            case NO_MOON -> this.messages.text("laser.no-moon");
            case NO_BASE -> this.messages.text("laser.no-base");
            case NO_SKY -> this.messages.text("laser.no-sky");
        };
    }
    // endregion

    // region World
    /** Explosions would drop a normal blast furnace. */
    @EventHandler(ignoreCancelled = true)
    public void onExplode(EntityExplodeEvent event) {
        event.blockList().removeIf(this.item::isLaser);
    }

    @EventHandler(ignoreCancelled = true)
    public void onExplode(BlockExplodeEvent event) {
        event.blockList().removeIf(this.item::isLaser);
    }

    @EventHandler
    public void onLoad(ChunkLoadEvent event) {
        Chunk chunk = event.getChunk();
        for (BlockState state : chunk.getTileEntities(this.item::isLaser, false)) {
            // Entities can only be added once the chunk is completely loaded
            this.scheduler.runAtLater(
                    state.getLocation(),
                    () -> {
                        if (chunk.isLoaded() && this.item.isLaser(state.getBlock())) this.lasers.add(state.getBlock());
                    },
                    1L);
        }
    }

    @EventHandler
    public void onUnload(ChunkUnloadEvent event) {
        this.lasers.unload(event.getChunk());
    }
    // endregion
}
