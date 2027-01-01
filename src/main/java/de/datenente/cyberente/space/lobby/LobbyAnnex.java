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

/** Joins more floor to the lobby: a rail where somebody could fall off, and none between the old and the new part. */
final class LobbyAnnex {

    private static final List<BlockPos> SIDES =
            List.of(new BlockPos(1, 0, 0), new BlockPos(-1, 0, 0), new BlockPos(0, 0, 1), new BlockPos(0, 0, -1));

    private LobbyAnnex() {}

    /**
     * @param lobby all blocks that are there already, relative to its center
     * @param floor the new floor; what the lobby has already stays as it is
     * @return only what changes; air takes away a rail
     */
    static Map<BlockPos, String> join(Map<BlockPos, String> lobby, Map<BlockPos, String> floor) {
        Map<BlockPos, String> blocks = new LinkedHashMap<>(floor);
        blocks.keySet().removeIf(lobby::containsKey);
        Set<BlockPos> all = new HashSet<>(blocks.keySet());
        lobby.keySet().stream().filter(pos -> pos.y() == 0).forEach(all::add);
        for (BlockPos pos : List.copyOf(blocks.keySet())) {
            if (isEdge(pos, all)) blocks.put(pos.up(1), LobbyBlueprint.RAIL);
            for (BlockPos side : SIDES) {
                BlockPos beside = pos.plus(side);
                boolean hasRail = LobbyBlueprint.RAIL.equals(lobby.get(beside.up(1)));
                if (hasRail && !isEdge(beside, all)) blocks.put(beside.up(1), StationCanvas.AIR);
            }
        }
        return Collections.unmodifiableMap(blocks);
    }

    private static boolean isEdge(BlockPos floor, Set<BlockPos> all) {
        return SIDES.stream().anyMatch(side -> !all.contains(floor.plus(side)));
    }
}
