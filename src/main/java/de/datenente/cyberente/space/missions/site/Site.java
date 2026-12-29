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
package de.datenente.cyberente.space.missions.site;

import static org.bukkit.Material.BLACK_CONCRETE;
import static org.bukkit.Material.BLACK_WOOL;
import static org.bukkit.Material.DARK_OAK_FENCE;
import static org.bukkit.Material.DARK_OAK_PLANKS;
import static org.bukkit.Material.DAYLIGHT_DETECTOR;
import static org.bukkit.Material.GRAY_CONCRETE;
import static org.bukkit.Material.IRON_BARS;
import static org.bukkit.Material.LIGHTNING_ROD;
import static org.bukkit.Material.LIGHT_BLUE_CONCRETE;
import static org.bukkit.Material.LIGHT_GRAY_CONCRETE;
import static org.bukkit.Material.OCHRE_FROGLIGHT;
import static org.bukkit.Material.REDSTONE_LAMP;
import static org.bukkit.Material.SEA_LANTERN;
import static org.bukkit.Material.SMOOTH_STONE;
import static org.bukkit.Material.SMOOTH_STONE_SLAB;
import static org.bukkit.Material.SOUL_LANTERN;
import static org.bukkit.Material.SPRUCE_PLANKS;
import static org.bukkit.Material.YELLOW_CONCRETE;

import de.datenente.cyberente.space.SpaceKeys;
import de.datenente.cyberente.space.moon.station.BlockPos;
import java.util.Map;
import java.util.function.ToIntFunction;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;

/**
 * The little buildings of missions, as blocks relative to the one in the middle, right on the ground. Nothing of value,
 * nobody should want to take it, and nothing the ground of a planet consists of. See {@link SiteBlocks}.
 */
