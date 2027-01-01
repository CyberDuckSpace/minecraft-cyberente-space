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

import java.util.List;
import java.util.Random;
import org.bukkit.Material;

/** What an island is made of. None of it falls, melts or is worth more than what the blocks give. */
enum IslandTheme {
    MEADOW(
            List.of(Material.GRASS_BLOCK, Material.GRASS_BLOCK, Material.MOSS_BLOCK),
            Material.DIRT,
            Material.STONE,
            Material.OAK_LOG,
            List.of(Material.LIME_WOOL, Material.GREEN_WOOL)),
    CANDY(
            List.of(Material.PINK_CONCRETE, Material.WHITE_CONCRETE, Material.MAGENTA_CONCRETE),
            Material.PINK_TERRACOTTA,
            Material.CALCITE,
            Material.CHERRY_LOG,
            List.of(Material.PINK_WOOL, Material.WHITE_WOOL)),
    SUN(
            List.of(Material.ORANGE_CONCRETE, Material.ORANGE_TERRACOTTA, Material.RED_CONCRETE),
            Material.TERRACOTTA,
            Material.SMOOTH_RED_SANDSTONE,
            Material.ACACIA_LOG,
            List.of(Material.ORANGE_WOOL, Material.RED_WOOL)),
    SEA(
            List.of(Material.LIGHT_BLUE_CONCRETE, Material.CYAN_CONCRETE, Material.PRISMARINE),
            Material.CYAN_TERRACOTTA,
            Material.PRISMARINE_BRICKS,
            Material.BIRCH_LOG,
            List.of(Material.LIGHT_BLUE_WOOL, Material.CYAN_WOOL)),
    TWILIGHT(
            List.of(Material.PURPLE_CONCRETE, Material.PURPUR_BLOCK, Material.BLUE_CONCRETE),
            Material.PURPLE_TERRACOTTA,
            Material.DEEPSLATE,
            Material.DARK_OAK_LOG,
            List.of(Material.PURPLE_WOOL, Material.BLUE_WOOL));

    /** One of so many blocks in the core is an ore. */
    private static final int ORE_CHANCE = 12;

    private static final List<Material> ORES =
            List.of(Material.COAL_ORE, Material.COAL_ORE, Material.IRON_ORE, Material.COPPER_ORE, Material.GOLD_ORE);

    private final List<Material> top;
    private final Material soil;
    private final Material core;
    private final Material trunk;
    private final List<Material> crown;

    IslandTheme(List<Material> top, Material soil, Material core, Material trunk, List<Material> crown) {
        this.top = top;
        this.soil = soil;
        this.core = core;
        this.trunk = trunk;
        this.crown = crown;
    }

    /** @param depth below the surface, 0 for the surface itself */
    Material ground(int depth, Random random) {
        if (depth == 0) return pick(this.top, random);
        if (depth <= 2) return this.soil;
        return random.nextInt(ORE_CHANCE) == 0 ? pick(ORES, random) : this.core;
    }

    Material trunk() {
        return this.trunk;
    }

    Material crown(Random random) {
        return pick(this.crown, random);
    }

    private static Material pick(List<Material> materials, Random random) {
        return materials.get(random.nextInt(materials.size()));
    }
}
