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
package de.datenente.cyberente.space.planets;

import java.util.Arrays;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import org.bukkit.Material;

/** What the landscapes of the game consist of, for the stations and the missions there. */
public final class PlanetGround {

    private static final Set<Material> LIQUIDS = Set.of(Material.WATER, Material.LAVA, Material.BUBBLE_COLUMN);

    /** Where somebody can stand in the open, without trees and water. */
    private static final Set<Material> SURFACE = Set.of(
            Material.GRASS_BLOCK,
            Material.DIRT,
            Material.COARSE_DIRT,
            Material.ROOTED_DIRT,
            Material.PODZOL,
            Material.MYCELIUM,
            Material.MOSS_BLOCK,
            Material.PALE_MOSS_BLOCK,
            Material.MUD,
            Material.SAND,
            Material.RED_SAND,
            Material.GRAVEL,
            Material.CLAY,
            Material.STONE,
            Material.GRANITE,
            Material.DIORITE,
            Material.ANDESITE,
            Material.TUFF,
            Material.CALCITE,
            Material.SANDSTONE,
            Material.RED_SANDSTONE,
            Material.TERRACOTTA,
            Material.SNOW_BLOCK,
            Material.END_STONE,
            Material.NETHERRACK,
            Material.CRIMSON_NYLIUM,
            Material.WARPED_NYLIUM,
            Material.SOUL_SOIL,
            Material.BASALT,
            Material.BLACKSTONE);

    private static final Set<Material> DEEP = Set.of(
            Material.DEEPSLATE,
            Material.SMOOTH_BASALT,
            Material.PACKED_ICE,
            Material.BLUE_ICE,
            Material.OBSIDIAN,
            Material.CRYING_OBSIDIAN,
            Material.SOUL_SAND,
            Material.MAGMA_BLOCK,
            Material.GLOWSTONE,
            Material.NETHER_WART_BLOCK,
            Material.WARPED_WART_BLOCK,
            Material.BEDROCK);

    /** Parts of the names of what only villagers, piglins and the plugin build. */
    private static final List<String> BUILT = List.of(
            "PLANKS",
            "COBBLESTONE",
            "BRICK",
            "PURPUR",
            "POLISHED",
            "SMOOTH_STONE",
            "CONCRETE",
            "_DOOR",
            "GLASS",
            "STAIRS",
            "SLAB",
            "FENCE",
            "_WALL",
            "_BED",
            "WOOL",
            "CARPET",
            "TORCH",
            "LANTERN",
            "CHEST",
            "BARREL",
            "BELL",
            "HAY_BLOCK",
            "DIRT_PATH",
            "FARMLAND",
            "BOOKSHELF");

    /** Asked for each block of a survey, so the names are only looked at once. */
    private static final Set<Material> GROUND = all(type -> SURFACE.contains(type)
            || DEEP.contains(type)
            || type.name().endsWith("_ORE")
            || type.name().endsWith("_TERRACOTTA"));

    private static final Set<Material> WILD = all(type -> type == Material.TORCHFLOWER // a plant, no torch
            || BUILT.stream().noneMatch(part -> type.name().contains(part)));

    private PlanetGround() {}

    private static Set<Material> all(Predicate<Material> wanted) {
        return Collections.unmodifiableSet(Arrays.stream(Material.values())
                .filter(wanted)
                .collect(Collectors.toCollection(() -> EnumSet.noneOf(Material.class))));
    }

    /** Solid ground, on which a station can stand; trees, plants and water are none. */
    public static boolean isGround(Material type) {
        return GROUND.contains(type);
    }

    /** What is no {@link #isGround ground}. */
    public static boolean isOpen(Material type) {
        return !isGround(type);
    }

    /** Nobody has built it; villages and fortresses should stay whole. */
    static boolean isWild(Material type) {
        return WILD.contains(type);
    }

    public static boolean isLiquid(Material type) {
        return LIQUIDS.contains(type);
    }

    /** Wild land that is no water: missions lead there. */
    public static boolean isLand(Material type) {
        return isWild(type) && !isLiquid(type) && type != Material.ICE;
    }

    public static boolean isSurface(Material type) {
        return SURFACE.contains(type);
    }
}
