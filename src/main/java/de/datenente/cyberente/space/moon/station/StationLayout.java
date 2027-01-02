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

import de.datenente.cyberente.space.moon.station.StationMarker.Entry;
import de.datenente.cyberente.space.moon.station.StationMarker.Version;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;
import org.bukkit.Material;

/**
 * Everything about how a main station is built, relative to its middle and floor. Where people, benches and machines stand is
 * the same in all versions. Pure data without a world.
 *
 * @param solid what belongs to it, see {@link StationZone.Building}
 * @param crops what grows on its fields
 * @param terrain the ground that is levelled for it
 * @param rooms where its rooms are
 * @param signs with the keys of their texts
 * @param lasers that are made to work
 */
record StationLayout(
        Map<BlockPos, String> blocks,
        Map<BlockPos, Material> solid,
        Map<BlockPos, Material> crops,
        Terrain terrain,
        Predicate<BlockPos> rooms,
        Map<BlockPos, String> signs,
        List<LaserTower.Place> lasers) {

    private static final Map<Version, StationLayout> MOON = new ConcurrentHashMap<>();
    private static final Map<Version, StationLayout> MARS = new ConcurrentHashMap<>();

    StationLayout(
            Map<BlockPos, String> blocks,
            Terrain terrain,
            Predicate<BlockPos> rooms,
            Map<BlockPos, String> signs,
            List<LaserTower.Place> lasers) {
        this(blocks, StationZone.solid(blocks), StationZone.crops(blocks), terrain, rooms, signs, lasers);
    }

    /** The moon station. */
    static StationLayout moon(Entry station) {
        return moon(station.version());
    }

    static StationLayout moon(Version version) {
        return MOON.computeIfAbsent(version, ignored -> switch (version) {
            case WITHOUT_STORAGE_ROOM -> smallOnMoon(false);
            case SMALL -> smallOnMoon(true);
            case LARGE -> LargeMoonStation.create();
        });
    }

    /** The station on Mars with its landing pad. */
    static StationLayout mars(Entry station) {
        return mars(station.version());
    }

    static StationLayout mars(Version version) {
        return MARS.computeIfAbsent(version, ignored -> switch (version) {
            case WITHOUT_STORAGE_ROOM -> smallOnMars(false);
            case SMALL -> smallOnMars(true);
            case LARGE -> MarsFortress.create();
        });
    }

    private static StationLayout smallOnMoon(boolean hasStorageRoom) {
        Predicate<BlockPos> rooms = StationRooms::inMoonStation;
        return new StationLayout(
                StationBlueprint.create(hasStorageRoom),
                MoonStation.TERRAIN,
                hasStorageRoom ? rooms.or(StorageRoom.MOON::contains) : rooms,
                Map.of(),
                List.of(LaserTower.PLACE));
    }

    private static StationLayout smallOnMars(boolean hasStorageRoom) {
        Predicate<BlockPos> dome = StationRooms::inMarsStation;
        return new StationLayout(
                PadBlueprint.station(hasStorageRoom).blocks(),
                LandingPads.MARS_TERRAIN,
                hasStorageRoom ? dome.or(StorageRoom.MARS::contains) : dome,
                Map.of(),
                List.of());
    }
}
