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
package de.datenente.cyberente.space.lobby;

import de.datenente.cyberente.space.moon.station.BlockPos;
import de.datenente.cyberente.space.moon.station.StationCanvas;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The corner for the races as block data strings, relative to the center of the lobby like {@link LobbyBlueprint}: a round
 * platform outside the ring in the south-east, between two docks. The rail of the ring has a gap towards it.
 */
final class RaceCornerBlueprint {

    /** The middle, the same for x and z: there stands the car. */
    static final int CENTER = 30;

    static final int RADIUS = 6;

    /** Half the width of the way from the ring. */
    private static final int WAY = 2;

    /** Around the car the floor is checkered. */
    private static final int PAD = 2;

    private static final String FLOOR = "smooth_quartz";
    private static final String LIGHT = "white_concrete";
    private static final String DARK = "black_concrete";

    private static final Set<BlockPos> SIDES =
            Set.of(new BlockPos(1, 0, 0), new BlockPos(-1, 0, 0), new BlockPos(0, 0, 1), new BlockPos(0, 0, -1));

    private RaceCornerBlueprint() {}

    /** Only what the lobby does not have already; air takes away the rail of the ring. */
    static Map<BlockPos, String> create() {
        Map<BlockPos, String> lobby = LobbyBlueprint.create();
        Map<BlockPos, String> blocks = new LinkedHashMap<>();
        for (int x = CENTER - RADIUS - WAY; x <= CENTER + RADIUS; x++) {
            for (int z = CENTER - RADIUS - WAY; z <= CENTER + RADIUS; z++) {
                BlockPos floor = new BlockPos(x, 0, z);
                if (isFloor(x, z) && !lobby.containsKey(floor)) blocks.put(floor, floor(x, z));
            }
        }
        Set<BlockPos> all = new HashSet<>(blocks.keySet());
        lobby.keySet().stream().filter(pos -> pos.y() == 0).forEach(all::add);
        for (BlockPos floor : List.copyOf(blocks.keySet())) {
            if (isEdge(floor, all)) blocks.put(floor.up(1), LobbyBlueprint.RAIL);
            for (BlockPos side : SIDES) {
                BlockPos beside = floor.plus(side);
                boolean hasRail = LobbyBlueprint.RAIL.equals(lobby.get(beside.up(1)));
                if (hasRail && !isEdge(beside, all)) blocks.put(beside.up(1), StationCanvas.AIR);
            }
        }
        return Collections.unmodifiableMap(blocks);
    }

    private static boolean isFloor(int x, int z) {
        int dx = x - CENTER;
        int dz = z - CENTER;
        boolean isWay = Math.abs(x - z) <= WAY && dx + dz <= 0;
        return isWay || dx * dx + dz * dz <= RADIUS * RADIUS;
    }

    private static String floor(int x, int z) {
        boolean isPad = Math.abs(x - CENTER) <= PAD && Math.abs(z - CENTER) <= PAD;
        if (!isPad) return StationCanvas.withLamps(x, z, FLOOR);
        return Math.floorMod(x + z, 2) == 0 ? LIGHT : DARK;
    }

    private static boolean isEdge(BlockPos floor, Set<BlockPos> all) {
        return SIDES.stream().anyMatch(side -> !all.contains(floor.plus(side)));
    }
}
