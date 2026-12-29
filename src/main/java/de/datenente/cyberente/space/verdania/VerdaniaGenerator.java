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

import de.datenente.cyberente.space.planets.PlanetGenerator;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Biome;
import org.bukkit.generator.BiomeProvider;
import org.bukkit.generator.BlockPopulator;
import org.bukkit.generator.WorldInfo;
import org.jetbrains.annotations.NotNull;

/**
 * Verdania: a jungle that glows at night. The land is open like that of moon and Mars, only the station is protected. Nothing of
 * the game is made there, neither caves nor villages nor creatures.
 */
public final class VerdaniaGenerator extends PlanetGenerator {

    /** Earth between the surface and the stone, in blocks. */
    private static final int SOIL_DEPTH = 4;

    /** Below it the stone is dark. */
    private static final int DEEP = 0;

    public VerdaniaGenerator(String planet) {
        super(planet);
    }

    @Override
    public boolean isProtected() {
        return false;
    }

    @Override
    public void generateSurface(
            @NotNull WorldInfo world, @NotNull Random random, int chunkX, int chunkZ, @NotNull ChunkData chunk) {
        VerdaniaTerrain terrain = new VerdaniaTerrain(world.getSeed());
        int bottom = chunk.getMinHeight();
        chunk.setRegion(0, bottom, 0, 16, bottom + 1, 16, Material.BEDROCK);
        chunk.setRegion(0, bottom + 1, 0, 16, DEEP, 16, Material.DEEPSLATE);
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                int realX = (chunkX << 4) + x;
                int realZ = (chunkZ << 4) + z;
                int height = terrain.height(realX, realZ);
                chunk.setRegion(x, DEEP, z, x + 1, height - SOIL_DEPTH, z + 1, Material.STONE);
                chunk.setRegion(x, height - SOIL_DEPTH, z, x + 1, height - 1, z + 1, Material.DIRT);
                boolean isLake = height < VerdaniaTerrain.WATER_LEVEL;
                chunk.setBlock(
                        x,
                        height - 1,
                        z,
                        isLake ? Material.CLAY : terrain.biome(realX, realZ).surface());
                if (isLake) {
                    chunk.setRegion(x, height, z, x + 1, VerdaniaTerrain.WATER_LEVEL, z + 1, Material.WATER);
                }
            }
        }
    }

    @Override
    public @NotNull BiomeProvider getDefaultBiomeProvider(@NotNull WorldInfo world) {
        return new Biomes(world.getSeed());
    }

    @Override
    public @NotNull List<BlockPopulator> getDefaultPopulators(@NotNull World world) {
        return List.of(new VerdaniaPlants(), new ResinPopulator());
    }

    /** The calm place in the middle, where the station is built. */
    @Override
    public @NotNull Location getFixedSpawnLocation(@NotNull World world, @NotNull Random random) {
        return new Location(world, 0.5, new VerdaniaTerrain(world.getSeed()).height(0, 0), 0.5);
    }

    /** The same at every height. */
    private static final class Biomes extends BiomeProvider {

        private final VerdaniaTerrain terrain;
        private final Map<VerdaniaBiome, Biome> biomes = new EnumMap<>(VerdaniaBiome.class);

        Biomes(long seed) {
            this.terrain = new VerdaniaTerrain(seed);
            for (VerdaniaBiome biome : VerdaniaBiome.values()) this.biomes.put(biome, biome.biome());
        }

        @Override
        public @NotNull Biome getBiome(@NotNull WorldInfo world, int x, int y, int z) {
            return this.biomes.get(this.terrain.biome(x, z));
        }

        @Override
        public @NotNull List<Biome> getBiomes(@NotNull WorldInfo world) {
            return Arrays.stream(VerdaniaBiome.values())
                    .map(this.biomes::get)
                    .distinct()
                    .toList();
        }
    }

    // region Nothing of the game
    @Override
    public boolean shouldGenerateNoise(@NotNull WorldInfo world, @NotNull Random random, int chunkX, int chunkZ) {
        return false;
    }

    @Override
    public boolean shouldGenerateSurface(@NotNull WorldInfo world, @NotNull Random random, int chunkX, int chunkZ) {
        return false;
    }

    @Override
    public boolean shouldGenerateCaves(@NotNull WorldInfo world, @NotNull Random random, int chunkX, int chunkZ) {
        return false;
    }

    @Override
    public boolean shouldGenerateDecorations(@NotNull WorldInfo world, @NotNull Random random, int chunkX, int chunkZ) {
        return false;
    }

    @Override
    public boolean shouldGenerateMobs(@NotNull WorldInfo world, @NotNull Random random, int chunkX, int chunkZ) {
        return false;
    }

    @Override
    public boolean shouldGenerateStructures(@NotNull WorldInfo world, @NotNull Random random, int chunkX, int chunkZ) {
        return false;
    }
    // endregion
}