public enum Site {
    /** A crashed probe. */
    PROBE(
            "probe_wreck",
            Map.of(
                    at(0, 0, 0), GRAY_CONCRETE,
                    at(0, 0, -1), SMOOTH_STONE_SLAB,
                    at(0, 0, 1), SMOOTH_STONE_SLAB,
                    at(0, 1, 0), OCHRE_FROGLIGHT,
                    at(-1, 1, 0), DAYLIGHT_DETECTOR,
                    at(1, 1, 0), DAYLIGHT_DETECTOR,
                    at(-2, 1, 0), DAYLIGHT_DETECTOR,
                    at(2, 1, 0), DAYLIGHT_DETECTOR,
                    at(0, 2, 0), LIGHTNING_ROD),
            Map.of()),
    /** Its lamp is dark until it is repaired. */
    RADIO_MAST(
            "radio_mast",
            Map.ofEntries(
                    Map.entry(at(0, 0, 0), SMOOTH_STONE),
                    Map.entry(at(-1, 0, 0), SMOOTH_STONE_SLAB),
                    Map.entry(at(1, 0, 0), SMOOTH_STONE_SLAB),
                    Map.entry(at(0, 0, -1), SMOOTH_STONE_SLAB),
                    Map.entry(at(0, 0, 1), SMOOTH_STONE_SLAB),
                    Map.entry(at(0, 1, 0), REDSTONE_LAMP),
                    Map.entry(at(0, 2, 0), IRON_BARS),
                    Map.entry(at(0, 3, 0), IRON_BARS),
                    Map.entry(at(0, 4, 0), LIGHT_GRAY_CONCRETE),
                    Map.entry(at(-1, 4, 0), DAYLIGHT_DETECTOR),
                    Map.entry(at(1, 4, 0), DAYLIGHT_DETECTOR),
                    Map.entry(at(0, 5, 0), LIGHTNING_ROD)),
            Map.of(at(0, 1, 0), SEA_LANTERN)),
    ROVER(
            "broken_rover",
            Map.ofEntries(
                    Map.entry(at(0, 0, 0), GRAY_CONCRETE),
                    Map.entry(at(-1, 0, -1), BLACK_CONCRETE),
                    Map.entry(at(-1, 0, 1), BLACK_CONCRETE),
                    Map.entry(at(1, 0, -1), BLACK_CONCRETE),
                    Map.entry(at(1, 0, 1), BLACK_CONCRETE),
                    Map.entry(at(-1, 1, 0), LIGHT_GRAY_CONCRETE),
                    Map.entry(at(0, 1, 0), LIGHT_GRAY_CONCRETE),
                    Map.entry(at(1, 1, 0), REDSTONE_LAMP),
                    Map.entry(at(0, 2, 0), DAYLIGHT_DETECTOR),
                    Map.entry(at(-1, 2, 0), LIGHTNING_ROD)),
            Map.of(at(1, 1, 0), SEA_LANTERN)),
    /** Boxes in front of a side base; the lamp goes on when everything is there. */
    SUPPLY_BOX(
            "supply_box",
            Map.of(
                    at(0, 0, 0), LIGHT_GRAY_CONCRETE,
                    at(-1, 0, 0), SPRUCE_PLANKS,
                    at(1, 0, 0), SPRUCE_PLANKS,
                    at(1, 1, 0), YELLOW_CONCRETE,
                    at(0, 0, 1), SMOOTH_STONE_SLAB,
                    at(0, 1, 0), REDSTONE_LAMP,
                    at(0, 2, 0), LIGHTNING_ROD),
            Map.of(at(0, 1, 0), SEA_LANTERN)),
    /** Dark until it is switched on. */
    BEACON(
            "signal_beacon",
            Map.of(
                    at(0, 0, 0), SMOOTH_STONE,
                    at(-1, 0, 0), SMOOTH_STONE_SLAB,
                    at(1, 0, 0), SMOOTH_STONE_SLAB,
                    at(0, 0, -1), SMOOTH_STONE_SLAB,
                    at(0, 0, 1), SMOOTH_STONE_SLAB,
                    at(0, 1, 0), LIGHT_BLUE_CONCRETE,
                    at(0, 2, 0), REDSTONE_LAMP,
                    at(0, 3, 0), LIGHTNING_ROD),
            Map.of(at(0, 2, 0), SEA_LANTERN)),
    /** A tent, boxes and a black flag. */
    PIRATE_CAMP(
            "pirate_camp",
            Map.ofEntries(
                    Map.entry(at(0, 0, 0), DARK_OAK_PLANKS),
                    Map.entry(at(0, 1, 0), SOUL_LANTERN),
                    Map.entry(at(-2, 0, -1), BLACK_WOOL),
                    Map.entry(at(-2, 0, 1), BLACK_WOOL),
                    Map.entry(at(-2, 1, 0), BLACK_WOOL),
                    Map.entry(at(2, 0, -1), DARK_OAK_PLANKS),
                    Map.entry(at(2, 0, 0), SPRUCE_PLANKS),
                    Map.entry(at(2, 1, -1), SPRUCE_PLANKS),
                    Map.entry(at(1, 0, 2), DARK_OAK_FENCE),
                    Map.entry(at(1, 1, 2), DARK_OAK_FENCE),
                    Map.entry(at(1, 2, 2), DARK_OAK_FENCE),
                    Map.entry(at(1, 3, 2), BLACK_WOOL),
                    Map.entry(at(0, 3, 2), BLACK_WOOL)),
            Map.of()),
    GUARD_POST(
            "guard_post",
            Map.ofEntries(
                    Map.entry(at(0, 0, 0), GRAY_CONCRETE),
                    Map.entry(at(0, 1, 0), SOUL_LANTERN),
                    Map.entry(at(-1, 0, 0), GRAY_CONCRETE),
                    Map.entry(at(1, 0, 0), GRAY_CONCRETE),
                    Map.entry(at(-1, 1, 0), IRON_BARS),
                    Map.entry(at(1, 1, 0), IRON_BARS),
                    Map.entry(at(-2, 0, 1), GRAY_CONCRETE),
                    Map.entry(at(2, 0, 1), GRAY_CONCRETE)),
            Map.of()),
    /** A net of leaves on four posts, below it the animals; crates and a lantern beside it. */
    POACHER_CAMP(
            "poacher_camp",
            Map.ofEntries(
                    Map.entry(at(-2, 0, -2), DARK_OAK_FENCE),
                    Map.entry(at(-2, 0, 2), DARK_OAK_FENCE),
                    Map.entry(at(2, 0, -2), DARK_OAK_FENCE),
                    Map.entry(at(2, 0, 2), DARK_OAK_FENCE),
                    Map.entry(at(-2, 1, -2), DARK_OAK_FENCE),
                    Map.entry(at(-2, 1, 2), DARK_OAK_FENCE),
                    Map.entry(at(2, 1, -2), DARK_OAK_FENCE),
                    Map.entry(at(2, 1, 2), DARK_OAK_FENCE),
                    Map.entry(at(-2, 2, -2), DARK_OAK_FENCE),
                    Map.entry(at(-2, 2, 2), DARK_OAK_FENCE),
                    Map.entry(at(2, 2, -2), DARK_OAK_FENCE),
                    Map.entry(at(2, 2, 2), DARK_OAK_FENCE),
                    Map.entry(at(-2, 3, -2), DARK_OAK_PLANKS),
                    Map.entry(at(-2, 3, 2), DARK_OAK_PLANKS),
                    Map.entry(at(2, 3, -2), DARK_OAK_PLANKS),
                    Map.entry(at(2, 3, 2), DARK_OAK_PLANKS),
                    Map.entry(at(-1, 3, -2), BLACK_WOOL),
                    Map.entry(at(0, 3, -2), BLACK_WOOL),
                    Map.entry(at(1, 3, -2), BLACK_WOOL),
                    Map.entry(at(-1, 3, 2), BLACK_WOOL),
                    Map.entry(at(0, 3, 2), BLACK_WOOL),
                    Map.entry(at(1, 3, 2), BLACK_WOOL),
                    Map.entry(at(0, 3, -1), IRON_BARS),
                    Map.entry(at(0, 3, 1), IRON_BARS),
                    Map.entry(at(0, 3, 0), SEA_LANTERN),
                    Map.entry(at(-3, 0, 0), SPRUCE_PLANKS),
                    Map.entry(at(-3, 1, 0), SOUL_LANTERN),
                    Map.entry(at(3, 0, 0), SPRUCE_PLANKS)),
            Map.of()),
    /** A roof on four posts of iron bars; there is room for people below. */
    PRISON(
            "prison_camp",
            Map.ofEntries(
                    Map.entry(at(-2, 0, -2), IRON_BARS),
                    Map.entry(at(-2, 0, 2), IRON_BARS),
                    Map.entry(at(2, 0, -2), IRON_BARS),
                    Map.entry(at(2, 0, 2), IRON_BARS),
                    Map.entry(at(-2, 1, -2), IRON_BARS),
                    Map.entry(at(-2, 1, 2), IRON_BARS),
                    Map.entry(at(2, 1, -2), IRON_BARS),
                    Map.entry(at(2, 1, 2), IRON_BARS),
                    Map.entry(at(-2, 2, -2), GRAY_CONCRETE),
                    Map.entry(at(-2, 2, 2), GRAY_CONCRETE),
                    Map.entry(at(2, 2, -2), GRAY_CONCRETE),
                    Map.entry(at(2, 2, 2), GRAY_CONCRETE),
                    Map.entry(at(-1, 2, -1), SMOOTH_STONE_SLAB),
                    Map.entry(at(-1, 2, 0), SMOOTH_STONE_SLAB),
                    Map.entry(at(-1, 2, 1), SMOOTH_STONE_SLAB),
                    Map.entry(at(0, 2, -1), SMOOTH_STONE_SLAB),
                    Map.entry(at(0, 2, 0), SEA_LANTERN),
                    Map.entry(at(0, 2, 1), SMOOTH_STONE_SLAB),
                    Map.entry(at(1, 2, -1), SMOOTH_STONE_SLAB),
                    Map.entry(at(1, 2, 0), SMOOTH_STONE_SLAB),
                    Map.entry(at(1, 2, 1), SMOOTH_STONE_SLAB)),
            Map.of());

