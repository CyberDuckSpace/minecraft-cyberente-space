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
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import org.bukkit.Material;
import org.junit.jupiter.api.Test;

class RevivalMachineBlueprintTest {

    private static final Map<BlockPos, String> MACHINES = RevivalMachineBlueprint.create();

    private static Map<BlockPos, String> lobby() {
        Map<BlockPos, String> lobby = new HashMap<>(RevivalMachineBlueprint.before());
        lobby.putAll(MACHINES);
        lobby.values().removeIf(StationCanvas.AIR::equals);
        return lobby;
    }

    @Test
    void everyMaterialExists() {
        for (String block : MACHINES.values()) {
            assertNotNull(Material.getMaterial(LobbyBlueprintTest.name(block).toUpperCase(Locale.ROOT)), block);
        }
    }

    @Test
    void onlyTheWayToTheRoomIsOpen() {
        Map<BlockPos, String> lobby = lobby();
        assertEquals(4, RevivalMachineBlueprint.CHAMBERS.size());
        for (BlockPos chamber : RevivalMachineBlueprint.CHAMBERS) {
            assertTrue(lobby.containsKey(chamber.up(-1)) && lobby.containsKey(chamber.up(2)), "floor and roof");
            for (int up = 0; up < RevivalMachineBlueprint.HEIGHT; up++) {
                BlockPos part = chamber.up(up);
                assertFalse(lobby.containsKey(part), "no room at " + part);
                for (BlockPos beside : BayBlueprintTest.beside(part)) {
                    assertEquals(beside.z() <= chamber.z(), lobby.containsKey(beside), beside.toString());
                }
            }
        }
    }

    /** One block down, where players stood before. */
    @Test
    void whoeverFallsOutLandsOnTheFloor() {
        Map<BlockPos, String> lobby = lobby();
        for (BlockPos place : BayBlueprint.ARRIVALS) {
            for (int z = place.z() - 1; z <= place.z(); z++) {
                assertTrue(lobby.containsKey(new BlockPos(place.x(), 0, z)));
                assertFalse(lobby.containsKey(new BlockPos(place.x(), 1, z)));
            }
        }
    }

    @Test
    void itStaysInTheRoom() {
        assertTrue(MACHINES.keySet().stream().allMatch(BayBlueprintTest::isInside));
    }
}
