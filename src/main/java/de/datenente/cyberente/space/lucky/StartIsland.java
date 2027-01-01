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
import java.util.List;
import java.util.Map;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;

/**
 * The island everybody starts on and comes back to: a rainbow around 0/0 that nobody and nothing can change. Its Lucky
 * Blocks come back, see {@link LuckyRefill}.
 */
final class StartIsland {

    static final int SURFACE_Y = 100;
    static final int RADIUS = 8;

    /** So close to the middle there is no lava, no fire and no hole. The next islands begin behind it. */
    static final int SAFE_RADIUS = 11;

    private static final int LANDING_RADIUS = 1;
    private static final int LANDING_HEIGHT = 4;
    private static final int SPOT_DISTANCE = 5;

    /** From the middle to the edge. */
    private static final List<Material> RAINBOW = List.of(
            Material.SEA_LANTERN,
            Material.WHITE_CONCRETE,
            Material.PURPLE_CONCRETE,
            Material.BLUE_CONCRETE,
            Material.LIGHT_BLUE_CONCRETE,
            Material.LIME_CONCRETE,
            Material.YELLOW_CONCRETE,
            Material.ORANGE_CONCRETE,
            Material.RED_CONCRETE);

    /** Where its Lucky Blocks are. */
    static final List<BlockPos> SPOTS = List.of(
            new BlockPos(SPOT_DISTANCE, SURFACE_Y + 1, 0),
            new BlockPos(-SPOT_DISTANCE, SURFACE_Y + 1, 0),
            new BlockPos(0, SURFACE_Y + 1, SPOT_DISTANCE),
            new BlockPos(0, SURFACE_Y + 1, -SPOT_DISTANCE));

    /** Without the Lucky Blocks. */
    static final Map<BlockPos, Material> BLOCKS = build();

    private StartIsland() {}

    private static Map<BlockPos, Material> build() {
        Map<BlockPos, Material> blocks = new HashMap<>();
        for (int x = -RADIUS; x <= RADIUS; x++) {
            for (int z = -RADIUS; z <= RADIUS; z++) {
                double distance = Math.hypot(x, z);
                if (distance > RADIUS + 0.4) continue;
                int depth = (int) Math.round((RADIUS - distance) * 0.8);
                blocks.put(new BlockPos(x, SURFACE_Y, z), RAINBOW.get((int) Math.round(distance)));
                for (int down = 1; down <= depth; down++) {
                    blocks.put(new BlockPos(x, SURFACE_Y - down, z), Material.SMOOTH_QUARTZ);
                }
            }
        }
        return Map.copyOf(blocks);
    }

    /** Where players arrive: standing in the middle. */
    static Location arrival(World world) {
        return new Location(world, 0.5, SURFACE_Y + 1, 0.5);
    }

    static boolean isPart(BlockPos pos) {
        return BLOCKS.containsKey(pos);
    }

    static boolean isSpot(BlockPos pos) {
        return SPOTS.contains(pos);
    }

    /** Has to stay empty, or somebody would arrive inside of a block. */
    static boolean isReserved(BlockPos pos) {
        return isSpot(pos)
                || Math.abs(pos.x()) <= LANDING_RADIUS
                        && Math.abs(pos.z()) <= LANDING_RADIUS
                        && pos.y() > SURFACE_Y
                        && pos.y() <= SURFACE_Y + LANDING_HEIGHT;
    }

    static boolean isNear(int x, int z) {
        return x * x + z * z <= SAFE_RADIUS * SAFE_RADIUS;
    }

    static boolean isNear(Block block) {
        return isNear(block.getX(), block.getZ());
    }

    static BlockPos pos(Block block) {
        return new BlockPos(block.getX(), block.getY(), block.getZ());
    }
}
