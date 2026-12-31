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
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.bukkit.Material;

/**
 * The blocks of a road along its columns, three wide. Only the topmost block of the ground changes, and plants over it go away.
 *
 * @param way what one walks on
 * @param lamps beside it
 */
record RoadPlan(Map<BlockPos, String> way, Map<BlockPos, String> lamps) {

    private static final int[][] WIDE = {{0, 0}, {1, 0}, {-1, 0}, {0, 1}, {0, -1}};
    private static final String[] SURFACE = {"dirt_path", "dirt_path", "packed_mud", "dirt_path", "coarse_dirt"};
    private static final String BRIDGE = "spruce_slab[type=top]";

    private static final int LAMP_SPACING = 14;
    private static final int LAMP_ASIDE = 2;

    static RoadPlan of(List<Column> road, RoadLand land) {
        Map<BlockPos, String> way = new HashMap<>();
        for (Column column : road) {
            int height = land.at(column).orElseThrow().height();
            for (int[] step : WIDE) {
                Column wide = column.next(step);
                land.at(wide)
                        .filter(ground -> Math.abs(ground.height() - height) <= 1)
                        .ifPresent(ground -> pave(wide, ground, land, way));
            }
        }
        return new RoadPlan(Map.copyOf(way), Map.copyOf(lamps(road, land, way)));
    }

    private static void pave(Column column, Ground ground, RoadLand land, Map<BlockPos, String> way) {
        int mixed = column.x() * 31 + column.z() * 17 + column.x() * column.z();
        String surface = ground.isWater() ? BRIDGE : SURFACE[Math.floorMod(mixed, SURFACE.length)];
        way.put(new BlockPos(column.x(), ground.height(), column.z()), surface);
        for (int up = 1; up <= RoadLand.HEAD_ROOM; up++) {
            if (Terrain.isAir(land.type(column, ground.height() + up))) continue;
            way.put(new BlockPos(column.x(), ground.height() + up, column.z()), "air");
        }
    }

    private static Map<BlockPos, String> lamps(List<Column> road, RoadLand land, Map<BlockPos, String> way) {
        Map<BlockPos, String> lamps = new HashMap<>();
        for (int i = LAMP_SPACING / 2; i < road.size() - 1; i += LAMP_SPACING) {
            Column before = road.get(i - 1);
            Column column = road.get(i);
            int[] aside = {(column.z() - before.z()) * LAMP_ASIDE, (column.x() - before.x()) * LAMP_ASIDE};
            Column place = column.next(aside);
            Optional<Ground> ground = land.at(place).filter(found -> !found.isWater());
            if (ground.isEmpty()) continue;
            BlockPos foot = new BlockPos(place.x(), ground.get().height(), place.z());
            if (way.containsKey(foot) || !isFree(land, place, foot.y())) continue;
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
