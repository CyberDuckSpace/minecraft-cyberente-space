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
import java.util.Set;
import org.bukkit.Material;
import org.bukkit.TreeType;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPhysicsEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.world.StructureGrowEvent;

/**
 * Keeps Lucky Blocks as they are and everything else from becoming one. A mushroom block takes the skin off every other one that
 * touches it, and that goes on through all of them that hang together; here this never starts.
 */
record LuckyPlacing(BuildMode buildMode) implements Listener {

    private static final Set<Material> LOOKALIKES = Set.of(LuckyLook.LAMP, LuckyLook.MUSHROOM);

    private static final List<BlockFace> SIDES =
            List.of(BlockFace.UP, BlockFace.DOWN, BlockFace.NORTH, BlockFace.EAST, BlockFace.SOUTH, BlockFace.WEST);

    private static boolean isHere(World world) {
        return PlayMode.of(world) == PlayMode.LUCKY;
    }

    /** From another mode, or brought by an admin. */
    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        if (isHere(event.getBlock().getWorld())
                && LOOKALIKES.contains(event.getBlockPlaced().getType())
                && !LuckyItem.isItem(event.getItemInHand())
                && !this.buildMode.isOn(event.getPlayer())) event.setCancelled(true);
    }

    /**
     * Comes for the new block itself before those beside it react to it, whoever put it there, and for a Lucky Block whenever one
     * beside it changes. Very often in all worlds, so the kind of block is asked first.
     */
    @EventHandler(ignoreCancelled = true)
    public void onPhysics(BlockPhysicsEvent event) {
        Block block = event.getBlock();
        if (block.getType() != LuckyLook.MUSHROOM || !isHere(block.getWorld())) return;
        LuckyLook.light(block);
        if (event.getSourceBlock().equals(block)
                && SIDES.stream().anyMatch(side -> block.getRelative(side).getType() == LuckyLook.MUSHROOM)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        if (LuckyItem.isLuckyBlock(event.getBlock())) LuckyLook.darken(event.getBlock());
    }

    @EventHandler(ignoreCancelled = true)
    public void onGrow(StructureGrowEvent event) {
        if (event.getSpecies() == TreeType.RED_MUSHROOM && isHere(event.getWorld())) event.setCancelled(true);
    }
}
