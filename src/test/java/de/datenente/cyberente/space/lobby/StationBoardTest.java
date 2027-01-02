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

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

import de.datenente.cyberente.space.moon.station.BlockPos;
import de.datenente.cyberente.space.moon.station.StationCanvas;
import java.util.Map;
import org.bukkit.Location;
import org.bukkit.World;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class StationBoardTest {

    private static final Map<BlockPos, String> LOBBY = LobbyExpansion.lobby(key -> true);

    private static boolean isFree(Location place, int up) {
        String block = LOBBY.get(
                new BlockPos(place.getBlockX(), place.getBlockY() - LobbyGenerator.FLOOR_Y + up, place.getBlockZ()));
        return block == null || block.equals(StationCanvas.AIR);
    }

    /** Players have to reach it, and nothing may stick out of it. */
    @ParameterizedTest
    @EnumSource
    void standsFreeOnTheFloor(StationBoard.Place board) {
        Location middle = board.in(mock(World.class));
        Location front = middle.clone().add(middle.getDirection());
        for (int aside = -2; aside <= 2; aside++) {
            Location part = middle.clone()
                    .add(middle.getDirection().rotateAroundY(Math.PI / 2).multiply(aside));
            for (int up = 0; up < 3; up++) assertTrue(isFree(part, up), board + " at " + aside + "/" + up);
            assertFalse(isFree(part, -1), "nothing below " + board + " at " + aside);
        }
        assertTrue(isFree(front, 0) && isFree(front, 1), "nobody can stand in front of " + board);
        assertFalse(isFree(front, -1), "no floor in front of " + board);
    }
}
