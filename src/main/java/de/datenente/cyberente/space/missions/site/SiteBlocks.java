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

import de.datenente.cyberente.space.missions.Planet;
import de.datenente.cyberente.space.moon.station.BlockPos;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Optional;
import java.util.stream.IntStream;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.persistence.PersistentDataType;

/**
 * A {@link Site} as blocks on top of a planet, at most one of each kind in a chunk and never across its border. The chunk
 * remembers it, so it is known after a restart as well. Only air is replaced, and only its own blocks go again.
 * Everything on the region of the chunk.
 */
public final class SiteBlocks {

    private static final int CHUNK = 16;

    /** A column of light above it, for everybody in sight. */
    private static final int BEAM_FROM = 3;

    private static final int BEAM_TO = 24;

    private SiteBlocks() {}

    /**
     * Ground for a site.
     *
     * @param base the height above the highest block below it
     * @param slope the difference to the lowest one
     */
    private record Spot(int x, int z, int base, int slope, boolean natural, double distance) {}

    /**
     * Puts the site into the chunk of this place, or repairs the one that is there, as it is before the work. Returns its
     * middle.
     */
    public static Block raise(Site site, Location place) {
        Chunk chunk = place.getChunk();
        Block middle = find(site, chunk).orElseGet(() -> {
            Spot spot = best(site, place);
            int[] position = {spot.x(), spot.base(), spot.z()};
            chunk.getPersistentDataContainer().set(site.key(), PersistentDataType.INTEGER_ARRAY, position);
            return chunk.getWorld().getBlockAt(spot.x(), spot.base(), spot.z());
        });
        site.parts().forEach((offset, material) -> {
            Block block = relative(middle, offset);
            if (isFree(block) || block.getType() == site.finished().get(offset)) block.setType(material, false);
        });
        return middle;
    }

    /** Shows from far away where it is. */
    public static void signal(Block middle) {
        World world = middle.getWorld();
        Location center = middle.getLocation().toCenterLocation();
        for (int height = BEAM_FROM; height <= BEAM_TO; height++) {
            world.spawnParticle(Particle.END_ROD, center.clone().add(0, height, 0), 1, 0.05, 0.3, 0.05, 0, null, true);
        }
        world.playSound(center, Sound.BLOCK_NOTE_BLOCK_BIT, SoundCategory.BLOCKS, 2f, 1.8f);
    }

    public static Optional<Block> find(Site site, Chunk chunk) {
        int[] at = chunk.getPersistentDataContainer().get(site.key(), PersistentDataType.INTEGER_ARRAY);
        return at == null || at.length != 3
                ? Optional.empty()
                : Optional.of(chunk.getWorld().getBlockAt(at[0], at[1], at[2]));
    }

    /** The site this block belongs to. */
    static Optional<Site> at(Block block) {
        return Arrays.stream(Site.values()).filter(site -> isPart(site, block)).findFirst();
    }

    private static boolean isPart(Site site, Block block) {
        Material type = block.getType();
        if (!site.parts().containsValue(type) && !site.finished().containsValue(type)) return false;
        return find(site, block.getChunk())
                .map(middle -> new BlockPos(
                        block.getX() - middle.getX(), block.getY() - middle.getY(), block.getZ() - middle.getZ()))
                .filter(offset ->
                        site.parts().get(offset) == type || site.finished().get(offset) == type)
                .isPresent();
    }

    // region Work
    /** Shows that the work is done. */
    static void finish(Site site, Chunk chunk) {
        find(site, chunk).ifPresent(middle -> {
            site.finished().forEach((offset, material) -> {
                Block block = relative(middle, offset);
                if (block.getType() == site.parts().get(offset)) block.setType(material, false);
            });
            Location center = middle.getLocation().toCenterLocation().add(0, 1.5, 0);
            center.getWorld().spawnParticle(Particle.HAPPY_VILLAGER, center, 30, 0.8, 1, 0.8);
            center.getWorld().playSound(center, Sound.BLOCK_BEACON_ACTIVATE, SoundCategory.BLOCKS, 1f, 1.4f);
        });
    }

    static boolean isFinished(Site site, Chunk chunk) {
        return find(site, chunk).stream()
                .anyMatch(middle -> site.finished().entrySet().stream()
                        .anyMatch(part -> relative(middle, part.getKey()).getType() == part.getValue()));
    }

    public static void clear(Site site, Chunk chunk) {
        find(site, chunk)
                .ifPresent(middle -> site.parts().forEach((offset, material) -> {
                    Block block = relative(middle, offset);
                    if (block.getType() == material
                            || block.getType() == site.finished().get(offset)) {
                        block.setType(Material.AIR, false);
                    }
                }));
        chunk.getPersistentDataContainer().remove(site.key());
    }
    // endregion

    /** Grass and flowers make room. */
    private static boolean isFree(Block block) {
        return block.isEmpty() || block.isReplaceable() && !block.isLiquid();
    }

    private static Block relative(Block middle, BlockPos offset) {
        return middle.getRelative(offset.x(), offset.y(), offset.z());
    }

    // region Ground
    /** Natural and flat if possible, then close to the place. There is always one: on top of everything is air. */
    private static Spot best(Site site, Location place) {
        int cornerX = place.getBlockX() & -CHUNK;
        int cornerZ = place.getBlockZ() & -CHUNK;
        int length = site.halfLength();
        int width = site.halfWidth();
        return IntStream.range(length, CHUNK - length)
                .boxed()
                .flatMap(x -> IntStream.range(width, CHUNK - width)
                        .mapToObj(z -> spot(site, place, cornerX + x, cornerZ + z)))
                .min(Comparator.comparing(Spot::natural)
                        .reversed()
                        .thenComparing(Spot::slope)
                        .thenComparing(Spot::distance))
                .orElseThrow();
    }

    private static Spot spot(Site site, Location place, int x, int z) {
        World world = place.getWorld();
        Planet planet = Planet.of(world).orElseThrow();
        int lowest = Integer.MAX_VALUE;
        int highest = Integer.MIN_VALUE;
        boolean natural = true;
        for (int dx = -site.halfLength(); dx <= site.halfLength(); dx++) {
            for (int dz = -site.halfWidth(); dz <= site.halfWidth(); dz++) {
                Block ground = planet.top(world, x + dx, z + dz);
                lowest = Math.min(lowest, ground.getY());
                highest = Math.max(highest, ground.getY());
                natural &= planet.isGood(ground.getType());
            }
        }
        double distance = Math.hypot(x - place.getBlockX(), z - place.getBlockZ());
        return new Spot(x, z, highest + 1, highest - lowest, natural, distance);
    }
    // endregion
}
