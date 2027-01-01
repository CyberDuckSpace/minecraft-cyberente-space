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
import de.datenente.cyberente.space.race.track.Course;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.bukkit.Location;
import org.junit.jupiter.api.Test;

class RaceCornerBlueprintTest {

    private static final Map<BlockPos, String> CORNER = RaceCornerBlueprint.create();

    private static Map<BlockPos, String> lobby() {
        Map<BlockPos, String> blocks = new HashMap<>(LobbyBlueprint.create());
        blocks.putAll(CORNER);
        blocks.values().removeIf(StationCanvas.AIR::equals);
        return blocks;
    }

    /** From the spawn on foot, and nobody can fall off. */
    @Test
    void theCornerIsReachedFromTheSpawnAndHasRails() {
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
        assertTrue(reached.contains(new BlockPos(RaceCornerBlueprint.CENTER, 1, RaceCornerBlueprint.CENTER)));
    }

    /** Only the rail of the ring makes room, so the check for changes by admins says what it should. */
    @Test
    void nothingOfTheLobbyIsReplacedButTheRail() {
        Map<BlockPos, String> before = LobbyBlueprint.create();
        CORNER.forEach((pos, block) -> {
            if (before.containsKey(pos)) {
                assertEquals(LobbyBlueprint.RAIL, before.get(pos));
                assertEquals(StationCanvas.AIR, block);
            }
        });
        assertTrue(CORNER.containsValue(StationCanvas.AIR));
        assertTrue(CORNER.keySet().stream().noneMatch(BayBlueprint.create()::containsKey));
    }

    @Test
    void itLeavesTheDocksFree() {
        for (LobbyBlueprint.Dock dock : LobbyBlueprint.DOCKS) {
            BlockPos center = dock.center();
            assertFalse(CORNER.keySet().stream()
                    .anyMatch(pos ->
                            Math.hypot(pos.x() - center.x(), pos.z() - center.z()) < LobbyBlueprint.DOCK_RADIUS + 5));
        }
    }

    @Test
    void thereIsABoardForEveryCourseInsideTheRail() {
        List<Location> boards = GamesCorner.boards(null);
        assertEquals(Course.values().length, boards.size());
        Location car = GamesCorner.car(null);
        for (Location board : boards) {
            double distance = Math.hypot(board.getX() - car.getX(), board.getZ() - car.getZ());
            assertTrue(distance < RaceCornerBlueprint.RADIUS);
            assertTrue(boards.stream()
                            .filter(other -> Math.hypot(other.getX() - board.getX(), other.getZ() - board.getZ()) < 3)
                            .count()
                    == 1);
        }
    }
}
