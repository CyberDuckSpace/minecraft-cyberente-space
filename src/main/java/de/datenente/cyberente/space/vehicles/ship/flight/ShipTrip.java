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

/**
 * The automatic flight of a spaceship to another world: the underside spins up, the ship shoots into the sky, changes the
 * world up there and sinks to the ground on the other side. Pure numbers, per tick.
 */
public final class ShipTrip {

    /** What the ship is doing. */
    public enum Phase {
        /** The pilot flies. */
        MANUAL,
        /** Spinning up before the start; the pilot can still call it off. */
        WARMUP,
        ASCENT,
        /** To the free place nearby that the pilot has confirmed, until the ship is above it. */
        PARKING,
        DESCENT,
        /** The landing place is in use: the ship hovers above it until it is free or the pilot flies. */
        WAITING
    }

    /** Ticks the underside spins up before the ship starts. */
    public static final int WARMUP_TICKS = 60;

    /** The ship lifts off slowly while it spins up. */
    public static final double WARMUP_CLIMB = 0.04;

    static final double ASCENT_ACCELERATION = 0.04;
    public static final double MAX_ASCENT = 1.6;

    /** Slower than this during the ascent, something is in the way. */
    public static final double BLOCKED_CLIMB = 0.01;

    /** Blocked for this many ticks, the trip is called off. */
    public static final int BLOCKED_TICKS = 20;

    /** The ship leaves the world this far above its highest block; flying there by hand starts the trip too. */
    public static final int LEAVE_ABOVE_TOP = 24;

    /** The ship arrives this far below the highest block of the other world. */
    public static final int ARRIVE_BELOW_TOP = 16;

    public static final double MAX_DESCENT = 2;

    /** The last blocks are slow, so the ship does not hit the ground. */
    public static final double MIN_DESCENT = 0.12;

    /** Part of the height above the ground the ship sinks per tick: it is caught shortly before the ground. */
    static final double DESCENT_RATIO = 0.12;

    /** Closer to the ground than this, the ship has landed. */
    public static final double LANDED_GAP = 0.3;

    /** Degrees the underside turns per tick at the end of the warm-up and during the trip. */
    public static final float TRIP_SPIN = 30f;

    /** A ship waits this far above whatever is in its way (blocks). */
    static final double HOVER_ABOVE = 5;

    /** Between two waiting ships there is this much room. */
    static final double HOVER_ROOM = 2;

    static final double MAX_RISE = 0.3;

    private ShipTrip() {}

    /**
     * How high a ship waits for its landing place.
     *
     * @param top of what stands there, or the ground
     * @param position how many others wait below it
     * @param shipHeight of the tallest ship
     */
    public static double hoverHeight(double top, int position, double shipHeight) {
        return top + HOVER_ABOVE + position * (shipHeight + HOVER_ROOM);
    }

    /** The climb to a height where the ship stops; {@code above} is how far it still is above that. */
    public static double towards(double above) {
        return above > 0 ? descent(above) : Math.min(MAX_RISE, -above);
    }

    /** The climb of the next tick of the ascent. */
    public static double ascent(double climb) {
        return Math.min(MAX_ASCENT, Math.max(climb, 0) + ASCENT_ACCELERATION);
    }

    /** The (negative) climb of the descent, this high above the ground. */
    public static double descent(double gap) {
        return -Math.clamp(gap * DESCENT_RATIO, MIN_DESCENT, MAX_DESCENT);
    }

    /** Degrees the underside turns per tick, this far into the warm-up. */
    public static float warmupSpin(int ticks) {
        float progress = Math.clamp((float) ticks / WARMUP_TICKS, 0f, 1f);
        return ShipFlight.IDLE_SPIN + (TRIP_SPIN - ShipFlight.IDLE_SPIN) * progress;
    }

    /** Seconds until the start, for the countdown. */
    public static int secondsLeft(int ticks) {
        return Math.ceilDiv(Math.max(0, WARMUP_TICKS - ticks), 20);
    }
}
