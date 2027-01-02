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

import de.datenente.cyberente.space.vehicles.ship.flight.ShipFlight.Controls;

/**
 * How a plane flies with a run-up: it only gets off the ground when it is fast enough, and sinks when it gets slower than that.
 * It always sinks gently, touches down softly and rolls on. Pure numbers, per tick; what comes out is in the {@link ShipFlight}.
 */
public final class RunUp {

    /** From this speed on the wings carry any plane: 12 blocks/s, about 43 km/h. */
    public static final double LIFT_SPEED = 0.6;

    /** For a plane with a pace of 1, like the UFO: it needs 18 blocks to {@link #LIFT_SPEED}. */
    static final double ACCELERATION = 0.01;

    static final double BRAKE = 0.025;
    /** On the ground without keys. */
    static final double ROLL_DRAG = 0.01;
    /** In the air without keys: it glides on for a while. */
    static final double AIR_DRAG = 0.003;

    static final double MAX_REVERSE = 0.15;

    /** How fast a plane without any speed sinks; faster ones sink less. */
    static final double STALL_SINK = 0.35;

    static final double CLIMB_ACCELERATION = 0.03;
    /** Presses a rolling plane onto the ground: only then it rolls up a step. */
    static final double GRIP = 0.08;

    /** Slower than this part of its speed it has hit something. */
    private static final double HIT_RATIO = 0.25;

    private static final double HIT_SPEED = 0.1;
    /** The speed of the first tick only shows in the next ones. */
    private static final int HIT_TICKS = 3;

    private int hitTicks;

    /** What the plane does at the moment, for the pilot. */
    public enum State {
        /** On the ground and too slow. */
        ROLLING,
        /** On the ground, the jump key takes off now. */
        READY,
        FLYING,
        /** In the air and too slow. */
        STALLING
    }

    public static State state(double speed, boolean isStanding) {
        boolean isFast = speed >= LIFT_SPEED;
        if (isStanding) return isFast ? State.READY : State.ROLLING;
        return isFast ? State.FLYING : State.STALLING;
    }

    /**
     * @param isStanding whether the plane touches the ground
     * @param gap blocks between the plane and the ground
     */
    public void steer(ShipFlight flight, Controls controls, boolean isStanding, double gap) {
        double speed = speed(flight, controls, isStanding);
        double climb = climb(flight.climb(), speed, controls, isStanding);
        // Never harder than a landing of the autopilot
        flight.run(speed, Math.max(climb, ShipTrip.descent(gap)), isStanding && climb <= 0);
        flight.turn(controls.turn() * ShipFlight.TURN);
    }

    private static double speed(ShipFlight flight, Controls controls, boolean isStanding) {
        double speed = flight.speed();
        if (controls.forward() == controls.backward()) {
            double drag = isStanding ? ROLL_DRAG : AIR_DRAG;
            return speed > 0 ? Math.max(0, speed - drag) : Math.min(0, speed + drag);
        }
        if (controls.forward()) return Math.min(flight.maxSpeed(), speed + ACCELERATION * flight.pace());
        // Stops first, then it rolls back
        return speed > 0 ? Math.max(0, speed - BRAKE) : Math.max(-MAX_REVERSE, speed - ROLL_DRAG);
    }

    private static double climb(double climb, double speed, Controls controls, boolean isStanding) {
        double wanted = switch (state(speed, isStanding)) {
            case ROLLING -> 0;
            case STALLING -> -STALL_SINK * (1 - Math.max(0, speed) / LIFT_SPEED);
            case READY -> controls.up() ? ShipFlight.MAX_CLIMB : 0;
            case FLYING -> controls.climb() * ShipFlight.MAX_CLIMB;
        };
        if (isStanding && wanted == 0) return speed == 0 ? 0 : -GRIP;
        return climb < wanted
                ? Math.min(wanted, climb + CLIMB_ACCELERATION)
                : Math.max(wanted, climb - CLIMB_ACCELERATION);
    }

    /**
     * A plane does not push against a wall like a ship: it stops there and sinks. Nobody is hurt.
     *
     * @param moved blocks to the side in the last tick
     * @return whether it has just hit something
     */
    public boolean hits(ShipFlight flight, double moved) {
        double speed = Math.abs(flight.speed());
        this.hitTicks = speed > HIT_SPEED && moved < speed * HIT_RATIO ? this.hitTicks + 1 : 0;
        if (this.hitTicks < HIT_TICKS) return false;
        this.hitTicks = 0;
        flight.run(0, Math.min(0, flight.climb()), false);
        return true;
    }
}
