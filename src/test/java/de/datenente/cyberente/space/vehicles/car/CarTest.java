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
package de.datenente.cyberente.space.vehicles.car;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class CarTest {

    static final float DELTA = 0.001f;

    @Test
    void steerTowardsTurnsAtMostTheFullTurn() {
        assertEquals(Car.MAX_TURN, Car.steerTowards(0f, 90f, CarSettings.DEFAULT.maxSpeed()), DELTA);
        assertEquals(-Car.MAX_TURN, Car.steerTowards(0f, -90f, CarSettings.DEFAULT.maxSpeed()), DELTA);
        assertEquals(10f, Car.steerTowards(6f, 10f, CarSettings.DEFAULT.maxSpeed()), DELTA);
    }

    @Test
    void offsetTurnsWithTheCar() {
        // Facing south (yaw 0): left is east (+X), front is south (+Z)
        assertEquals(1, CarBody.offset(0f, 1f, 0f).getX(), DELTA);
        assertEquals(1, CarBody.offset(0f, 0f, 1f).getZ(), DELTA);
        // Facing west (yaw 90): front is -X, left is south (+Z)
        assertEquals(-1, CarBody.offset(90f, 0f, 1f).getX(), DELTA);
        assertEquals(1, CarBody.offset(90f, 1f, 0f).getZ(), DELTA);
    }

    @Test
    void rollingNeverTurnsIntoTheOtherDirection() {
        assertEquals(0.4, Car.roll(0.5, 0.1), DELTA);
        assertEquals(-0.4, Car.roll(-0.5, 0.1), DELTA);
        assertEquals(0, Car.roll(0.05, 0.1));
        assertEquals(0, Car.roll(-0.05, 0.1));
        assertEquals(0, Car.roll(0, 0.1));
    }

    @Test
    void theWayOutIsOnTheOwnSideFirst() {
        // Left is +X
        assertEquals(CarExit.SIDE_DISTANCE, CarExit.places(3f, true)[0][0]);
        assertEquals(-CarExit.SIDE_DISTANCE, CarExit.places(3f, false)[0][0]);
        assertEquals(-1.5f - CarExit.END_DISTANCE, CarExit.places(3f, true)[2][1]);
    }

    @Test
    void aCarNeedsTwoHitsInARow() {
        CarHits hits = new CarHits(CarHits.USUAL);
        assertFalse(hits.hit(100));
        assertTrue(hits.hit(110));

        CarHits armored = new CarHits(3);
        assertFalse(armored.hit(1));
        assertEquals(2, armored.left());
        assertFalse(armored.hit(2));
        assertTrue(armored.hit(3));
        CarHits slow = new CarHits(CarHits.USUAL);
        assertFalse(slow.hit(100));
        assertFalse(slow.hit(100 + CarHits.MAX_BREAK_TICKS + 1));
        assertTrue(slow.hit(150));
    }

    @Test
    void steerTowardsTakesTheShortWayRound() {
        assertEquals(175f, Car.steerTowards(170f, -170f, CarSettings.DEFAULT.maxSpeed()), DELTA);
        assertEquals(-175f, Car.steerTowards(-170f, 170f, CarSettings.DEFAULT.maxSpeed()), DELTA);
    }

    @Test
    void steerTowardsKeepsCourseInsideDeadZoneAndWhenStanding() {
        assertEquals(0f, Car.steerTowards(0f, Car.VIEW_DEAD_ZONE / 2, CarSettings.DEFAULT.maxSpeed()), DELTA);
        assertEquals(0f, Car.steerTowards(0f, 90f, 0), DELTA);
    }

    @Test
    void steerTowardsIsSlowerAtLowSpeedAndWorksInReverse() {
        double half = Car.FULL_STEERING_SPEED / 2;
        assertEquals(Car.MAX_TURN / 2, Car.steerTowards(0f, 90f, half), DELTA);
        assertEquals(Car.MAX_TURN / 2, Car.steerTowards(0f, 90f, -half), DELTA);
    }
}
