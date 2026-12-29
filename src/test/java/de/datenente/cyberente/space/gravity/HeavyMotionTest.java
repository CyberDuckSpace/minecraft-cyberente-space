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
package de.datenente.cyberente.space.gravity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.function.Predicate;
import org.bukkit.util.Vector;
import org.junit.jupiter.api.Test;

class HeavyMotionTest {

    private static final double SPEED = 0.5;

    private static Vector go(Vector from, Vector target, int ticks, Predicate<Vector> isFree) {
        Vector place = from;
        for (int tick = 0; tick < ticks; tick++) {
            Vector next = HeavyMotion.towards(place, target, SPEED, isFree);
            assertTrue(next.distance(place) <= SPEED + 1.0E-9, "too fast");
            assertTrue(next == place || isFree.test(next), "inside of something: " + next);
            place = next;
        }
        return place;
    }

    @Test
    void itTakesItsTimeAndArrives() {
        Vector target = new Vector(3, 1, -2);
        assertTrue(go(new Vector(), target, 4, place -> true).distance(target) > 1);
        assertEquals(0, go(new Vector(), target, 20, place -> true).distance(target), 1.0E-6);
    }

    @Test
    void itStaysInFrontOfAWallAndSlidesAlong() {
        // Higher than anything can climb: a whole block above it is wall as well
        Predicate<Vector> isFree = place -> place.getX() < 2;
        Vector end = go(new Vector(), new Vector(6, 0, 4), 60, isFree);
        assertTrue(end.getX() < 2, "through the wall: " + end);
        assertEquals(4, end.getZ(), 0.1);
    }

    @Test
    void itRisesOverAStepAndComesDownBehind() {
        Predicate<Vector> isFree = place -> place.getY() >= (place.getX() > 2 && place.getX() < 4 ? 1 : 0);
        Vector end = go(new Vector(), new Vector(8, 0, 0), 60, isFree);
        assertEquals(8, end.getX(), 1.0E-6);
        assertEquals(0, end.getY(), 1.0E-6);
    }

    /** The way to the side never gets quite zero, that must not keep it at the foot of the slope. */
    @Test
    void itClimbsASlopeThatIsNotStraightAhead() {
        Predicate<Vector> isFree = place -> place.getY() >= Math.max(0, Math.floor(place.getX()));
        Vector end = go(new Vector(), new Vector(8.5, 0, 0.3), 200, isFree);
        assertEquals(8.5, end.getX(), 0.1);
        assertTrue(end.getY() >= 8 && end.getY() < 9, "above the ground: " + end);
    }

    @Test
    void itSinksToTheGround() {
        Predicate<Vector> isFree = place -> place.getY() >= 1;
        Vector place = new Vector(0, 3.17, 0);
        for (int tick = 0; tick < 40; tick++) place = HeavyMotion.sink(place, isFree);
        assertEquals(1, place.getY(), 0.02);
        assertSame(place, HeavyMotion.sink(place, isFree));
    }

    @Test
    void theHeavierTheMoreLasersItNeeds() {
        assertEquals(HeavyKind.FULL_SPEED, HeavyKind.CONTAINER.speed(1));
        assertEquals(HeavyKind.FULL_SPEED, HeavyKind.CONTAINER.speed(3));
        for (HeavyKind kind : HeavyKind.values()) {
            assertTrue(kind.speed(1) > 0, "one alone moves it as well");
            assertEquals(HeavyKind.FULL_SPEED, kind.speed(kind.lasers()));
            boolean isBox = kind.id().startsWith("cargo_box");
            assertEquals(!isBox, HeavyKind.byId(kind.id()).isPresent(), "missions have no boxes of players");
        }
        assertTrue(HeavyKind.SATELLITE.speed(1) < HeavyKind.ENGINE.speed(1));
        assertTrue(HeavyKind.SATELLITE.speed(1.5) > HeavyKind.SATELLITE.speed(1), "a better laser");
    }

    /** Whoever has no resource pack sees boxes: they must not reach into the walls. */
    @Test
    void theBoxesFitIntoTheObject() {
        for (HeavyKind kind : HeavyKind.values()) {
            for (HeavyKind.Part part : kind.parts()) {
                assertTrue(Math.abs(part.middle().x) + part.size().x / 2 <= kind.width() / 2 + 0.06, kind + " " + part);
                assertTrue(Math.abs(part.middle().z) + part.size().z / 2 <= kind.width() / 2 + 0.06, kind + " " + part);
                assertTrue(part.middle().y - part.size().y / 2 >= -1.0E-6, kind + " " + part);
                assertTrue(part.middle().y + part.size().y / 2 <= kind.height() + 1.0E-6, kind + " " + part);
            }
        }
    }

    @Test
    void theWheelTurnsAroundTheEnds() {
        assertTrue(GravityListener.isDown(3, 4));
        assertTrue(GravityListener.isDown(8, 0));
        assertFalse(GravityListener.isDown(4, 3));
        assertFalse(GravityListener.isDown(0, 8));
    }
}
