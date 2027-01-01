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

import de.datenente.cyberente.space.lobby.LobbyBlueprint.Dock;
import de.datenente.cyberente.space.moon.station.BlockPos;
import de.datenente.cyberente.space.moon.station.StationCanvas;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.bukkit.Material;
import org.junit.jupiter.api.Test;

class LobbyBlueprintTest {

    static final Map<BlockPos, String> LOBBY = LobbyBlueprint.create();

    static String name(String block) {
        int properties = block.indexOf('[');
        return properties < 0 ? block : block.substring(0, properties);
    }

    static boolean isFree(int x, int y, int z) {
        return !LOBBY.containsKey(new BlockPos(x, y, z));
    }

    /** A player can stand there: a floor block below, two free blocks above it. */
    static boolean isStandable(BlockPos feet) {
        return LOBBY.containsKey(new BlockPos(feet.x(), feet.y() - 1, feet.z()))
                && isFree(feet.x(), feet.y(), feet.z())
                && isFree(feet.x(), feet.y() + 1, feet.z());
    }

    /** Where a player gets on foot from the spawn, without jumping. */
    static Set<BlockPos> walkable() {
        Set<BlockPos> reached = new HashSet<>(Set.of(LobbyBlueprint.SPAWN));
        Deque<BlockPos> open = new ArrayDeque<>(reached);
        while (!open.isEmpty()) {
            BlockPos pos = open.remove();
            for (BlockPos next : List.of(
                    new BlockPos(pos.x() + 1, pos.y(), pos.z()),
                    new BlockPos(pos.x() - 1, pos.y(), pos.z()),
                    new BlockPos(pos.x(), pos.y(), pos.z() + 1),
                    new BlockPos(pos.x(), pos.y(), pos.z() - 1))) {
                if (isStandable(next) && reached.add(next)) open.add(next);
            }
        }
        return reached;
    }

    @Test
    void theSpawnStandsOnTheLitFloorOfTheHub() {
        BlockPos spawn = LobbyBlueprint.SPAWN;
        assertEquals(StationCanvas.LAMP, LOBBY.get(new BlockPos(spawn.x(), spawn.y() - 1, spawn.z())));
        assertTrue(isStandable(spawn));
    }

    /** Reached on foot, beside the way from the spawn to the docks. */
    @Test
    void theMissionLeaderIsNotInTheWay() {
        BlockPos leader = LobbyBlueprint.LEADER;
        assertTrue(walkable().contains(leader));
        assertTrue(Math.abs(leader.x()) > LobbyBlueprint.WALK_HALF_WIDTH);
        assertTrue(Math.abs(leader.z()) > LobbyBlueprint.WALK_HALF_WIDTH);
    }

    @Test
    void theShopkeeperStandsInTheHubBesideTheWalkways() {
        List<BlockPos> places = new ArrayList<>(LobbyBlueprint.FLAG_SHOP);
        places.addAll(List.of(LobbyBlueprint.SHOP, LobbyBlueprint.BUYER));
        for (BlockPos shop : places) {
            assertTrue(walkable().contains(shop));
            assertTrue(Math.hypot(shop.x(), shop.z()) < LobbyBlueprint.HUB_RADIUS - 3, "in the shell");
            assertTrue(Math.min(Math.abs(shop.x()), Math.abs(shop.z())) > LobbyBlueprint.WALK_HALF_WIDTH);
            assertFalse(LOBBY.containsKey(shop.up(2)), "no room for the marker");
        }
        double apart = Math.hypot(
                LobbyBlueprint.SHOP.x() - LobbyBlueprint.BUYER.x(), LobbyBlueprint.SHOP.z() - LobbyBlueprint.BUYER.z());
        assertTrue(apart >= 2 && apart < 4, "next to each other: " + apart);
    }

    @Test
    void theBlueprintIsAlwaysTheSame() {
        assertEquals(LOBBY, LobbyBlueprint.create());
        assertEquals(
                new ArrayList<>(LOBBY.keySet()),
                new ArrayList<>(LobbyBlueprint.create().keySet()));
    }

    @Test
    void everythingIsInsideTheRadius() {
        int radius = LobbyBlueprint.RADIUS * LobbyBlueprint.RADIUS;
        for (BlockPos pos : LOBBY.keySet()) {
            assertTrue(pos.x() * pos.x() + pos.z() * pos.z() <= radius, pos.toString());
            assertTrue(pos.y() >= LobbyBlueprint.BOTTOM && pos.y() <= LobbyBlueprint.TOP, pos.toString());
        }
        assertTrue(LOBBY.containsKey(new BlockPos(0, LobbyBlueprint.TOP, 0)));
        assertTrue(LOBBY.containsKey(new BlockPos(0, LobbyBlueprint.BOTTOM, 0)));
    }

