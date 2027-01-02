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
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Something that has been added to the lobby since, as block data strings relative to its center like {@link LobbyBlueprint}. No two
 * parts share a place, so each of them can be missing and they can come in any order: where two meet, the second one takes away the
 * rails between them.
 *
 * @param floor the new floor
 * @param rest everything over and below it; air has to be free, except for the rails at the edge of the floor
 * @param signs the keys of the lines on each sign
 */
record LobbyPart(Map<BlockPos, String> floor, Map<BlockPos, String> rest, Map<BlockPos, List<String>> signs) {

    /**
     * @param lobby all blocks that are there already, without air
     * @return only what changes; air takes away a rail or has to be free
     */
    Map<BlockPos, String> onto(Map<BlockPos, String> lobby) {
        Map<BlockPos, String> blocks = new LinkedHashMap<>(LobbyAnnex.join(lobby, this.floor));
        this.rest.forEach((pos, block) -> {
            if (StationCanvas.AIR.equals(block)) blocks.putIfAbsent(pos, block);
            else blocks.put(pos, block);
        });
        return Collections.unmodifiableMap(blocks);
    }

    /** The lobby after a change, without air. */
    static Map<BlockPos, String> changed(Map<BlockPos, String> lobby, Map<BlockPos, String> change) {
        Map<BlockPos, String> blocks = new HashMap<>(lobby);
        blocks.putAll(change);
        blocks.values().removeIf(StationCanvas.AIR::equals);
        return blocks;
    }
}
