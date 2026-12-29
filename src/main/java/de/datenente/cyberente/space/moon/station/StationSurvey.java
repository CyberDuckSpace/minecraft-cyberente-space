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
package de.datenente.cyberente.space.moon.station;

import de.datenente.cyberente.space.moon.station.StationChunks.Placement;
import de.datenente.cyberente.space.moon.station.StationSite.ChunkPos;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.stream.IntStream;
import org.bukkit.ChunkSnapshot;
import org.bukkit.Material;
import org.bukkit.block.data.BlockData;

/**
 * The present blocks of a site from chunk snapshots. Snapshots are immutable, so everything here may run
 * asynchronously.
 */
public final class StationSurvey {

    /** Up to this far below the new ground there must be no player blocks (cellars). */
    private static final int CHECK_DEPTH = 6;

    /** A pillar under the station goes down at most this far. */
    private static final int MAX_FILL = 64;

    /** Over the void the ground is only this thick. */
    private static final int ISLAND_DEPTH = 6;

    private final StationSite site;
    private final Terrain terrain;
    private final Map<ChunkPos, ChunkSnapshot> chunks;
    private final int minHeight;
    private final int maxHeight;

    /** Columns that stay as they are: something of the plugin stands there. */
    private final Columns kept;

    /** Columns of blocks, relative to the middle of the site. */
    @FunctionalInterface
    interface Columns {
        boolean contains(int dx, int dz);
    }

    /**
     * @param minHeight lowest block of the world
     * @param maxHeight first height above the world
     */
    public StationSurvey(
            StationSite site, Terrain terrain, Map<ChunkPos, ChunkSnapshot> chunks, int minHeight, int maxHeight) {
        this(site, terrain, chunks, minHeight, maxHeight, (dx, dz) -> false);
    }

    /** @param kept columns that are neither checked nor levelled */
    StationSurvey(
            StationSite site,
            Terrain terrain,
            Map<ChunkPos, ChunkSnapshot> chunks,
            int minHeight,
            int maxHeight,
            Columns kept) {
        this.kept = kept;
        this.site = site;
        this.terrain = terrain;
        this.chunks = Map.copyOf(chunks);
        this.minHeight = minHeight;
        this.maxHeight = maxHeight;
    }

