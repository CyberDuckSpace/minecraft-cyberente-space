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
package de.datenente.cyberente.space.tutorial;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import org.bukkit.Location;
import org.bukkit.util.Vector;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

class CameraPathTest {

    private static Stream<TutorialStop> flights() {
        return Arrays.stream(TutorialStop.values()).filter(stop -> stop.flight().isPresent());
    }

    /** Where the player stands afterwards, with the same look. */
    @ParameterizedTest
    @MethodSource("flights")
    void aFlightEndsInTheEyesOfThePlayer(TutorialStop stop) {
        Location end = stop.flight().orElseThrow().at(null, 1);
        Location guest = stop.spot().guest(null);
        assertEquals(0, end.toVector().distance(stop.spot().eyes()), 0.001);
        assertEquals(guest.getYaw(), end.getYaw(), 0.1);
        assertEquals(guest.getPitch(), end.getPitch(), 0.1);
    }

    /** Otherwise it would feel like a jump. */
    @ParameterizedTest
    @MethodSource("flights")
    void itIsSmooth(TutorialStop stop) {
        CameraPath path = stop.flight().orElseThrow();
        Location before = path.at(null, 0);
        for (int tick = 2; tick <= path.ticks(); tick += 2) {
            Location now = path.at(null, (double) tick / path.ticks());
            assertTrue(now.toVector().distance(before.toVector()) < 4, stop + " jumps at " + tick);
            double angle = Math.toDegrees(now.getDirection().angle(before.getDirection()));
            assertTrue(angle < 6, stop + " turns by " + angle + " at " + tick);
            before = now;
        }
    }

    /** Further out players are pushed back. */
    @ParameterizedTest
    @MethodSource("flights")
    void itStaysAroundTheStation(TutorialStop stop) {
        CameraPath path = stop.flight().orElseThrow();
        for (double part = 0; part <= 1; part += 0.01) {
            Location now = path.at(null, part);
            assertTrue(Math.hypot(now.getX(), now.getZ()) < 95);
            assertTrue(now.getY() > 101 && now.getY() < 150);
        }
    }

    @Test
    void itGoesThroughEveryFrame() {
        Vector view = new Vector(0, 0, 10);
        CameraPath path = new CameraPath(
                List.of(
                        CameraPath.Frame.of(0, 0, 0, view),
                        CameraPath.Frame.of(5, 3, 0, view),
                        CameraPath.Frame.of(10, 0, 0, view)),
                40);
        assertEquals(0, path.at(null, 0).toVector().distance(new Vector(0, 0, 0)), 0.001);
        assertEquals(0, path.at(null, 0.5).toVector().distance(new Vector(5, 3, 0)), 0.001);
        assertEquals(0, path.at(null, 1).toVector().distance(new Vector(10, 0, 0)), 0.001);
    }

    @Test
    void allFlightsTogetherAreShort() {
        int ticks = flights()
                .map(TutorialStop::flight)
                .flatMap(Optional::stream)
                .mapToInt(CameraPath::ticks)
                .sum();
        assertTrue(ticks <= 30 * 20);
    }
}
