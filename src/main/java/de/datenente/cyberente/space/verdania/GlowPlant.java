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
package de.datenente.cyberente.space.verdania;

import de.datenente.cyberente.space.moon.station.BlockPos;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.random.RandomGenerator;

/** The large plants of Verdania as blocks relative to the first one above the ground. All of them have lights of their own. */
enum GlowPlant {
    /** A high trunk with lights in the crown, from which glowing vines hang. */
    TREE {
        @Override
        void grow(Map<BlockPos, String> blocks, RandomGenerator random) {
            int height = random.nextInt(8, 15);
            for (int y = ROOT; y < height; y++) blocks.put(new BlockPos(0, y, 0), "jungle_log[axis=y]");
            for (int y = -2; y <= 2; y++) {
                int radius = y == 2 ? 1 : y == -2 || y == 1 ? 3 : CROWN;
                disc(blocks, height + y, radius, LEAVES);
            }
            for (int light = 0; light < 4; light++) {
                BlockPos lamp = new BlockPos(random.nextInt(-2, 3), height - 2, random.nextInt(-2, 3));
                // In the trunk, or one is there already
                if (!LEAVES.equals(blocks.get(lamp))) continue;
                blocks.put(lamp, light % 2 == 0 ? "shroomlight" : "verdant_froglight[axis=y]");
                vines(blocks, lamp, random.nextInt(1, 5));
            }
            blocks.put(new BlockPos(0, height, 0), "shroomlight");
        }
    },
    /** A stem with a hat that shines from below. */
    MUSHROOM {
        @Override
        void grow(Map<BlockPos, String> blocks, RandomGenerator random) {
            int height = random.nextInt(5, 11);
            int radius = random.nextInt(2, CROWN);
            for (int y = ROOT; y < height; y++) blocks.put(new BlockPos(0, y, 0), "warped_stem[axis=y]");
            disc(blocks, height, radius, HAT);
            disc(blocks, height + 1, radius - 1, HAT);
            for (int side = -1; side <= 1; side += 2) {
                blocks.put(new BlockPos(side, height, 0), "shroomlight");
                blocks.put(new BlockPos(0, height, side), "shroomlight");
            }
            BlockPos lamp = new BlockPos(radius - 1, height, 1);
            blocks.put(lamp, "pearlescent_froglight[axis=y]");
            vines(blocks, lamp, random.nextInt(1, 3));
        }
    };

    /** The widest crown, in blocks around the trunk. */
    static final int CROWN = 4;

    /** They start this far below the ground, so they stand on slopes as well. */
    static final int ROOT = -2;

    private static final String LEAVES = "jungle_leaves[distance=1,persistent=true,waterlogged=false]";
    private static final String HAT = "warped_wart_block";

    abstract void grow(Map<BlockPos, String> blocks, RandomGenerator random);

    Map<BlockPos, String> blocks(RandomGenerator random) {
        Map<BlockPos, String> blocks = new LinkedHashMap<>();
        grow(blocks, random);
        return blocks;
    }

    private static void disc(Map<BlockPos, String> blocks, int y, int radius, String block) {
        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                if (x * x + z * z <= radius * radius + 1) blocks.putIfAbsent(new BlockPos(x, y, z), block);
            }
        }
    }

    /** Full of glowing berries; they do not grow any further. They only hold on to a full block, not to leaves. */
    private static void vines(Map<BlockPos, String> blocks, BlockPos above, int length) {
        for (int part = 1; part <= length; part++) {
            blocks.put(
                    above.up(-part),
                    part == length ? "cave_vines[age=25,berries=true]" : "cave_vines_plant[berries=true]");
        }
    }
}