    /** The floor height (average ground) if the station can be built here, empty if players built something. */
    public OptionalInt freeFloor() {
        long sum = 0;
        int columns = 0;
        int radius = this.terrain.area().reach();
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                if (!this.terrain.isFlat(dx, dz)) continue;
                sum += ground(dx, dz);
                columns++;
            }
        }
        int floor = Math.toIntExact(Math.round((double) sum / columns));
        return isNatural(floor) ? OptionalInt.of(floor) : OptionalInt.empty();
    }

    /**
     * Like {@link #freeFloor}, but as high as most of the ground is: a hole or the end of an island pulls nothing down. Empty as
     * well if there is no ground at all.
     */
    public OptionalInt commonFloor() {
        int[] heights = flatHeights().filter(height -> height > this.minHeight).toArray();
        if (heights.length == 0) return OptionalInt.empty();
        int floor = heights[heights.length / 2];
        return isNatural(floor) ? OptionalInt.of(floor) : OptionalInt.empty();
    }

    /** Of the ground in the flat area, the lowest first. */
    private IntStream flatHeights() {
        int radius = this.terrain.area().reach();
        return IntStream.rangeClosed(-radius, radius)
                .flatMap(dx -> IntStream.rangeClosed(-radius, radius)
                        .filter(dz -> this.terrain.isFlat(dx, dz))
                        .map(dz -> ground(dx, dz)))
                .sorted();
    }

    /** Whether players have built nothing on the way to this height of the floor. */
    boolean isNatural(int floor) {
        return firstBuilt(floor).isEmpty();
    }

    /** A block that is not from the planet itself, in the world. */
    Optional<BlockPos> firstBuilt(int floor) {
        int reach = this.terrain.reach();
        for (int dx = -reach; dx <= reach; dx++) {
            for (int dz = -reach; dz <= reach; dz++) {
                if (!isAffected(dx, dz)) continue;
                Optional<BlockPos> built = builtIn(dx, dz, floor);
                if (built.isPresent()) return built;
            }
        }
        return Optional.empty();
    }

    private boolean isAffected(int dx, int dz) {
        return this.terrain.isAffected(dx, dz) && !this.kept.contains(dx, dz);
    }

    private Optional<BlockPos> builtIn(int dx, int dz, int floor) {
        int ground = ground(dx, dz);
        int lowest = Math.min(ground, this.terrain.height(dx, dz, ground, floor)) - CHECK_DEPTH;
        for (int y = highest(dx, dz); y >= Math.max(lowest, this.minHeight); y--) {
            if (!this.terrain.natural().test(type(dx, y, dz))) return Optional.of(world(dx, y, dz));
        }
        return Optional.empty();
    }

    /** The blocks that level the ground: air above the new height, ground down to the first solid block. */
    Map<BlockPos, Material> levelling(int floor) {
        Map<BlockPos, Material> changes = new HashMap<>();
        int reach = this.terrain.reach();
        for (int dx = -reach; dx <= reach; dx++) {
            for (int dz = -reach; dz <= reach; dz++) {
                if (isAffected(dx, dz)) level(dx, dz, floor, changes);
            }
        }
        return changes;
    }

    private void level(int dx, int dz, int floor, Map<BlockPos, Material> changes) {
        int height = this.terrain.height(dx, dz, ground(dx, dz), floor);
        for (int y = highest(dx, dz); y > height; y--) {
            changes.put(world(dx, y, dz), Material.AIR);
        }
        int lowest = Math.max(this.minHeight, height - (isBottomless(dx, dz) ? ISLAND_DEPTH : MAX_FILL));
        for (int y = height; y > lowest && isOpen(type(dx, y, dz)); y--) {
            changes.put(world(dx, y, dz), this.terrain.fill());
        }
    }

    /**
     * Levelled ground with a building on top, sorted by chunk.
     *
     * @param building relative to the middle of the site and its floor
     */
    public Map<ChunkPos, List<Placement>> placements(int floor, Map<BlockPos, BlockData> building) {
        return placements(floor, levelling(floor), building);
    }

    /** @param prepared what is placed before the building, in the world */
    public Map<ChunkPos, List<Placement>> placements(
            int floor, Map<BlockPos, Material> prepared, Map<BlockPos, BlockData> building) {
        Map<Material, BlockData> ground = new EnumMap<>(Material.class);
        Map<BlockPos, BlockData> blocks = new HashMap<>();
        prepared.forEach(
                (pos, material) -> blocks.put(pos, ground.computeIfAbsent(material, Material::createBlockData)));
        building.forEach((pos, data) -> blocks.put(world(pos.x(), floor + pos.y(), pos.z()), data));

        Map<ChunkPos, List<Placement>> placements = new HashMap<>();
        blocks.forEach((pos, data) -> placements
                .computeIfAbsent(ChunkPos.of(pos), chunk -> new ArrayList<>())
                .add(new Placement(pos, data)));
        return placements;
    }

    /** How much higher the highest ground of the flat area is than the lowest. */
    public int slope() {
        int lowest = Integer.MAX_VALUE;
        int highest = Integer.MIN_VALUE;
        int radius = this.terrain.area().reach();
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                if (!this.terrain.isFlat(dx, dz)) continue;
                int ground = ground(dx, dz);
                lowest = Math.min(lowest, ground);
                highest = Math.max(highest, ground);
            }
        }
        return highest - lowest;
    }

    /** What stands at a place of the site. */
    Material at(BlockPos pos, int floor) {
        return type(pos.x(), floor + pos.y(), pos.z());
    }

    /** For the log. */
    String describe(BlockPos world) {
        Material type = type(world.x() - this.site.x(), world.y(), world.z() - this.site.z());
        return type.getKey().getKey() + " at " + world.x() + " " + world.y() + " " + world.z();
    }

    public BlockPos world(int dx, int y, int dz) {
        return new BlockPos(this.site.x() + dx, y, this.site.z() + dz);
    }

    // region Columns
    /** The highest block that is no air. */
    private int highest(int dx, int dz) {
        int y = this.maxHeight - 1;
        while (y > this.minHeight && Terrain.isAir(type(dx, y, dz))) y--;
        return y;
    }

    /** The highest block that is neither air nor a snow layer. */
    private int ground(int dx, int dz) {
        int y = highest(dx, dz);
        while (y > this.minHeight && isOpen(type(dx, y, dz))) y--;
        return y;
    }

    private boolean isOpen(Material type) {
        return this.terrain.open().test(type);
    }

    /** At the edge of an island in the void there is nothing to stand on. */
    private boolean isBottomless(int dx, int dz) {
        return ground(dx, dz) <= this.minHeight && isOpen(type(dx, this.minHeight, dz));
    }

    /** What stands in a column of the site, at a height of the world. */
    public Material type(int dx, int y, int dz) {
        int x = this.site.x() + dx;
        int z = this.site.z() + dz;
        return this.chunks.get(new ChunkPos(x >> 4, z >> 4)).getBlockType(x & 15, y, z & 15);
    }
    // endregion
}
