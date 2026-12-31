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
package de.datenente.cyberente.space.town;

import de.datenente.cyberente.space.moon.station.Terrain;
import de.datenente.cyberente.space.planets.PlanetGround;
import de.datenente.cyberente.space.town.build.TownBlueprint;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;
import java.util.stream.Collectors;
import org.bukkit.Material;

/**
 * What the ground of the town may consist of before it is built. Stricter than for the stations, as players may live there
 * already: everything that does not grow or lie in a landscape by itself counts as built.
 */
final class TownGround {

    /** In the ground elsewhere, or only where the town is never built: there players have brought it. */
    private static final Set<Material> FOREIGN = Set.of(
            Material.TERRACOTTA,
            Material.NETHERRACK,
            Material.CRIMSON_NYLIUM,
            Material.WARPED_NYLIUM,
            Material.SOUL_SOIL,
            Material.SOUL_SAND,
            Material.BASALT,
            Material.BLACKSTONE,
            // Lava makes it only deep down, players make portals of it
            Material.OBSIDIAN,
            Material.CRYING_OBSIDIAN,
            Material.GLOWSTONE,
            Material.NETHER_WART_BLOCK,
            Material.WARPED_WART_BLOCK,
            Material.END_STONE,
            Material.BLUE_ICE);

    private static final Set<String> GROWING = Set.of(
            "WATER",
            "LAVA",
            "BUBBLE_COLUMN",
            "SNOW",
            "ICE",
            "POWDER_SNOW",
            "SHORT_GRASS",
            "TALL_GRASS",
            "SHORT_DRY_GRASS",
            "TALL_DRY_GRASS",
            "FERN",
            "LARGE_FERN",
            "DEAD_BUSH",
            "BUSH",
            "FIREFLY_BUSH",
            "SWEET_BERRY_BUSH",
            "LEAF_LITTER",
            "WILDFLOWERS",
            "PINK_PETALS",
            "DANDELION",
            "POPPY",
            "BLUE_ORCHID",
            "ALLIUM",
            "AZURE_BLUET",
            "RED_TULIP",
            "ORANGE_TULIP",
            "WHITE_TULIP",
            "PINK_TULIP",
            "OXEYE_DAISY",
            "CORNFLOWER",
            "LILY_OF_THE_VALLEY",
            "SUNFLOWER",
            "LILAC",
            "ROSE_BUSH",
            "PEONY",
            "BROWN_MUSHROOM",
            "RED_MUSHROOM",
            "BROWN_MUSHROOM_BLOCK",
            "RED_MUSHROOM_BLOCK",
            "MUSHROOM_STEM",
            "SUGAR_CANE",
            "CACTUS",
            "CACTUS_FLOWER",
            "BAMBOO",
            "PUMPKIN",
            "MELON",
            "VINE",
            "COCOA",
            "BEE_NEST",
            "LILY_PAD",
            "SEAGRASS",
            "TALL_SEAGRASS",
            "KELP",
            "KELP_PLANT",
            "GLOW_LICHEN",
            "DRIPSTONE_BLOCK",
            "POINTED_DRIPSTONE",
            "CAVE_VINES",
            "CAVE_VINES_PLANT",
            "HANGING_ROOTS",
            "MOSS_CARPET",
            "INFESTED_STONE",
            "INFESTED_DEEPSLATE",
            "RAW_COPPER_BLOCK",
            "RAW_IRON_BLOCK",
            "AMETHYST_BLOCK",
            "BUDDING_AMETHYST",
            "AMETHYST_CLUSTER",
            "SMALL_AMETHYST_BUD",
            "MEDIUM_AMETHYST_BUD",
            "LARGE_AMETHYST_BUD");

    private static final Set<Material> UNTOUCHED = Collections.unmodifiableSet(Arrays.stream(Material.values())
            .filter(TownGround::isOfTheLand)
            .collect(Collectors.toCollection(() -> EnumSet.noneOf(Material.class))));

    /** The ground around the station where nobody has built. */
    static final Terrain TERRAIN = new Terrain(
            TownBlueprint.GROUND, TownSearch.SLOPE, TownGround::isUntouched, Material.DIRT, PlanetGround::isOpen);

    private TownGround() {}

    private static boolean isOfTheLand(Material type) {
        String name = type.name();
        if (Terrain.isAir(type) || GROWING.contains(name) || name.endsWith("_LEAVES")) return true;
        if (name.endsWith("_LOG")) return !name.startsWith("STRIPPED_");
        return PlanetGround.isGround(type) && !FOREIGN.contains(type) && !name.endsWith("_TERRACOTTA");
    }

    static boolean isUntouched(Material type) {
        return UNTOUCHED.contains(type);
    }
}
