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
import org.bukkit.Location;
import org.bukkit.util.Vector;
import org.junit.jupiter.api.Test;

class LobbyBoundsTest {

    static Location place(double x, double y, double z) {
        return new Location(null, x, y, z);
    }

    @Test
    void theStationAndAShipAboveEachDockAreInside() {
        for (BlockPos pos : LobbyBlueprint.create().keySet()) {
            assertTrue(LobbyBounds.contains(place(pos.x(), LobbyGenerator.FLOOR_Y + pos.y(), pos.z())), pos.toString());
        }
        for (LobbyBlueprint.Dock dock : LobbyBlueprint.DOCKS) {
            BlockPos center = dock.center();
            assertTrue(LobbyBounds.contains(place(center.x(), LobbyGenerator.FLOOR_Y + 40, center.z())));
        }
    }

    /** Ships come from outside, and the outer docks are 75 blocks away. */
    @Test
    void thereIsRoomAroundTheOuterRing() {
        assertEquals(95, LobbyBounds.RADIUS);
        assertTrue(LobbyBounds.contains(place(67, 110, 67)));
    }

    @Test
    void theWayBackLeadsInsideFromEverySide() {
        for (Location out : new Location[] {
            place(LobbyBounds.RADIUS + 1, 110, 0),
            place(-70, 110, -70),
            place(0, LobbyBounds.TOP + 1, 0),
            place(3, LobbyBounds.BOTTOM - 1, 3),
            place(90, LobbyBounds.TOP + 9, 90)
        }) {
            assertFalse(LobbyBounds.contains(out), out.toString());
            Vector back = LobbyBounds.back(out);
            assertEquals(1, back.length(), 1e-9);
            assertTrue(LobbyBounds.contains(out.clone().add(back.multiply(60))), out.toString());
        }
        assertEquals(new Vector(), LobbyBounds.back(place(10, 110, 10)));
    }
}
