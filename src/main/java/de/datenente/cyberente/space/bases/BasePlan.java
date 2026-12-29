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
package de.datenente.cyberente.space.bases;

import de.datenente.cyberente.space.missions.Planet;
import de.datenente.cyberente.space.moon.station.Area;
import de.datenente.cyberente.space.moon.station.BlockPos;
import de.datenente.cyberente.space.moon.station.Palette;
import de.datenente.cyberente.space.moon.station.StationZone;
import de.datenente.cyberente.space.moon.station.Terrain;
import de.datenente.cyberente.space.moon.station.Turn;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.Material;

/**
 * A side base as it stands on a planet, relative to its middle and floor.
 *
 * @param solid what belongs to it, for its protection
 * @param crops what grows in its greenhouse
 * @param arrival where somebody comes in
 */
record BasePlan(
        Map<BlockPos, String> blocks, Map<BlockPos, Material> solid, Map<BlockPos, Material> crops, BlockPos arrival) {

    /** All blocks lie within this distance from the middle, except for the landing pad. */
    static final int RADIUS = 16;

    static final int TRANSITION = 8;

    /** There are few, and the protection compares them all the time: each is only made once. */
    private static final Map<Key, BasePlan> KNOWN = new ConcurrentHashMap<>();

    private record Key(Planet planet, BaseLayout layout, Turn turn, boolean hasPad) {}

    /** @param hasPad whether there is a landing pad in front of the door */
    static BasePlan of(Planet planet, BaseLayout layout, Turn turn, boolean hasPad) {
        return KNOWN.computeIfAbsent(new Key(planet, layout, turn, hasPad), BasePlan::create);
    }

    private static BasePlan create(Key key) {
        Map<BlockPos, String> blocks =
                key.turn().blocks(key.layout().blocks(palette(key.planet()), key.hasPad()), new BlockPos(0, 0, 0));
        return new BasePlan(
                blocks,
                StationZone.solid(blocks),
                StationZone.crops(blocks),
                key.turn().place(key.layout().arrival()));
    }

    static Palette palette(Planet planet) {
        return switch (planet) {
            case MOON -> Palette.MOON;
            case MARS -> Palette.MARS;
            default -> throw new IllegalArgumentException("no side bases on " + planet);
        };
    }

    static Terrain terrain(Planet planet, BaseLayout layout, Turn turn, boolean hasPad) {
        Area ground = Area.circle(RADIUS);
        if (hasPad) {
            BlockPos pad = turn.place(layout.pad());
            ground = ground.and(Area.circle(pad.x(), pad.z(), SmallPad.RADIUS + 1));
        }
        return switch (planet) {
            case MOON -> Terrain.moon(ground, TRANSITION);
            case MARS -> Terrain.mars(ground, TRANSITION);
            default -> throw new IllegalArgumentException("no side bases on " + planet);
        };
    }
}
