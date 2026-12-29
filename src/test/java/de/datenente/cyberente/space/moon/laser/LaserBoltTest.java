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
package de.datenente.cyberente.space.moon.laser;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

class LaserBoltTest {

    private static final float WIDTH = 0.1f;

    /** Of the middle line, from the start of the way. */
    private static Vector3f point(Transformation bolt, float along) {
        Vector3f point = new Vector3f(0.5f, along, 0.5f).mul(bolt.getScale());
        return bolt.getLeftRotation().transform(point).add(bolt.getTranslation());
    }

    private static void assertNear(Vector expected, Vector3f point) {
        assertEquals(0, expected.distance(Vector.fromJOML(point)), 0.001, expected + " and " + point);
    }

    @Test
    void itFliesFromTheMuzzleToTheTarget() {
        for (Vector way : new Vector[] {new Vector(20, 3, -7), new Vector(0, -12, 0), new Vector(0, 9, 0)}) {
            assertNear(new Vector(), point(LaserBolt.at(way, WIDTH, 1.5f, 0), 0));
            assertNear(way, point(LaserBolt.at(way, WIDTH, 1.5f, 1), 1));
            Vector tail = way.clone().multiply(1 - 1.5 / way.length());
            assertNear(tail, point(LaserBolt.at(way, WIDTH, 1.5f, 1), 0));
        }
    }

    /** It must not look out behind the target. */
    @Test
    void closeToTheTargetItIsShorter() {
        Vector way = new Vector(0, 0, 0.6);
        assertNear(way, point(LaserBolt.at(way, WIDTH, 1.5f, 0), 1));
        assertNear(new Vector(), point(LaserBolt.at(way, WIDTH, 1.5f, 1), 0));
    }

    @Test
    void evenFarTargetsAreReachedSoon() {
        assertEquals(1, LaserBolt.ticks(0.5));
        assertEquals(4, LaserBolt.ticks(32));
        assertTrue(LaserBolt.ticks(128) <= 16);
    }
}
