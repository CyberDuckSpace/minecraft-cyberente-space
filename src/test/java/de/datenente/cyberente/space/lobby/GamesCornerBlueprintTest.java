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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.datenente.cyberente.space.moon.station.BlockPos;
import de.datenente.cyberente.space.moon.station.StationCanvas;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class GamesCornerBlueprintTest {

    private static final Map<BlockPos, String> CORNER = GamesCornerBlueprint.create();

    private static Map<BlockPos, String> lobby() {
        Map<BlockPos, String> blocks = new HashMap<>(GamesCornerBlueprint.before());
        blocks.putAll(CORNER);
        blocks.values().removeIf(StationCanvas.AIR::equals);
        return blocks;
    }

    /** From the spawn on foot, and nobody can fall off. */
    @Test
    void everyHostIsReachedFromTheSpawnAndThereAreRails() {
        Map<BlockPos, String> lobby = lobby();
        Set<BlockPos> reached = new HashSet<>(Set.of(LobbyBlueprint.SPAWN));
        Deque<BlockPos> open = new ArrayDeque<>(reached);
        while (!open.isEmpty()) {
            for (BlockPos next : BayBlueprintTest.beside(open.remove())) {
                if (lobby.containsKey(next) || !reached.add(next)) continue;
                assertTrue(lobby.containsKey(next.up(-1)), "a way over the edge at " + next);
                open.add(next);
            }
        }
        assertTrue(reached.containsAll(GamesCornerBlueprint.HOSTS));
        assertTrue(reached.contains(new BlockPos(RaceCornerBlueprint.CENTER, 1, RaceCornerBlueprint.CENTER)));
    }

    @Test
    void theHostsHaveRoomAroundThem() {
        Map<BlockPos, String> lobby = lobby();
        for (BlockPos host : GamesCornerBlueprint.HOSTS) {
            for (int x = -1; x <= 1; x++) {
                for (int z = -1; z <= 1; z++) {
                    BlockPos near = new BlockPos(host.x() + x, host.y(), host.z() + z);
                    assertFalse(lobby.containsKey(near) || lobby.containsKey(near.up(1)), near.toString());
                    assertTrue(lobby.containsKey(near.up(-1)), near.toString());
                }
            }
        }
    }

    /** Nobody sees the sign otherwise: the marker hides it from five blocks away. */
    @Test
    void theMarkersHaveRoomAndHideNoSign() {
        Map<BlockPos, String> lobby = lobby();
        for (BlockPos host : GamesCornerBlueprint.HOSTS) {
            assertFalse(lobby.containsKey(host.up(2)), host.toString());
        }
        BlockPos sign = GamesCornerBlueprint.SIGN;
        assertTrue(sign.y() > GamesCornerBlueprint.HOSTS.getFirst().y() + 3);
        assertTrue(lobby.containsKey(new BlockPos(sign.x(), sign.y(), GamesCornerBlueprint.WALL_Z)), "it falls off");
    }

    /** Only rails make room, so the check for changes by admins says what it should. */
    @Test
    void nothingOfTheLobbyIsReplacedButTheRails() {
        Map<BlockPos, String> before = GamesCornerBlueprint.before();
        CORNER.forEach((pos, block) -> {
            if (before.containsKey(pos)) {
                assertEquals(LobbyBlueprint.RAIL, before.get(pos));
                assertEquals(StationCanvas.AIR, block);
            }
        });
        assertTrue(CORNER.keySet().stream().noneMatch(BayBlueprint.create()::containsKey));
    }

    @Test
    void itLeavesTheDocksFree() {
        for (LobbyBlueprint.Dock dock : LobbyBlueprint.DOCKS) {
            BlockPos center = dock.center();
            assertTrue(CORNER.keySet().stream()
                    .allMatch(pos ->
                            Math.hypot(pos.x() - center.x(), pos.z() - center.z()) > LobbyBlueprint.DOCK_RADIUS));
        }
    }
}
