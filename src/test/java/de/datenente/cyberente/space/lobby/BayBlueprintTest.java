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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.datenente.cyberente.space.moon.station.BlockPos;
import de.datenente.cyberente.space.moon.station.StationCanvas;
import de.datenente.cyberente.space.moon.station.StationSite.ChunkPos;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.IntStream;
import org.bukkit.Material;
import org.junit.jupiter.api.Test;

class BayBlueprintTest {

    static final Map<BlockPos, String> BAY = BayBlueprint.create();

    /** The lobby with the room, without air. */
    static final Map<BlockPos, String> LOBBY = lobby();

    static Map<BlockPos, String> lobby() {
        Map<BlockPos, String> blocks = new HashMap<>(LobbyBlueprint.create());
        blocks.putAll(BAY);
        blocks.values().removeIf(StationCanvas.AIR::equals);
        return blocks;
    }

    static List<BlockPos> beside(BlockPos pos) {
        return List.of(
                new BlockPos(pos.x() + 1, pos.y(), pos.z()),
                new BlockPos(pos.x() - 1, pos.y(), pos.z()),
                new BlockPos(pos.x(), pos.y(), pos.z() + 1),
                new BlockPos(pos.x(), pos.y(), pos.z() - 1));
    }

    static boolean isStandable(BlockPos feet) {
        return LOBBY.containsKey(new BlockPos(feet.x(), feet.y() - 1, feet.z()))
                && !LOBBY.containsKey(feet)
                && !LOBBY.containsKey(new BlockPos(feet.x(), feet.y() + 1, feet.z()));
    }

    static Set<BlockPos> walkable(BlockPos from) {
        Set<BlockPos> reached = new HashSet<>(Set.of(from));
        Deque<BlockPos> open = new ArrayDeque<>(reached);
        while (!open.isEmpty()) {
            for (BlockPos next : beside(open.remove())) {
                if (isStandable(next) && reached.add(next)) open.add(next);
            }
        }
        return reached;
    }

    static boolean isDoor(BlockPos pos) {
        return pos.z() == BayBlueprint.DOOR_Z
                && pos.x() >= BayBlueprint.DOOR_FROM_X
                && pos.x() <= BayBlueprint.DOOR_TO_X
                && pos.y() >= 1
                && pos.y() <= BayBlueprint.DOOR_HEIGHT;
    }

    static boolean isInside(BlockPos pos) {
        return Math.abs(pos.x() - BayBlueprint.CENTER_X) < BayBlueprint.HALF
                && Math.abs(pos.z() - BayBlueprint.CENTER_Z) < BayBlueprint.HALF
                && pos.y() > 0
                && pos.y() < BayBlueprint.ROOF;
    }

    @Test
    void everyMaterialExists() {
        for (String block : new HashSet<>(BAY.values())) {
            String name = LobbyBlueprintTest.name(block).toUpperCase(Locale.ROOT);
            assertNotNull(Material.getMaterial(name), block);
        }
    }

    @Test
    void nothingInTheRoomIsRed() {
        assertTrue(BAY.values().stream().noneMatch(block -> block.startsWith("red_")));
    }

    /** Air spreads from a capsule in all directions and gets out only through the door. */
    @Test
    void theRoomIsClosedExceptForTheDoor() {
        Predicate<BlockPos> isOpen = pos -> !LOBBY.containsKey(pos) && !isDoor(pos);
        Set<BlockPos> reached = new HashSet<>(Set.of(BayBlueprint.ARRIVALS.getFirst()));
        Deque<BlockPos> open = new ArrayDeque<>(reached);
        while (!open.isEmpty()) {
            BlockPos pos = open.remove();
            assertTrue(isInside(pos), "open at " + pos);
            for (int up : new int[] {-1, 1}) {
                BlockPos next = new BlockPos(pos.x(), pos.y() + up, pos.z());
                if (isOpen.test(next) && reached.add(next)) open.add(next);
            }
            for (BlockPos next : beside(pos)) if (isOpen.test(next) && reached.add(next)) open.add(next);
        }
    }

    @Test
    void theDoorHasNoGapBetweenRoomAndDome() {
        for (int y = 1; y <= BayBlueprint.DOOR_HEIGHT; y++) {
            for (int x : new int[] {BayBlueprint.DOOR_FROM_X - 1, BayBlueprint.DOOR_TO_X + 1}) {
                assertEquals(BayBlueprint.PILLAR, LOBBY.get(new BlockPos(x, y, BayBlueprint.SHELL_Z)), x + "/" + y);
            }
        }
        for (int x = BayBlueprint.DOOR_FROM_X; x <= BayBlueprint.DOOR_TO_X; x++) {
            BlockPos above = new BlockPos(x, BayBlueprint.DOOR_HEIGHT + 1, BayBlueprint.SHELL_Z);
            assertEquals(StationCanvas.WALL, LOBBY.get(above));
        }
    }

    @Test
    void severalPlayersArriveFreeInFrontOfTheirCapsuleAndReachTheSpawn() {
        assertEquals(4, new HashSet<>(BayBlueprint.ARRIVALS).size());
        // LobbyBay loads only the chunk of the first
        assertEquals(
                1, BayBlueprint.ARRIVALS.stream().map(ChunkPos::of).distinct().count());
        Set<BlockPos> reached = walkable(LobbyBlueprint.SPAWN);
        for (BlockPos place : BayBlueprint.ARRIVALS) {
            assertTrue(isInside(place) && isStandable(place), place.toString());
            assertTrue(reached.contains(place), "no way to the spawn from " + place);
            assertTrue(LOBBY.get(new BlockPos(place.x(), 1, place.z() - 2)).startsWith("smooth_quartz_stairs"));
        }
    }

    /** The old ways stay as they are. */
    @Test
    void theWalkwayBesideItAndTheDocksStayFree() {
        Set<BlockPos> reached = walkable(LobbyBlueprint.SPAWN);
        for (LobbyBlueprint.Dock dock : LobbyBlueprint.DOCKS) {
            for (int distance = 0; distance <= LobbyBlueprint.DOCK_DISTANCE; distance++) {
                for (int side = -1; side <= 1; side++) assertTrue(reached.contains(dock.at(distance, side, 1)));
            }
        }
        assertFalse(IntStream.rangeClosed(-1, 1)
                .anyMatch(x -> BAY.keySet().stream().anyMatch(pos -> pos.x() == x)));
    }

    @Test
    void theSignsHangOnAWall() {
        BlockPos name = BayBlueprint.NAME_SIGN;
        assertTrue(LOBBY.get(name).contains("facing=south"));
        assertEquals(StationCanvas.WALL, LOBBY.get(new BlockPos(name.x(), name.y(), name.z() - 1)));
        BlockPos exit = BayBlueprint.EXIT_SIGN;
        assertTrue(LOBBY.get(exit).contains("facing=north"));
        assertEquals(StationCanvas.WALL, LOBBY.get(new BlockPos(exit.x(), exit.y(), exit.z() + 1)));
    }
}