    @Test
    void everyMaterialExistsAndAirIsLeftOut() {
        for (String block : new HashSet<>(LOBBY.values())) {
            assertNotNull(Material.getMaterial(name(block).toUpperCase(Locale.ROOT)), block);
            assertFalse(block.equals(StationCanvas.AIR));
        }
    }

    @Test
    void theFloorOfTheHubHasNoHoles() {
        int radius = LobbyBlueprint.HUB_RADIUS * LobbyBlueprint.HUB_RADIUS;
        for (int x = -LobbyBlueprint.HUB_RADIUS; x <= LobbyBlueprint.HUB_RADIUS; x++) {
            for (int z = -LobbyBlueprint.HUB_RADIUS; z <= LobbyBlueprint.HUB_RADIUS; z++) {
                if (x * x + z * z <= radius) assertFalse(isFree(x, 0, z), x + "/" + z);
            }
        }
    }

    @Test
    void everyDockIsReachedOnFootFromTheSpawn() {
        Set<BlockPos> reached = walkable();
        for (Dock dock : LobbyBlueprint.DOCKS) {
            BlockPos center = dock.center();
            assertEquals(StationCanvas.LAMP, LOBBY.get(center), dock.toString());
            assertTrue(reached.contains(new BlockPos(center.x(), 1, center.z())), dock.toString());
        }
        // The ring joins the docks
        int ring = LobbyBlueprint.RING_RADIUS * 5 / 7;
        assertTrue(reached.contains(new BlockPos(ring, 1, ring)));
        for (Dock dock : LobbyBlueprint.DOCKS) {
            int between = (LobbyBlueprint.HUB_RADIUS + LobbyBlueprint.RING_RADIUS) / 2;
            assertEquals(LobbyBlueprint.RAIL, LOBBY.get(dock.at(between, LobbyBlueprint.WALK_HALF_WIDTH, 1)));
            assertEquals(LobbyBlueprint.RAIL, LOBBY.get(dock.at(between, -LobbyBlueprint.WALK_HALF_WIDTH, 1)));
        }
    }

    /** Nobody walks off: beside a free place is floor, and a corner without floor is closed by rails or the dome. */
    @Test
    void railsCloseEveryEdge() {
        for (BlockPos pos : walkable()) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (!isFree(pos.x() + dx, 0, pos.z() + dz)) continue;
                    String place = pos + " " + dx + "/" + dz;
                    assertTrue(dx != 0 && dz != 0, place);
                    assertFalse(isFree(pos.x() + dx, 1, pos.z()), place);
                    assertFalse(isFree(pos.x(), 1, pos.z() + dz), place);
                }
            }
        }
    }

    /** Ships stop some blocks above a dock. */
    @Test
    void aboveTheDocksIsNothing() {
        int radius = LobbyBlueprint.DOCK_RADIUS;
        for (Dock dock : LobbyBlueprint.DOCKS) {
            for (int along = -radius; along <= radius; along++) {
                for (int side = -radius; side <= radius; side++) {
                    for (int y = 1; y <= 12; y++) {
                        String block = LOBBY.get(dock.at(LobbyBlueprint.DOCK_DISTANCE + along, side, y));
                        boolean rail = y == 1 && LobbyBlueprint.RAIL.equals(block);
                        assertTrue(block == null || rail, dock + " " + along + "/" + y + "/" + side + " " + block);
                    }
                }
            }
        }
    }

    @Test
    void theDomeIsOpenOnlyAtTheFourDoors() {
        Set<BlockPos> doors = new HashSet<>();
        for (Dock dock : LobbyBlueprint.DOCKS) {
            for (int side = -1; side <= 1; side++) doors.add(dock.at(LobbyBlueprint.HUB_RADIUS - 1, side, 1));
        }
        int outer = LobbyBlueprint.HUB_RADIUS * LobbyBlueprint.HUB_RADIUS;
        int inner = (LobbyBlueprint.HUB_RADIUS - 1) * (LobbyBlueprint.HUB_RADIUS - 1);
        for (int x = -LobbyBlueprint.HUB_RADIUS; x <= LobbyBlueprint.HUB_RADIUS; x++) {
            for (int z = -LobbyBlueprint.HUB_RADIUS; z <= LobbyBlueprint.HUB_RADIUS; z++) {
                int round = x * x + z * z + 1;
                if (round <= inner || round > outer) continue;
                BlockPos pos = new BlockPos(x, 1, z);
                assertEquals(doors.contains(pos), !LOBBY.containsKey(pos), pos.toString());
            }
        }
    }
}
