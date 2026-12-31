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
package de.datenente.cyberente.space.town.road;

import de.datenente.cyberente.space.moon.station.StationSite.ChunkPos;
import de.datenente.cyberente.space.moon.station.Terrain;
import de.datenente.cyberente.space.planets.PlanetGround;
import de.datenente.cyberente.space.town.road.RoadSearch.Column;
import de.datenente.cyberente.space.town.road.RoadSearch.Ground;
import de.datenente.cyberente.space.town.road.TownRoad.Nature;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import org.bukkit.ChunkSnapshot;
import org.bukkit.Material;

/** The land between the station and the town, from snapshots. A road keeps away from everything players have built. */
final class RoadLand implements RoadSearch.Land {

    /** Blocks between the road and what somebody has built. */
    private static final int DISTANCE = 4;

    /** So far below the surface it is known what a road that is cut into the ground would come close to. */
    private static final int KNOWN_DEPTH = 48;

    private static final Set<Material> LIQUIDS = Set.of(Material.WATER, Material.LAVA, Material.BUBBLE_COLUMN);

    /** Free above the road. */
    static final int HEAD_ROOM = 3;

    /** What the road itself is made of: one that was interrupted goes on. */
    static final Set<Material> ROAD = Set.of(Material.DIRT_PATH, Material.PACKED_MUD, Material.SPRUCE_SLAB);

    /** Over these the road is a bridge, also where an earlier start has begun it. */
    private static final Set<Material> BRIDGED = Set.of(Material.WATER, Material.ICE, Material.SPRUCE_SLAB);

    private final Map<ChunkPos, ChunkSnapshot> chunks;
    private final Nature nature;
    private final Predicate<Column> isClosed;
    private final int minHeight;
    private final int maxHeight;

    private final Map<Column, Optional<Ground>> known = new HashMap<>();
    private final Map<Column, Boolean> built = new HashMap<>();
    private final Map<Column, Integer> lowest = new HashMap<>();
    private final Map<Column, Below> below = new HashMap<>();

    /**
     * What lies in a column that a cut must not come close to.
     *
     * @param foreign height of the topmost block that somebody may have placed
     * @param liquid height of the topmost one that would flow out
     */
    private record Below(int foreign, int liquid) {}

    /**
     * @param nature what lies and grows there by itself
     * @param isClosed the ground of the station and the town, which have their own ways: the road ends in front of them and may
     *     come close to what stands there
     */
    RoadLand(
            Map<ChunkPos, ChunkSnapshot> chunks,
            Nature nature,
            Predicate<Column> isClosed,
            int minHeight,
            int maxHeight) {
        this.chunks = chunks;
        this.nature = nature;
        this.isClosed = isClosed;
        this.minHeight = minHeight;
        this.maxHeight = maxHeight;
    }

    @Override
    public Optional<Ground> at(Column column) {
        return this.known.computeIfAbsent(column, this::look);
    }

    private Optional<Ground> look(Column column) {
        if (this.isClosed.test(column) || !isKnown(column) || isNearBuilt(column)) return Optional.empty();
        int y = highest(column);
        while (y > this.minHeight && isAbove(type(column, y))) y--;
        Material surface = type(column, y);
        boolean isWater = BRIDGED.contains(surface);
        if (!isWater && !ROAD.contains(surface) && !PlanetGround.isGround(surface)) return Optional.empty();
        return Optional.of(new Ground(y, isWater));
    }

    @Override
    public int lowest(Column column) {
        return this.lowest.computeIfAbsent(column, this::lookBelow);
    }

    private int lookBelow(Column column) {
        int height = at(column).orElseThrow().height();
        int lowest = this.minHeight;
        for (int dx = -DISTANCE; dx <= DISTANCE; dx++) {
            for (int dz = -DISTANCE; dz <= DISTANCE; dz++) {
                Column near = new Column(column.x() + dx, column.z() + dz);
                if (!isKnown(near)) continue;
                Below below = this.below.computeIfAbsent(near, this::below);
                if (!this.isClosed.test(near)) lowest = Math.max(lowest, below.foreign() + DISTANCE + 1);
                if (Math.abs(dx) <= 1 && Math.abs(dz) <= 1) lowest = Math.max(lowest, below.liquid());
            }
        }
        return Math.min(lowest, height);
    }

    private Below below(Column column) {
        int foreign = this.minHeight - DISTANCE;
        int liquid = this.minHeight;
        int top = highest(column);
        for (int y = Math.max(this.minHeight, top - KNOWN_DEPTH); y <= top; y++) {
            Material type = type(column, y);
            if (isForeign(column, type)) foreign = y;
            if (LIQUIDS.contains(type)) liquid = y;
        }
        return new Below(foreign, liquid);
    }

    private boolean isForeign(Column column, Material type) {
        return !ROAD.contains(type) && !this.nature.has(column.x(), column.z(), type);
    }

    /** Plants and leaves over the ground; a trunk stands in the way. */
    private static boolean isAbove(Material type) {
        boolean isSurface = type == Material.WATER
                || type == Material.ICE
                || type == Material.LAVA
                || type.name().endsWith("_LOG")
                || ROAD.contains(type)
                || PlanetGround.isGround(type);
        return !isSurface;
    }

    private boolean isNearBuilt(Column column) {
        for (int dx = -DISTANCE; dx <= DISTANCE; dx++) {
            for (int dz = -DISTANCE; dz <= DISTANCE; dz++) {
                Column near = new Column(column.x() + dx, column.z() + dz);
                if (!this.isClosed.test(near) && isBuilt(near)) return true;
            }
        }
        return false;
    }

    private boolean isBuilt(Column column) {
        return this.built.computeIfAbsent(column, this::looksBuilt);
    }

    /** From the top down to a cellar below the ground. */
    private boolean looksBuilt(Column column) {
        if (!isKnown(column)) return false;
        int below = 0;
        for (int y = highest(column); y >= this.minHeight && below <= DISTANCE; y--) {
            Material type = type(column, y);
            if (isForeign(column, type)) return true;
            if (below > 0 || PlanetGround.isGround(type)) below++;
        }
        return false;
    }

    private boolean isKnown(Column column) {
        return this.chunks.containsKey(chunk(column));
    }

    private static ChunkPos chunk(Column column) {
        return new ChunkPos(column.x() >> 4, column.z() >> 4);
    }

    private int highest(Column column) {
        int y = this.maxHeight - 1;
        while (y > this.minHeight && Terrain.isAir(type(column, y))) y--;
        return y;
    }

    Material type(Column column, int y) {
        return this.chunks.get(chunk(column)).getBlockType(column.x() & 15, y, column.z() & 15);
    }
}
