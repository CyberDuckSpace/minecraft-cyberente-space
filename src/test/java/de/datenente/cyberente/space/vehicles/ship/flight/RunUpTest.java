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
package de.datenente.cyberente.space.vehicles.ship.flight;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.datenente.cyberente.space.features.Feature;
import de.datenente.cyberente.space.vehicles.ship.ShipKind;
import de.datenente.cyberente.space.vehicles.ship.flight.RunUp.State;
import de.datenente.cyberente.space.vehicles.ship.flight.ShipFlight.Controls;
import java.util.Random;
import org.junit.jupiter.api.Test;

/** Starting, flying and landing with a run-up. */
class RunUpTest {

    private static final Controls FORWARD = new Controls(true, false, false, false, false, false);
    private static final Controls TAKE_OFF = new Controls(true, false, false, false, true, false);
    private static final Controls BRAKE = new Controls(false, true, false, false, false, false);
    private static final Controls DOWN = new Controls(true, false, false, false, false, true);

    /** From one end of a runway to the other, see RunwayBlueprint. */
    private static final double RUNWAY = 61;

    /** A plane over flat ground at 0. */
    private static final class World {

        private final RunUp runUp = new RunUp();
        private final ShipFlight flight;
        private double height;
        private double way;
        /** How fast it has come down onto the ground. */
        private double hardest;

        private World(double pace) {
            this.flight = new ShipFlight(0f, pace);
        }

        private boolean isStanding() {
            return this.height <= 0;
        }

        private State state() {
            return RunUp.state(this.flight.speed(), isStanding());
        }

        private void tick(Controls controls) {
            boolean wasFlying = !isStanding();
            this.runUp.steer(this.flight, controls, isStanding(), this.height);
            this.way += this.flight.speed();
            this.height = Math.max(0, this.height + this.flight.climb());
            if (wasFlying && isStanding()) this.hardest = Math.max(this.hardest, -this.flight.climb());
        }

        private void ticks(Controls controls, int count) {
            for (int tick = 0; tick < count; tick++) tick(controls);
        }
    }

    // region Start
    @Test
    void everyPlaneGetsOffTheRunway() {
        for (ShipKind kind : ShipKind.values()) {
            if (!kind.isPlane()) continue;
            World world = new World(kind.pace());
            while (world.isStanding()) world.tick(TAKE_OFF);
            assertTrue(world.way > 5, kind + " needs a run-up");
            assertTrue(world.way < RUNWAY / 2, kind + " needs " + world.way);
            world.ticks(TAKE_OFF, 100);
            assertTrue(world.height > 20, kind + " climbs");
        }
    }

    @Test
    void withoutSpeedNothingLiftsIt() {
        World world = new World(1);
        world.ticks(new Controls(false, false, false, false, true, false), 200);
        assertEquals(0, world.height);
        assertEquals(State.ROLLING, world.state());
        world.ticks(FORWARD, 200);
        assertEquals(State.READY, world.state());
        assertEquals(0, world.height, "it stays on the ground until the pilot wants to climb");
        assertEquals(0, world.flight.tilt());
    }

    @Test
    void itRollsBackSlowly() {
        World world = new World(2);
        world.ticks(BRAKE, 100);
        assertEquals(-RunUp.MAX_REVERSE, world.flight.speed(), 1e-9);
        world.ticks(Controls.NONE, 100);
        assertEquals(0, world.flight.speed());
        assertEquals(0, world.flight.climb(), "a plane that stands does not move");
    }
    // endregion

    // region In the air
    @Test
    void itKeepsItsHeightWhileItIsFast() {
        World world = new World(1);
        world.ticks(TAKE_OFF, 200);
        world.ticks(FORWARD, 100);
        double height = world.height;
        assertEquals(State.FLYING, world.state());
        world.ticks(FORWARD, 200);
        assertEquals(height, world.height, 1e-9);
    }

    @Test
    void withoutThrottleItGlidesDownAndTouchesDownSoftly() {
        World world = new World(1.3);
        world.ticks(TAKE_OFF, 400);
        double from = world.height;
        double start = world.way;
        int ticks = 0;
        while (!world.isStanding()) {
            world.tick(Controls.NONE);
            assertTrue(world.flight.climb() >= -RunUp.STALL_SINK);
            assertTrue(++ticks < 20 * 60, "still in the air at " + world.height);
        }
        assertTrue(from > 50);
        assertTrue(world.way - start > 50, "it glides");
        assertTrue(world.hardest <= ShipTrip.MIN_DESCENT + 1e-9, "touched down with " + world.hardest);
    }

