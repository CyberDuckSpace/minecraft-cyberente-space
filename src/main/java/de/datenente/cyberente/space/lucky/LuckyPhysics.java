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

import de.datenente.cyberente.space.modes.PlayMode;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockPhysicsEvent;
import org.bukkit.event.world.WorldLoadEvent;
import org.bukkit.plugin.Plugin;

/**
 * Keeps Lucky Blocks as they are. A mushroom block takes the skin off every other one that touches it, and that goes on through
 * all of them that hang together; here this never starts.
 *
 * <p>The server only makes the event while somebody listens, and then for every block that changes in any world. So nobody does
 * before there is a world with Lucky Blocks.
 */
final class LuckyPhysics implements Listener {

    private static final List<BlockFace> SIDES =
            List.of(BlockFace.UP, BlockFace.DOWN, BlockFace.NORTH, BlockFace.EAST, BlockFace.SOUTH, BlockFace.WEST);

    private LuckyPhysics() {}

    /**
     * Comes for the new block itself before those beside it react to it, whoever put it there, and for a Lucky Block whenever one
     * beside it changes. Very often, so the kind of block is asked first.
     */
    @EventHandler(ignoreCancelled = true)
    public void onPhysics(BlockPhysicsEvent event) {
        Block block = event.getBlock();
        if (block.getType() != LuckyLook.MUSHROOM || !isLucky(block.getWorld())) return;
        LuckyLook.light(block);
        if (event.getSourceBlock().equals(block)
                && SIDES.stream().anyMatch(side -> block.getRelative(side).getType() == LuckyLook.MUSHROOM)) {
            event.setCancelled(true);
        }
    }

    private static boolean isLucky(World world) {
        return PlayMode.of(world) == PlayMode.LUCKY;
    }

    /** Waits for the first world with Lucky Blocks. */
    static final class Start implements Listener {

        private final Plugin plugin;
        private final AtomicBoolean isStarted = new AtomicBoolean();

        Start(Plugin plugin) {
            this.plugin = plugin;
        }

        @EventHandler
        public void onLoad(WorldLoadEvent event) {
            this.look(event.getWorld());
        }

        /** For the worlds that are there before this plugin. On the global region. */
        void lookAtAll() {
            Bukkit.getWorlds().forEach(this::look);
        }

        private void look(World world) {
            if (isLucky(world) && this.isStarted.compareAndSet(false, true))
                this.plugin.getServer().getPluginManager().registerEvents(new LuckyPhysics(), this.plugin);
        }
    }
}
