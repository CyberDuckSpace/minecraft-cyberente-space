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
package de.datenente.cyberente.space.town.residents;

import java.util.Optional;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.util.BoundingBox;

/** What a duck stands or swims on. On the region of the place. */
final class Footing {

    /** From the bottom of a block of water to where a floating duck begins: a little below the surface. */
    static final double FLOAT = 0.77;

    /** Blocks one can step down. */
    private static final int DEEP = 2;

    private static final int CHUNK_BITS = 4;

    /** @param isWater whether one swims there */
    record Level(double height, boolean isWater) {}

    private Footing() {}

    /**
     * @param near where the duck is: at most a step up from there
     * @return empty if the place is not here (Folia) or not loaded, or if there is nothing below
     */
    static Optional<Level> at(World world, double x, double near, double z) {
        int blockX = floor(x);
        int blockZ = floor(z);
        int chunkX = blockX >> CHUNK_BITS;
        int chunkZ = blockZ >> CHUNK_BITS;
        if (!world.isChunkLoaded(chunkX, chunkZ) || !Bukkit.isOwnedByCurrentRegion(world, chunkX, chunkZ)) {
            return Optional.empty();
        }
        // Somebody on a slab or in the water is above the bottom of the block
        int start = floor(near + 0.5);
        for (int y = start; y >= start - DEEP; y--) {
            Block block = world.getBlockAt(blockX, y, blockZ);
            if (block.getType() == Material.WATER) return Optional.of(new Level(y + FLOAT, true));
            double top = top(block, x - blockX, z - blockZ);
            if (top > 0) return Optional.of(new Level(y + top, false));
        }
        return Optional.empty();
    }

    /** How high the block is at this point of it; 0 if one can walk through. */
    private static double top(Block block, double x, double z) {
        if (block.isPassable()) return 0;
        return block.getCollisionShape().getBoundingBoxes().stream()
                .filter(box -> x >= box.getMinX() && x <= box.getMaxX() && z >= box.getMinZ() && z <= box.getMaxZ())
                .mapToDouble(BoundingBox::getMaxY)
                .max()
                .orElse(0);
    }

    private static int floor(double value) {
        return (int) Math.floor(value);
    }
}
