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

    /** Free above the road. */
    static final int HEAD_ROOM = 3;

    /** What the road itself is made of: one that was interrupted goes on. */
    static final Set<Material> ROAD = Set.of(Material.DIRT_PATH, Material.PACKED_MUD, Material.SPRUCE_SLAB);

    private final Map<ChunkPos, ChunkSnapshot> chunks;
    private final Predicate<Material> natural;
    private final Predicate<Column> isOurs;
    private final Predicate<Column> isTown;
    private final int minHeight;
    private final int maxHeight;

    private final Map<Column, Optional<Ground>> known = new HashMap<>();
    private final Map<Column, Boolean> built = new HashMap<>();

    /**
     * @param natural what lies and grows there by itself
     * @param isOurs where only the plugin builds: close to those blocks a road is fine
     * @param isTown the ground of the town, which has its own streets: the road ends in front of it
     */
    RoadLand(
            Map<ChunkPos, ChunkSnapshot> chunks,
            Predicate<Material> natural,
            Predicate<Column> isOurs,
            Predicate<Column> isTown,
            int minHeight,
            int maxHeight) {
        this.chunks = chunks;
        this.natural = natural;
        this.isOurs = isOurs;
        this.isTown = isTown;
        this.minHeight = minHeight;
        this.maxHeight = maxHeight;
    }

    @Override
    public Optional<Ground> at(Column column) {
        return this.known.computeIfAbsent(column, this::look);
    }

    private Optional<Ground> look(Column column) {
        if (this.isTown.test(column) || !isKnown(column) || isNearBuilt(column)) return Optional.empty();
        int y = highest(column);
        while (y > this.minHeight && isAbove(type(column, y))) y--;
        Material surface = type(column, y);
        boolean isWater = surface == Material.WATER || surface == Material.ICE;
        if (!isWater && !ROAD.contains(surface) && !PlanetGround.isGround(surface)) return Optional.empty();
        return Optional.of(new Ground(y, isWater));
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
        if (isBuilt(column)) return true;
        if (this.isOurs.test(column)) return false;
        for (int dx = -DISTANCE; dx <= DISTANCE; dx++) {
            for (int dz = -DISTANCE; dz <= DISTANCE; dz++) {
                Column near = new Column(column.x() + dx, column.z() + dz);
                if (!this.isOurs.test(near) && isBuilt(near)) return true;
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
            if (!this.natural.test(type) && !ROAD.contains(type)) return true;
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
