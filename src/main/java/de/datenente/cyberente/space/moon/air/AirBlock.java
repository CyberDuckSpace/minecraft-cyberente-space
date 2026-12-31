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
package de.datenente.cyberente.space.moon.air;

import de.datenente.cyberente.space.MarkedBlocks;
import de.datenente.cyberente.space.SpaceKeys;
import de.datenente.cyberente.space.moon.station.BlockPos;
import de.datenente.cyberente.space.moon.station.StationChunks.Placement;
import java.util.Arrays;
import java.util.Collection;
import java.util.Set;
import java.util.stream.Collectors;
import org.bukkit.Chunk;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Tag;
import org.bukkit.block.Block;
import org.bukkit.block.TileState;
import org.bukkit.persistence.PersistentDataType;

/**
 * Air generators and ducts as blocks. The generator has its mark in itself. Ducts cannot hold one, their places are
 * saved in the chunk. All of it on the region of the block, and it stays with the world.
 */
public final class AirBlock {

    /** Looks like a machine, and nobody builds walls of it. */
    public static final Material GENERATOR = Material.CRAFTER;

    /** Looks like a vent. Wax keeps its colour. */
    public static final Material DUCT = Material.WAXED_OXIDIZED_COPPER_GRATE;

    /** With and without wax, in every colour. */
    private static final Set<Material> GRATES = Arrays.stream(Material.values())
            .filter(type -> type.name().endsWith("COPPER_GRATE"))
            .collect(Collectors.toUnmodifiableSet());

    private static final NamespacedKey GENERATOR_KEY = SpaceKeys.of("air_generator");
    private static final MarkedBlocks DUCTS = new MarkedBlocks("air_ducts");

    private AirBlock() {}

    /** Blueprints have just been placed in this chunk: the two devices among the blocks become real ones. */
    public static void markBuilt(Chunk chunk, Collection<Placement> placements) {
        for (Placement placement : placements) {
            BlockPos pos = placement.pos();
            Material type = placement.data().getMaterial();
            if (type == GENERATOR) markGenerator(chunk.getBlock(pos.x() & 15, pos.y(), pos.z() & 15));
            else if (type == DUCT) markDuct(chunk.getBlock(pos.x() & 15, pos.y(), pos.z() & 15));
        }
    }

    // region Generator
    public static boolean isGenerator(Block block) {
        return block.getType() == GENERATOR
                && block.getState(false) instanceof TileState state
                && state.getPersistentDataContainer().has(GENERATOR_KEY);
    }

    public static void markGenerator(Block block) {
        if (!(block.getState() instanceof TileState state)) return;
        state.getPersistentDataContainer().set(GENERATOR_KEY, PersistentDataType.BOOLEAN, true);
        state.update();
    }

    /** What a generator stands on, 3x3 blocks, like the defense laser. */
    public static boolean isBase(Material type) {
        return Tag.BEACON_BASE_BLOCKS.isTagged(type);
    }
    // endregion

    // region Ducts
    /** An axe takes the wax away, after that the block may change its colour: it stays a duct. */
    public static boolean canBeDuct(Material type) {
        return GRATES.contains(type);
    }

    public static boolean isDuct(Block block) {
        return canBeDuct(block.getType()) && DUCTS.has(block);
    }

    /** The places of the ducts in a chunk, see {@link MarkedBlocks#place}. Something else may stand there by now. */
    public static Set<Integer> ducts(Chunk chunk) {
        return DUCTS.in(chunk);
    }

    public static void markDuct(Block block) {
        DUCTS.add(block);
    }

    public static void unmarkDuct(Block block) {
        DUCTS.remove(block);
    }
    // endregion
}
