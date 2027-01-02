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
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.datenente.cyberente.space.moon.station.BlockPos;
import de.datenente.cyberente.space.moon.station.StationCanvas;
import java.util.List;
import java.util.Map;
import org.bukkit.Location;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class TutorialSpotTest {

    /** A lobby with all its parts. */
    private static final Map<BlockPos, String> LOBBY = LobbyExpansion.lobby(key -> true);

    private static boolean isFree(BlockPos feet) {
        return isAir(feet) && isAir(new BlockPos(feet.x(), feet.y() + 1, feet.z()));
    }

    private static boolean isAir(BlockPos pos) {
        return LOBBY.getOrDefault(pos, StationCanvas.AIR).equals(StationCanvas.AIR);
    }

    private static BlockPos block(Location place) {
        return new BlockPos(place.getBlockX(), place.getBlockY() - LobbyGenerator.FLOOR_Y, place.getBlockZ());
    }

    private static boolean hasFloor(BlockPos feet) {
        return !isAir(new BlockPos(feet.x(), feet.y() - 1, feet.z()));
    }

    private static double distance(Location one, Location other) {
        return one.toVector().distance(other.toVector());
    }

    @ParameterizedTest
    @EnumSource
    void bothHaveRoomAndSeeEachOther(TutorialSpot spot) {
        Location guide = spot.guide(null);
        Location guest = spot.guest(null);
        for (Location place : List.of(guide, guest)) {
            assertTrue(isFree(block(place)), spot + " is not free at " + block(place));
            assertTrue(hasFloor(block(place)), spot + " has no floor at " + block(place));
        }
        double distance = distance(guide, guest);
        assertTrue(distance > 1.5 && distance < 5, spot + " is " + distance + " away");
        // He turns to his guest
        double dot = guide.getDirection()
                .setY(0)
                .normalize()
                .dot(guest.toVector().subtract(guide.toVector()).normalize());
        assertTrue(dot > 0.99, spot + " looks away");
    }

    @Test
    void orionIsWhereHeStandsAnyway() {
        Location guide = TutorialSpot.ORION.guide(null);
        Location leader = LobbyGenerator.leaderPlace(null);
        assertEquals(0, distance(guide, leader), 0.01);
    }

    @Test
    void theCarsHaveRoomBesideEachOther() {
        List<Location> lots = TutorialSpot.carLots(null);
        for (Location lot : lots) {
            BlockPos middle = block(lot);
            for (int x = -1; x <= 1; x++) {
                for (int z = -2; z <= 2; z++) {
                    BlockPos pos = new BlockPos(middle.x() + x, middle.y(), middle.z() + z);
                    assertTrue(isFree(pos), "a car does not fit at " + pos);
                }
            }
        }
        assertTrue(distance(lots.get(0), lots.get(1)) >= 3);
    }
}