    private final NamespacedKey key;
    private final Map<BlockPos, Material> parts;
    private final Map<BlockPos, Material> finished;

    /** @param finished what looks different when the work is done */
    Site(String key, Map<BlockPos, Material> parts, Map<BlockPos, Material> finished) {
        this.key = SpaceKeys.of(key);
        this.parts = parts;
        this.finished = finished;
    }

    private static BlockPos at(int x, int y, int z) {
        return new BlockPos(x, y, z);
    }

    /** Under it the chunk remembers where the site stands. */
    NamespacedKey key() {
        return this.key;
    }

    Map<BlockPos, Material> parts() {
        return this.parts;
    }

    Map<BlockPos, Material> finished() {
        return this.finished;
    }

    /** Camps are only there to be seen. */
    boolean isForClicks() {
        return switch (this) {
            case PROBE, RADIO_MAST, ROVER, SUPPLY_BOX, BEACON -> true;
            case PIRATE_CAMP, GUARD_POST, POACHER_CAMP, PRISON -> false;
        };
    }

    /** Blocks from the middle to the east and west end. */
    int halfLength() {
        return reach(BlockPos::x);
    }

    /** Blocks from the middle to the north and south end. */
    int halfWidth() {
        return reach(BlockPos::z);
    }

    private int reach(ToIntFunction<BlockPos> axis) {
        return this.parts.keySet().stream().mapToInt(axis).map(Math::abs).max().orElse(0);
    }
}
