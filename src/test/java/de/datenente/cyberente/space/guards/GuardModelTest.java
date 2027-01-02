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
package de.datenente.cyberente.space.guards;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.datenente.cyberente.space.guards.GuardModel.Joint;
import de.datenente.cyberente.space.guards.GuardModel.Pose;
import org.bukkit.util.Transformation;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

class GuardModelTest {

    private static final Pose STILL = new Pose(0, 0, 0, 0);

    /** Forward in the models of the pack. */
    private static Vector3f front(Joint joint, Pose pose) {
        Transformation place = GuardModel.SHOOTER.place(joint, pose);
        return place.getLeftRotation().transform(new Vector3f(0, 0, 1));
    }

    private static void assertClose(Vector3f expected, Vector3f actual) {
        assertEquals(0, expected.distance(actual), 0.001, () -> expected + " but " + actual);
    }

    @Test
    void looksWhereTheMobLooks() {
        assertClose(new Vector3f(0, 0, 1), front(Joint.HEAD, STILL));
        // West in the game, and the body still goes south
        Pose aside = new Pose(0, 90, 0, 0);
        assertClose(new Vector3f(-1, 0, 0), front(Joint.ARMS, aside));
        assertClose(new Vector3f(0, 0, 1), front(Joint.BODY, aside));
        assertClose(new Vector3f(0, -1, 0), front(Joint.ARMS, new Pose(0, 0, 90, 0)));
    }

    @Test
    void legsStandBelowTheBody() {
        Vector3f left = GuardModel.STATION.place(Joint.LEFT_LEG, STILL).getTranslation();
        Vector3f turned =
                GuardModel.STATION.place(Joint.LEFT_LEG, new Pose(90, 90, 0, 0)).getTranslation();
        // Who looks south has the left in the east, who looks west in the south
        assertTrue(left.x > 0.2 && Math.abs(left.z) < 0.001, left::toString);
        assertTrue(turned.z > 0.2 && Math.abs(turned.x) < 0.001, turned::toString);
    }

    @Test
    void stopsWithBothLegsDown() {
        assertTrue(new Pose(1, 1, 1, 0).isLike(STILL));
        assertFalse(STILL.isLike(new Pose(0, 0, 0, 1)));
        assertFalse(new Pose(0, 5, 0, 0).isLike(STILL));
    }
}
