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
package de.datenente.cyberente.space.missions.probe;

import de.datenente.cyberente.space.SpaceKeys;
import de.datenente.cyberente.space.moon.station.BlockPos;
import de.datenente.cyberente.space.moon.terrain.MoonGround;
import java.util.Comparator;
import java.util.Map;
import java.util.Optional;
import java.util.stream.IntStream;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.persistence.PersistentDataType;

/**
 * A crashed probe as blocks on top of the moon, at most one in a chunk and never across its border. The chunk remembers
 * it, so it is known after a restart as well. Only air is replaced, and only its own blocks go again. Everything on the
 * region of the chunk.
 */
final class ProbeWreck {

    private static final NamespacedKey KEY = SpaceKeys.of("probe_wreck");

    static final int HALF_LENGTH = 2;
    static final int HALF_WIDTH = 1;

    /** Relative to the block in the middle, right on the ground. Nothing of value, nobody should want to take it. */
    static final Map<BlockPos, Material> PARTS = Map.of(
            new BlockPos(0, 0, 0), Material.GRAY_CONCRETE,
            new BlockPos(0, 0, -1), Material.SMOOTH_STONE_SLAB,
            new BlockPos(0, 0, 1), Material.SMOOTH_STONE_SLAB,
            new BlockPos(0, 1, 0), Material.OCHRE_FROGLIGHT,
            new BlockPos(-1, 1, 0), Material.DAYLIGHT_DETECTOR,
            new BlockPos(1, 1, 0), Material.DAYLIGHT_DETECTOR,
            new BlockPos(-2, 1, 0), Material.DAYLIGHT_DETECTOR,
            new BlockPos(2, 1, 0), Material.DAYLIGHT_DETECTOR,
            new BlockPos(0, 2, 0), Material.LIGHTNING_ROD);

    private ProbeWreck() {}

    /**
     * Ground for a probe.
     *
     * @param base the height above the highest block below it
     * @param slope the difference to the lowest one
     */
    private record Spot(int x, int z, int base, int slope, boolean natural, double distance) {}

    /** Puts the probe into the chunk of this place, or repairs the one that is there. Returns its middle. */
    static Block raise(Location place) {
        Chunk chunk = place.getChunk();
        Block middle = find(chunk).orElseGet(() -> {
            Spot spot = best(place);
            int[] position = {spot.x(), spot.base(), spot.z()};
            chunk.getPersistentDataContainer().set(KEY, PersistentDataType.INTEGER_ARRAY, position);
            return chunk.getWorld().getBlockAt(spot.x(), spot.base(), spot.z());
        });
        PARTS.forEach((offset, material) -> {
            Block block = middle.getRelative(offset.x(), offset.y(), offset.z());
            if (block.isEmpty()) block.setType(material, false);
        });
        return middle;
    }

    static Optional<Block> find(Chunk chunk) {
        int[] at = chunk.getPersistentDataContainer().get(KEY, PersistentDataType.INTEGER_ARRAY);
        return at == null || at.length != 3
                ? Optional.empty()
                : Optional.of(chunk.getWorld().getBlockAt(at[0], at[1], at[2]));
    }

    /** Whether this block belongs to a probe. */
    static boolean isPart(Block block) {
        if (!PARTS.containsValue(block.getType())) return false;
        return find(block.getChunk())
                .map(middle -> PARTS.get(new BlockPos(
                        block.getX() - middle.getX(), block.getY() - middle.getY(), block.getZ() - middle.getZ())))
                .filter(material -> material == block.getType())
                .isPresent();
    }

    static void clear(Chunk chunk) {
        find(chunk)
                .ifPresent(middle -> PARTS.forEach((offset, material) -> {
                    Block block = middle.getRelative(offset.x(), offset.y(), offset.z());
                    if (block.getType() == material) block.setType(Material.AIR, false);
                }));
        chunk.getPersistentDataContainer().remove(KEY);
    }

    // region Ground
    /** Natural and flat if possible, then close to the place. There is always one: on top of everything is air. */
    private static Spot best(Location place) {
        int cornerX = place.getBlockX() & ~15;
        int cornerZ = place.getBlockZ() & ~15;
        return IntStream.range(HALF_LENGTH, 16 - HALF_LENGTH)
                .boxed()
                .flatMap(x -> IntStream.range(HALF_WIDTH, 16 - HALF_WIDTH)
                        .mapToObj(z -> spot(place, cornerX + x, cornerZ + z)))
                .min(Comparator.comparing(Spot::natural)
                        .reversed()
                        .thenComparing(Spot::slope)
                        .thenComparing(Spot::distance))
                .orElseThrow();
    }

    private static Spot spot(Location place, int x, int z) {
        World world = place.getWorld();
        int lowest = Integer.MAX_VALUE;
        int highest = Integer.MIN_VALUE;
        boolean natural = true;
        for (int dx = -HALF_LENGTH; dx <= HALF_LENGTH; dx++) {
            for (int dz = -HALF_WIDTH; dz <= HALF_WIDTH; dz++) {
                Block ground = world.getHighestBlockAt(x + dx, z + dz);
                lowest = Math.min(lowest, ground.getY());
                highest = Math.max(highest, ground.getY());
                natural &= MoonGround.isNatural(ground.getType());
            }
        }
        double distance = Math.hypot(x - place.getBlockX(), z - place.getBlockZ());
        return new Spot(x, z, highest + 1, highest - lowest, natural, distance);
    }
    // endregion
}
