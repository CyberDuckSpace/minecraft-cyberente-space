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

import de.datenente.cyberente.space.moon.station.BlockPos;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import org.bukkit.Material;

/**
 * An island with its Lucky Blocks, always the same for the same values.
 *
 * @param top the middle block of its surface
 * @param radius how far it may reach from there
 */
record Island(BlockPos top, int radius, IslandTheme theme, long seed) {

    private static final double STEEPNESS = 0.9;
    private static final double ROUGHNESS = 0.9;
    private static final int TREE_RADIUS = 4;
    private static final int TRUNK = 4;
    private static final double CROWN = 2.3;
    private static final int MAX_LUCKY_BLOCKS = 3;

    /** All its blocks, with trees and Lucky Blocks. */
    Map<BlockPos, Material> blocks() {
        Random random = new Random(this.seed);
        Map<BlockPos, Material> blocks = new HashMap<>();
        for (int x = -this.radius; x <= this.radius; x++) {
            for (int z = -this.radius; z <= this.radius; z++) {
                double inside = this.radius - random.nextDouble() * ROUGHNESS - Math.hypot(x, z);
                if (inside < 0) continue;
                int depth = (int) Math.round(inside * STEEPNESS);
                for (int down = 0; down <= depth; down++) {
                    blocks.put(at(x, -down, z), this.theme.ground(down, random));
                }
            }
        }
        if (this.radius >= TREE_RADIUS) plant(blocks, random);
        addLuckyBlocks(blocks, random);
        return blocks;
    }

    private BlockPos at(int x, int y, int z) {
        return new BlockPos(this.top.x() + x, this.top.y() + y, this.top.z() + z);
    }

    private void plant(Map<BlockPos, Material> blocks, Random random) {
        int reach = (int) CROWN;
        for (int x = -reach; x <= reach; x++) {
            for (int y = -reach; y <= reach; y++) {
                for (int z = -reach; z <= reach; z++) {
                    if (Math.sqrt(x * x + y * y + z * z) > CROWN) continue;
                    blocks.put(at(x, TRUNK + reach + y, z), this.theme.crown(random));
                }
            }
        }
        for (int y = 1; y <= TRUNK + 1; y++) blocks.put(at(0, y, 0), this.theme.trunk());
    }

    /** One beside the trunk for sure, more on large islands. */
    private void addLuckyBlocks(Map<BlockPos, Material> blocks, Random random) {
        int more = random.nextInt(Math.min(MAX_LUCKY_BLOCKS, this.radius - 1));
        blocks.put(at(random.nextBoolean() ? 1 : -1, 1, 0), LuckyItem.BLOCK);
        for (int i = 0; i < more; i++) {
            int x = random.nextInt(5) - 2;
            int z = random.nextBoolean() ? 2 : -2;
            if (blocks.containsKey(at(x, 0, z))) blocks.put(at(x, 1, z), LuckyItem.BLOCK);
        }
    }
}
