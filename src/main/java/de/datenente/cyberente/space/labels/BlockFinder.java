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
package de.datenente.cyberente.space.labels;

import de.datenente.cyberente.scheduler.TaskScheduler;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.stream.Stream;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.world.ChunkLoadEvent;

/**
 * Finds chests that could have a {@link Label} wherever they stand: when their chunk comes, when they are placed and when
 * somebody clicks them, which is after an admin has made something of one.
 */
final class BlockFinder implements Listener {

    private static final Set<Material> CHESTS =
            Set.of(Material.CHEST, Material.TRAPPED_CHEST, Material.ENDER_CHEST, Material.BARREL);

    private final TaskScheduler scheduler;
    private final Function<Chunk, Stream<Block>> others;
    private final Consumer<Block> found;

    /**
     * @param others that are known in a chunk
     * @param found on the region of the block
     */
    BlockFinder(TaskScheduler scheduler, Function<Chunk, Stream<Block>> others, Consumer<Block> found) {
        this.scheduler = scheduler;
        this.others = others;
        this.found = found;
    }

    /** What was loaded before. On the global region. */
    void start() {
        for (World world : Bukkit.getWorlds()) {
            for (Chunk chunk : world.getLoadedChunks()) {
                Location corner = new Location(world, chunk.getX() << 4, 0, chunk.getZ() << 4);
                this.scheduler.runAt(corner, () -> {
                    if (chunk.isLoaded()) look(chunk);
                });
            }
        }
    }

    private void look(Chunk chunk) {
        for (BlockState state : chunk.getTileEntities(block -> CHESTS.contains(block.getType()), false)) {
            this.found.accept(state.getBlock());
        }
        this.others.apply(chunk).forEach(this.found);
    }

    @EventHandler
    public void onLoad(ChunkLoadEvent event) {
        if (!event.isNewChunk()) look(event.getChunk());
    }

    /** It gets its mark in the same event. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        later(event.getBlock());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onClick(PlayerInteractEvent event) {
        if (event.getClickedBlock() != null) later(event.getClickedBlock());
    }

    private void later(Block block) {
        this.scheduler.runAtLater(block.getLocation(), () -> this.found.accept(block), 1);
    }
}
