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

import de.datenente.cyberente.space.ores.PlanetOre;
import java.util.Random;
import java.util.Set;
import org.bukkit.Material;
import org.bukkit.block.data.BlockData;
import org.bukkit.generator.BlockPopulator;
import org.bukkit.generator.LimitedRegion;
import org.bukkit.generator.WorldInfo;
import org.jetbrains.annotations.NotNull;

/**
 * Lumps of glow resin in the ground, now and then one that looks out of it. No two of them touch: a mushroom block next to
 * another one loses its bark, see {@link PlanetOre}.
 */
final class ResinPopulator extends BlockPopulator {

    private static final int CLUSTERS = 5;
    private static final int TRIES = 8;
    private static final int SPREAD = 2;
    private static final int MIN_Y = -30;

    /** One of so many chunks has a lump that can be seen. */
    private static final int VISIBLE = 3;

    private static final Set<Material> ROCK = Set.of(Material.STONE, Material.DEEPSLATE, Material.DIRT);

    @Override
    public void populate(
            @NotNull WorldInfo world, @NotNull Random random, int chunkX, int chunkZ, @NotNull LimitedRegion region) {
        VerdaniaTerrain terrain = new VerdaniaTerrain(world.getSeed());
        BlockData resin = PlanetOre.GLOW_RESIN.block();
        for (int cluster = 0; cluster < CLUSTERS; cluster++) {
            int x = (chunkX << 4) + random.nextInt(16);
            int z = (chunkZ << 4) + random.nextInt(16);
            int y = random.nextInt(MIN_Y, terrain.height(x, z) - 2);
            for (int lump = 0; lump < TRIES; lump++) {
                put(region, resin, near(x, random), near(y, random), near(z, random));
            }
        }
        if (random.nextInt(VISIBLE) != 0) return;
        int x = (chunkX << 4) + random.nextInt(16);
        int z = (chunkZ << 4) + random.nextInt(16);
        int top = terrain.height(x, z) - 1;
        if (top < VerdaniaTerrain.WATER_LEVEL || !mayBe(x, top, z) || !region.isInRegion(x, top, z)) return;
        if (Math.hypot(x, z) < VerdaniaPlants.CLEAR_RADIUS
                || !region.getType(x, top + 1, z).isAir()) return;
        region.setBlockData(x, top, z, resin);
    }

    private static int near(int middle, Random random) {
        return middle + random.nextInt(-SPREAD, SPREAD + 1);
    }

    /** Like the black fields of a chessboard, in the whole world. */
    static boolean mayBe(int x, int y, int z) {
        return Math.floorMod(x + y + z, 2) == 0;
    }

    private static void put(LimitedRegion region, BlockData resin, int x, int y, int z) {
        if (mayBe(x, y, z) && region.isInRegion(x, y, z) && ROCK.contains(region.getType(x, y, z))) {
            region.setBlockData(x, y, z, resin);
        }
    }
}
