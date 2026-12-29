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
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.Bukkit;
import org.bukkit.block.data.BlockData;
import org.bukkit.generator.BlockPopulator;
import org.bukkit.generator.LimitedRegion;
import org.bukkit.generator.WorldInfo;
import org.jetbrains.annotations.NotNull;

/** Plants of Verdania in new chunks: trees and mushrooms, small ones that glow between them, and lights in the lakes. */
final class VerdaniaPlants extends BlockPopulator {

    /** Nothing large grows around the origin, the station stands there. */
    static final int CLEAR_RADIUS = 60;

    private static final int CHUNK = 16;
    private static final int SMALL_PLANTS = 56;

    /** In a chunk. More of them, and the camp of a mission finds no free ground, see {@link #count}. */
    private static final int TREES = 4;

    private static final int MUSHROOMS = 2;

    /** One of so many large plants is of the other kind. */
    private static final int STRANGER = 6;

    private static final String LICHEN =
            "glow_lichen[down=true,east=false,north=false,south=false,up=false,waterlogged=false,west=false]";

    /** The first ones are more common; each glows or belongs between those that do. */
    private static final List<String> SMALL = List.of(
            "short_grass",
            "fern",
            "short_grass",
            LICHEN,
            "fern",
            LICHEN,
            "firefly_bush",
            "open_eyeblossom",
            "torchflower",
            "firefly_bush");

    private static final String IN_WATER = "sea_pickle[pickles=%d,waterlogged=true]";

    private static final Map<String, BlockData> DATA = new ConcurrentHashMap<>();

    @Override
    public void populate(
            @NotNull WorldInfo world, @NotNull Random random, int chunkX, int chunkZ, @NotNull LimitedRegion region) {
        VerdaniaTerrain terrain = new VerdaniaTerrain(world.getSeed());
        int large = count(terrain.biome((chunkX << 4) + CHUNK / 2, (chunkZ << 4) + CHUNK / 2));
        for (int plant = 0; plant < large; plant++) {
            large(region, random, terrain, place(chunkX, random), place(chunkZ, random));
        }
        for (int plant = 0; plant < SMALL_PLANTS; plant++) {
            small(region, random, terrain, place(chunkX, random), place(chunkZ, random));
        }
    }

    /** Large plants in a chunk of this biome. */
    static int count(VerdaniaBiome biome) {
        return biome == VerdaniaBiome.GROVE ? MUSHROOMS : TREES;
    }

    private static int place(int chunk, Random random) {
        return (chunk << 4) + random.nextInt(CHUNK);
    }

    private static void large(LimitedRegion region, Random random, VerdaniaTerrain terrain, int x, int z) {
        int y = terrain.height(x, z);
        if (y < VerdaniaTerrain.WATER_LEVEL || Math.hypot(x, z) < CLEAR_RADIUS) return;
        boolean isGrove = terrain.biome(x, z) == VerdaniaBiome.GROVE;
        boolean isMushroom = isGrove != (random.nextInt(STRANGER) == 0);
        BlockPos ground = new BlockPos(x, y, z);
        (isMushroom ? GlowPlant.MUSHROOM : GlowPlant.TREE)
                .blocks(random)
                .forEach((pos, block) -> set(region, ground.plus(pos), block));
    }

    private static void small(LimitedRegion region, Random random, VerdaniaTerrain terrain, int x, int z) {
        int y = terrain.height(x, z);
        BlockPos place = new BlockPos(x, y, z);
        if (y < VerdaniaTerrain.WATER_LEVEL) {
            // Under water: only every fourth, so the lakes shimmer
            if (random.nextInt(4) == 0 && region.isInRegion(x, y, z)) {
                region.setBlockData(x, y, z, data(IN_WATER.formatted(random.nextInt(1, 5))));
            }
            return;
        }
        // On the roots of a tree they would fall off
        if (region.isInRegion(x, y - 1, z)
                && region.getType(x, y - 1, z) == terrain.biome(x, z).surface()) {
            set(region, place, SMALL.get(random.nextInt(SMALL.size())));
        }
    }

    /** Only into air: nothing that is there is replaced. */
    private static void set(LimitedRegion region, BlockPos pos, String block) {
        if (!region.isInRegion(pos.x(), pos.y(), pos.z())) return;
        if (region.getType(pos.x(), pos.y(), pos.z()).isAir()) {
            region.setBlockData(pos.x(), pos.y(), pos.z(), data(block));
        }
    }

    private static BlockData data(String block) {
        return DATA.computeIfAbsent(block, Bukkit::createBlockData);
    }
}
