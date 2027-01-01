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
import java.util.List;
import java.util.Map;
import java.util.Random;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Biome;
import org.bukkit.generator.BiomeProvider;
import org.bukkit.generator.ChunkGenerator;
import org.bukkit.generator.WorldInfo;
import org.jetbrains.annotations.NotNull;

/** The world of the Lucky Block islands: an empty sky with the {@link StartIsland} and the islands of {@link IslandPlan}. */
public final class LuckyGenerator extends ChunkGenerator {

    /** Of the type in {@code worlds.json} and {@code bukkit.yml}. */
    public static final String TYPE = "LUCKY_ISLANDS";

    private static final int CHUNK_BITS = 4;
    private static final int CHUNK_MASK = 15;

    private final LuckyLook look;

    public LuckyGenerator(LuckyLook look) {
        this.look = look;
    }

    /** Whether a world has the islands. */
    public static boolean hasIslands(World world) {
        return world.getGenerator() instanceof LuckyGenerator;
    }

    @Override
    public void generateSurface(
            @NotNull WorldInfo worldInfo,
            @NotNull Random random,
            int chunkX,
            int chunkZ,
            @NotNull ChunkData chunkData) {
        for (Island island : new IslandPlan(worldInfo.getSeed()).in(chunkX, chunkZ)) {
            draw(island.blocks(), chunkX, chunkZ, chunkData);
        }
        draw(StartIsland.BLOCKS, chunkX, chunkZ, chunkData);
        for (BlockPos spot : StartIsland.SPOTS) draw(Map.of(spot, LuckyItem.BLOCK), chunkX, chunkZ, chunkData);
    }

    private void draw(Map<BlockPos, Material> blocks, int chunkX, int chunkZ, ChunkData chunk) {
        blocks.forEach((pos, material) -> {
            if (pos.x() >> CHUNK_BITS != chunkX || pos.z() >> CHUNK_BITS != chunkZ) return;
            int x = pos.x() & CHUNK_MASK;
            int z = pos.z() & CHUNK_MASK;
            // Nothing is ever above one, so the order does not matter
            if (material == LuckyItem.BLOCK) this.look.draw(chunk, x, pos.y(), z);
            else chunk.setBlock(x, pos.y(), z, material);
        });
    }

    @Override
    public @NotNull Location getFixedSpawnLocation(@NotNull World world, @NotNull Random random) {
        return StartIsland.arrival(world);
    }

    /** The empty biome of the game: a blue sky, and no mobs but those of the Lucky Blocks. */
    @Override
    public @NotNull BiomeProvider getDefaultBiomeProvider(@NotNull WorldInfo worldInfo) {
        return new BiomeProvider() {
            @Override
            public @NotNull Biome getBiome(@NotNull WorldInfo info, int x, int y, int z) {
                return Biome.THE_VOID;
            }

            @Override
            public @NotNull List<Biome> getBiomes(@NotNull WorldInfo info) {
                return List.of(Biome.THE_VOID);
            }
        };
    }
}
