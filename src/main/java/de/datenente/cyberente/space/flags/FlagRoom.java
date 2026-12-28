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
package de.datenente.cyberente.space.flags;

import java.util.ArrayList;
import java.util.List;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.block.Block;

/** Looks for blocks around a mast that a flag would turn into. Call on the region thread of the mast. */
final class FlagRoom {

    private FlagRoom() {}

    /**
     * The columns with a block that is not passable, wherever the cloth gets to on a full turn. The mast itself does not
     * count. Neither does what cannot be read: chunks that are not loaded or belong to another region (Folia).
     */
    static List<FlagTurn.Obstacle> obstacles(World world, FlagData data, FlagDesign design, double offset) {
        double reach = offset + design.width() * data.scale() - FlagData.CLOTH_EPSILON;
        double top = data.y() + FlagData.BLOCK_TOP;
        int highest = (int) Math.floor(top - FlagData.CLOTH_EPSILON);
        int lowest = (int) Math.floor(top - design.height() * data.scaleY() + FlagData.CLOTH_EPSILON);

        List<FlagTurn.Obstacle> obstacles = new ArrayList<>();
        int radius = (int) Math.ceil(reach);
        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                if (isInReach(x, z, reach) && isBlocked(world, data, x, z, lowest, highest)) {
                    obstacles.add(new FlagTurn.Obstacle(x, z));
                }
            }
        }
        return obstacles;
    }

    /** Whether the circle around the middle of the mast block touches the block that far away. */
    static boolean isInReach(int x, int z, double reach) {
        double nearestX = Math.max(Math.abs(x) - FlagData.HALF_BLOCK, 0);
        double nearestZ = Math.max(Math.abs(z) - FlagData.HALF_BLOCK, 0);
        return Math.hypot(nearestX, nearestZ) < reach;
    }

    private static boolean isBlocked(World world, FlagData data, int x, int z, int lowest, int highest) {
        int blockX = data.x() + x;
        int blockZ = data.z() + z;
        if (!isReadable(world, blockX, blockZ)) return false;
        for (int y = lowest; y <= highest; y++) {
            Block block = world.getBlockAt(blockX, y, blockZ);
            if (block.isPassable()) continue;
            boolean ownMast = x == 0 && z == 0 && FlagMasts.isMast(block.getType());
            if (!ownMast) return true;
        }
        return false;
    }

    static boolean isReadable(World world, int blockX, int blockZ) {
        int chunkX = blockX >> 4;
        int chunkZ = blockZ >> 4;
        return world.isChunkLoaded(chunkX, chunkZ) && Bukkit.isOwnedByCurrentRegion(world, chunkX, chunkZ);
    }
}
