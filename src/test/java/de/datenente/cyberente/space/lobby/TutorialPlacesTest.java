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
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.bukkit.util.Vector;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class TutorialPlacesTest {

    private static final double EYES = 1.62;
    private static final double STEP = 0.1;

    /** A lobby with all its parts. */
    private static final Map<BlockPos, String> LOBBY = LobbyExpansion.lobby(key -> true);

    private static boolean isAir(BlockPos pos) {
        return LOBBY.getOrDefault(pos, StationCanvas.AIR).equals(StationCanvas.AIR);
    }

    private static Vector eyes(TutorialSpot spot) {
        return spot.guest(null).toVector().add(new Vector(0, EYES - LobbyGenerator.FLOOR_Y, 0));
    }

    @ParameterizedTest
    @EnumSource
    void nothingIsThere(TutorialPlaces places) {
        places.blocks().forEach(pos -> assertTrue(isAir(pos), places + " is not free at " + pos));
    }

    @ParameterizedTest
    @EnumSource(names = {"CRYSTAL", "HIDEOUTS", "PLANTS"})
    void standsOnTheFloor(TutorialPlaces places) {
        places.blocks()
                .forEach(pos -> assertFalse(
                        isAir(new BlockPos(pos.x(), pos.y() - 1, pos.z())), places + " hangs in the air at " + pos));
    }

    /** Nobody stands in a flower, and a duck does not sit on a guide. */
    @Test
    void nobodyStandsThere() {
        Set<BlockPos> taken = Stream.of(TutorialSpot.values())
                .flatMap(spot -> Stream.of(spot.guide(null), spot.guest(null)))
                .map(at -> new BlockPos(at.getBlockX(), at.getBlockY() - LobbyGenerator.FLOOR_Y, at.getBlockZ()))
                .collect(Collectors.toSet());
        for (TutorialPlaces places : TutorialPlaces.values()) {
            places.blocks().forEach(pos -> assertFalse(taken.contains(pos), places + " is in the way at " + pos));
        }
    }

    /** He shoots from where he is brought to. */
    @Test
    void allTargetsAreInSight() {
        Vector eyes = eyes(TutorialSpot.MARS_MODEL);
        TutorialPlaces.TARGETS.blocks().forEach(pos -> {
            Vector way = new Vector(pos.x() + 0.5, pos.y() + 0.5, pos.z() + 0.5).subtract(eyes);
            double length = way.length();
            way.normalize();
            for (double at = 0; at < length; at += STEP) {
                Vector there = eyes.clone().add(way.clone().multiply(at));
                BlockPos block = new BlockPos(there.getBlockX(), there.getBlockY(), there.getBlockZ());
                assertTrue(isAir(block), block + " is in front of " + pos);
            }
        });
    }

    @Test
    void theCrystalIsWithinReach() {
        BlockPos crystal = TutorialPlaces.CRYSTAL.blocks().findFirst().orElseThrow();
        Vector middle = new Vector(crystal.x() + 0.5, crystal.y() + 0.5, crystal.z() + 0.5);
        assertEquals(0, Math.max(0, middle.distance(eyes(TutorialSpot.MOON_MODEL)) - 4));
    }
}
