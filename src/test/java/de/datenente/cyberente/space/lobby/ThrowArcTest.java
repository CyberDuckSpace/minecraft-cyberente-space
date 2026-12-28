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

import java.util.List;
import org.bukkit.util.Vector;
import org.junit.jupiter.api.Test;

class ThrowArcTest {

    private static final double HOP = 0.25;

    @Test
    void theSpeedReachesTheHeightAlsoOnTheMoon() {
        for (double gravity : new double[] {0.08, 0.013}) {
            ThrowArc arc = new ThrowArc(gravity);
            for (double height : new double[] {1, 5, 29, 40}) {
                List<Vector> rise = arc.rise(new Vector(3, 76, 4), arc.speedFor(height));
                assertEquals(76 + height, rise.getLast().getY(), 1e-3);
            }
        }
    }

    @Test
    void theArcLandsOnTheTarget() {
        ThrowArc arc = new ThrowArc(0.08);
        Vector from = new Vector(40.2, 106, 3.7);
        for (Vector target : List.of(new Vector(32.5, 101, 0.5), new Vector(40.2, 101, 3.7), new Vector(60, 104, -8))) {
            Vector velocity = arc.toward(from, target, HOP);
            assertEquals(0, arc.path(from, velocity, target.getY()).getLast().distance(target), 1e-6);
        }
    }

    /** The reason for a throw in two parts. */
    @Test
    void mostOfTheWayToTheSideIsDoneEarly() {
        ThrowArc arc = new ThrowArc(0.08);
        Vector from = new Vector(0, 76, 0);
        List<Vector> path = arc.path(from, arc.toward(from, new Vector(10, 101, 0), arc.speedFor(29)), 101);
        Vector beside =
                path.stream().filter(place -> place.getX() > 5).findFirst().orElseThrow();
        assertTrue(beside.getY() < 100, "still below the floor: " + beside);
    }
}