    @Test
    void aStallEndsWithMoreThrottle() {
        World world = new World(1);
        world.ticks(TAKE_OFF, 400);
        while (world.state() != State.STALLING) world.tick(BRAKE);
        world.ticks(BRAKE, 20);
        world.ticks(TAKE_OFF, 100);
        assertEquals(State.FLYING, world.state());
        assertTrue(world.flight.climb() > 0);
    }

    @Test
    void itLandsAndStopsOnARunway() {
        for (ShipKind kind : ShipKind.of(Feature.PLANES)) {
            World world = new World(kind.pace());
            while (world.height < 10) world.tick(TAKE_OFF);
            while (world.flight.speed() > RunUp.LIFT_SPEED + 0.05) world.tick(BRAKE);
            while (!world.isStanding()) world.tick(world.flight.speed() < RunUp.LIFT_SPEED + 0.02 ? DOWN : BRAKE);
            double touched = world.way;
            while (world.flight.speed() > 0) world.tick(BRAKE);
            assertTrue(world.way - touched < RUNWAY / 2, kind + " stops after " + (world.way - touched));
        }
    }
    // endregion

    // region Safety
    @Test
    void itClimbsOutOfTheVoid() {
        World world = new World(1);
        // At the bottom of the world there is no ground, but it sinks no further
        for (int tick = 0; tick < 200; tick++) {
            world.runUp.steer(world.flight, TAKE_OFF, true, 0);
            if (world.flight.climb() < 0) world.flight.bottom(true);
        }
        assertEquals(ShipFlight.MAX_CLIMB, world.flight.climb(), 1e-9);
        world.flight.bottom(false);
        assertEquals(0, world.flight.speed(), "a ship hovers there");
    }

    @Test
    void whateverThePilotPressesNothingBreaks() {
        Random random = new Random(20261229);
        for (int run = 0; run < 2000; run++) {
            World world = new World(0.6 + random.nextDouble() * 2);
            Controls controls = Controls.NONE;
            for (int tick = 0; tick < 600; tick++) {
                if (random.nextInt(10) == 0) controls = keys(random);
                // The ground can be gone or higher from one tick to the next
                if (random.nextInt(50) == 0) world.height = Math.max(0, world.height + random.nextInt(-20, 20));
                double before = world.flight.climb();
                boolean wasStanding = world.isStanding();
                double gap = world.height;
                world.tick(controls);
                ShipFlight flight = world.flight;
                assertTrue(Double.isFinite(flight.speed()) && Double.isFinite(flight.climb()));
                assertTrue(flight.speed() <= flight.maxSpeed() && flight.speed() >= -RunUp.MAX_REVERSE - 1e-9);
                assertTrue(flight.climb() <= ShipFlight.MAX_CLIMB && flight.climb() >= -ShipFlight.MAX_CLIMB);
                assertTrue(flight.climb() >= ShipTrip.descent(gap) - 1e-9, "too hard at " + gap);
                assertTrue(Math.abs(flight.tilt()) <= ShipFlight.MAX_NOSE + 1e-4);
                if (wasStanding && before <= 0 && flight.speed() < RunUp.LIFT_SPEED) {
                    assertTrue(flight.climb() <= RunUp.CLIMB_ACCELERATION, "lifted without speed");
                }
            }
            // Nobody presses anything any more: it always comes down and stops
            for (int tick = 0; tick < 20 * 180 && !(world.isStanding() && world.flight.speed() == 0); tick++) {
                world.tick(Controls.NONE);
            }
            assertTrue(world.isStanding(), "run " + run + " hangs at " + world.height);
            assertEquals(0, world.flight.speed());
        }
    }

    private static Controls keys(Random random) {
        return new Controls(
                random.nextBoolean(),
                random.nextInt(4) == 0,
                random.nextBoolean(),
                random.nextBoolean(),
                random.nextBoolean(),
                random.nextInt(3) == 0);
    }

    @Test
    void aWallStopsItWithoutHarm() {
        World world = new World(2);
        world.ticks(TAKE_OFF, 300);
        double speed = world.flight.speed();
        assertFalse(world.runUp.hits(world.flight, speed));
        assertFalse(world.runUp.hits(world.flight, 0), "a lag of one tick is no wall");
        assertFalse(world.runUp.hits(world.flight, speed));
        assertFalse(world.runUp.hits(world.flight, 0));
        assertFalse(world.runUp.hits(world.flight, 0));
        assertTrue(world.runUp.hits(world.flight, 0));
        assertEquals(0, world.flight.speed());
        assertTrue(world.flight.climb() <= 0);
        world.ticks(FORWARD, 1);
        assertFalse(world.runUp.hits(world.flight, 0), "too slow to hit anything");
    }
    // endregion
}
