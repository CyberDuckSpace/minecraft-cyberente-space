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

import de.datenente.cyberente.space.vehicles.car.Car;
import org.bukkit.util.Vector;

/**
 * How a spaceship flies by hand: speed, climb and direction from the keys of the pilot. It hovers without keys and turns on
 * the spot. Pure numbers, per tick (20 ticks = 1 second).
 */
public final class ShipFlight {

    /** Of the UFO: 0.9 blocks per tick = 18 blocks/s ≈ 65 km/h. Other ships are faster or slower than that. */
    public static final double MAX_SPEED = 0.9;

    static final double MAX_REVERSE = 0.3;
    static final double ACCELERATION = 0.03;
    /** Without keys the ship slows down by this much, until it hovers. */
    static final double DRAG = 0.02;

    public static final double MAX_CLIMB = 0.45;
    static final double CLIMB_ACCELERATION = 0.05;

    /** Turning degrees per tick. */
    public static final float TURN = 4f;

    /** The hull leans forward by this many degrees at full speed. */
    public static final float MAX_TILT = 6f;

    /** The nose of a plane points up by this many degrees at full climb. */
    static final float MAX_NOSE = 15f;

    /** Degrees the underside turns per tick while the ship hovers, and what full speed adds. */
    public static final float IDLE_SPIN = 6f;

    public static final float SPEED_SPIN = 12f;

    /**
     * The keys of the pilot in one tick.
     *
     * @param up the jump key
     * @param down the sprint key (sneaking gets out)
     */
    public record Controls(boolean forward, boolean backward, boolean left, boolean right, boolean up, boolean down) {

        public static final Controls NONE = new Controls(false, false, false, false, false, false);

        /** What is down both here and there. */
        Controls and(Controls other) {
            return new Controls(
                    this.forward && other.forward,
                    this.backward && other.backward,
                    this.left && other.left,
                    this.right && other.right,
                    this.up && other.up,
                    this.down && other.down);
        }

        /** 1 to the right, -1 to the left. */
        int turn() {
            return direction(this.right, this.left);
        }

        /** 1 up, -1 down. */
        int climb() {
            return direction(this.up, this.down);
        }
    }

    /** How fast the ship is, 1 = like the UFO. */
    private final double pace;

    private double speed;
    private double climb;
    private float yaw;
    private float tilt;

    /** Blocks per tick to the side, without turning. */
    private Vector drift = new Vector();

    /** @param pace how fast the ship is, 1 = like the UFO; it climbs and turns like the others */
    public ShipFlight(float yaw, double pace) {
        this.yaw = yaw;
        this.pace = pace;
    }

    /** Blocks per tick to the front, negative backwards. */
    public double speed() {
        return this.speed;
    }

    /** Blocks per tick upwards, negative downwards. */
    public double climb() {
        return this.climb;
    }

    double pace() {
        return this.pace;
    }

    public double maxSpeed() {
        return MAX_SPEED * this.pace;
    }

    /** How hard the engine works: 1 at top speed, whatever the direction, also when the autopilot climbs even faster. */
    public double effort() {
        double forward = this.speed * this.speed + this.climb * this.climb + this.drift.lengthSquared();
        return Math.min(1, Math.sqrt(forward) / maxSpeed());
    }

    public float yaw() {
        return this.yaw;
    }

    public Vector drift() {
        return this.drift.clone();
    }

    /** @param maxSink how fast the ship may sink here, at least {@link #MAX_CLIMB} */
    public void steer(Controls controls, double maxSink) {
        this.drift = new Vector();
        this.speed = Math.clamp(
                approach(
                        this.speed,
                        direction(controls.forward(), controls.backward()),
                        ACCELERATION * this.pace,
                        DRAG * this.pace),
                -MAX_REVERSE * this.pace,
                maxSpeed());
        this.climb = Math.clamp(
                approach(this.climb, controls.climb(), CLIMB_ACCELERATION, CLIMB_ACCELERATION),
                -Math.max(MAX_CLIMB, maxSink),
                MAX_CLIMB);
        turn(controls.turn() * TURN);
        this.tilt = (float) (this.speed / maxSpeed()) * MAX_TILT;
    }

    /** A plane on its wings, see {@link RunUp}: its nose goes up and down with it. */
    void run(double speed, double climb, boolean isOnWheels) {
        this.drift = new Vector();
        this.speed = speed;
        this.climb = climb;
        this.tilt = isOnWheels ? 0 : (float) (-climb / MAX_CLIMB) * MAX_NOSE;
    }

    /** Bedrock pilots steer with their view, see {@link Car}. */
    public void steerTowards(float view) {
        float difference = Car.wrap(view - this.yaw);
        if (Math.abs(difference) < Car.VIEW_DEAD_ZONE) return;
        turn(Math.clamp(difference, -TURN, TURN));
    }

    void turn(float degrees) {
        this.yaw = Car.wrap(this.yaw + degrees);
    }

    /** The autopilot flies straight up or down. */
    public void autopilot(double climb) {
        this.speed = 0;
        this.climb = climb;
        this.drift = new Vector();
        this.tilt = 0;
    }

    /** The autopilot flies to the side. */
    public void glide(Vector way, double climb) {
        autopilot(climb);
        this.drift = way.clone();
    }

    public void stop() {
        autopilot(0);
    }

    /** It goes no further, but keeps climbing or sinking. */
    public void halt() {
        this.speed = 0;
        this.drift = new Vector();
    }

    /**
     * Nothing is below but the void.
     *
     * @param keepsSpeed a plane needs it to climb again
     */
    public void bottom(boolean keepsSpeed) {
        if (keepsSpeed) this.climb = 0;
        else stop();
    }

    /** The ship is as high as it may fly by hand: it keeps its speed but climbs no further. */
    public void ceiling() {
        this.climb = Math.min(0, this.climb);
    }

    /** Degrees the hull leans forward (backwards when negative). */
    public float tilt() {
        return this.tilt;
    }

    /** Degrees the underside turns in this tick. */
    public float spin() {
        return IDLE_SPIN + (float) (Math.abs(this.speed) / maxSpeed()) * SPEED_SPIN;
    }

    private static int direction(boolean positive, boolean negative) {
        return (positive ? 1 : 0) - (negative ? 1 : 0);
    }

    /** Faster into the direction of the key; without a key back to zero. */
    private static double approach(double value, int direction, double acceleration, double drag) {
        if (direction != 0) return value + direction * acceleration;
        return value > 0 ? Math.max(0, value - drag) : Math.min(0, value + drag);
    }
}
