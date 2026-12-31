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

import de.datenente.cyberente.space.moon.station.BlockPos;
import de.datenente.cyberente.space.moon.station.Terrain;
import de.datenente.cyberente.space.planets.PlanetGround;
import de.datenente.cyberente.space.town.road.RoadSearch.Column;
import de.datenente.cyberente.space.town.road.RoadSearch.Ground;
import de.datenente.cyberente.space.town.road.RoadSearch.Place;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.bukkit.Material;

/**
 * The blocks of a road along its columns, three wide. Mostly only the topmost block of the ground changes, and plants over it go
 * away; where the road leaves the ground it is cut into it, raised on earth or a bridge.
 *
 * @param way what one walks on, with what is below and above it
 * @param lamps beside it
 */
record RoadPlan(Map<BlockPos, String> way, Map<BlockPos, String> lamps) {

    private static final int[][] SIDES = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
    private static final String[] SURFACE = {"dirt_path", "dirt_path", "packed_mud", "dirt_path", "coarse_dirt"};
    private static final String BRIDGE = "spruce_slab[type=top]";
    private static final String EARTH = "dirt";

    /** A road that lies higher over the ground is a bridge. */
    private static final int HIGHEST_EARTH = 3;

    private static final int LAMP_SPACING = 14;
    private static final int LAMP_ASIDE = 2;

    static RoadPlan of(List<Place> road, RoadLand land) {
        Map<Column, Integer> heights = heights(road, land);
        Map<BlockPos, String> way = new HashMap<>();
        heights.forEach((column, height) -> pave(column, height, land, way));
        return new RoadPlan(Map.copyOf(way), Map.copyOf(lamps(road, land, heights)));
    }

    /** The middle of the road first: its sides never get in its way. */
    private static Map<Column, Integer> heights(List<Place> road, RoadLand land) {
        Map<Column, Integer> heights = new HashMap<>();
        for (Place place : road) heights.put(place.column(), place.height());
        for (Place place : road) {
            boolean isOnGround = isOnGround(place, land);
            for (int[] step : SIDES) {
                Column side = place.column().next(step);
                Optional<Ground> ground = land.at(side);
                if (ground.isEmpty()) continue;
                int own = ground.get().height();
                if (Math.abs(own - place.height()) <= 1) heights.putIfAbsent(side, own);
                else if (!isOnGround && place.height() >= land.lowest(side)) heights.putIfAbsent(side, place.height());
            }
        }
        return heights;
    }

    private static boolean isOnGround(Place place, RoadLand land) {
        return land.at(place.column()).orElseThrow().height() == place.height();
    }

    private static void pave(Column column, int height, RoadLand land, Map<BlockPos, String> way) {
        Ground ground = land.at(column).orElseThrow();
        int mixed = column.x() * 31 + column.z() * 17 + column.x() * column.z();
        boolean isBridge = ground.isWater() || height - ground.height() > HIGHEST_EARTH;
        String surface = isBridge ? BRIDGE : SURFACE[Math.floorMod(mixed, SURFACE.length)];
        way.put(new BlockPos(column.x(), height, column.z()), surface);
        for (int y = ground.height() + 1; y < height && !isBridge; y++) {
            way.put(new BlockPos(column.x(), y, column.z()), EARTH);
        }
        for (int y = height + 1; y <= Math.max(height, ground.height()) + RoadLand.HEAD_ROOM; y++) {
            if (Terrain.isAir(land.type(column, y))) continue;
            way.put(new BlockPos(column.x(), y, column.z()), "air");
        }
    }

    private static Map<BlockPos, String> lamps(List<Place> road, RoadLand land, Map<Column, Integer> heights) {
        Map<BlockPos, String> lamps = new HashMap<>();
        for (int i = LAMP_SPACING / 2; i < road.size() - 1; i += LAMP_SPACING) {
            if (!isOnGround(road.get(i), land)) continue;
            Column before = road.get(i - 1).column();
            Column column = road.get(i).column();
            int[] aside = {(column.z() - before.z()) * LAMP_ASIDE, (column.x() - before.x()) * LAMP_ASIDE};
            Column place = column.next(aside);
            Optional<Ground> ground = land.at(place).filter(found -> !found.isWater());
            if (ground.isEmpty() || heights.containsKey(place)) continue;
            BlockPos foot = new BlockPos(place.x(), ground.get().height(), place.z());
            if (!isFree(land, place, foot.y())) continue;
            lamps.put(foot.up(1), "spruce_fence");
            lamps.put(foot.up(2), "spruce_fence");
            lamps.put(foot.up(3), "lantern[hanging=false]");
        }
        return lamps;
    }

    private static boolean isFree(RoadLand land, Column column, int ground) {
        Set<Material> liquids = Set.of(Material.WATER, Material.LAVA);
        for (int up = 1; up <= RoadLand.HEAD_ROOM; up++) {
            Material type = land.type(column, ground + up);
            if (PlanetGround.isGround(type) || liquids.contains(type)) return false;
        }
        return true;
    }
}
