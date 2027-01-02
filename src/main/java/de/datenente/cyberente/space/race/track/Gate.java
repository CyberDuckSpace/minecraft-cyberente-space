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
package de.datenente.cyberente.space.race.track;

import org.jspecify.annotations.Nullable;

/**
 * A line across the road that everybody has to pass; the first one is the start and the finish.
 *
 * @param place on the {@link Centerline}
 * @param halfWidth how far it reaches to both sides
 * @param isBothWays whether it does not matter from which side somebody comes
 */
public record Gate(double place, Spot spot, double halfWidth, boolean isBothWays) {

    Gate(double place, Spot spot, double halfWidth) {
        this(place, spot, halfWidth, false);
    }

    /** One without a road, that counts from both sides. */
    public static Gate bothWays(Spot spot, double halfWidth) {
        return new Gate(0, spot, halfWidth, true);
    }

    /**
     * Somebody passed it.
     *
     * @param isForward in the direction of the race
     * @param fraction when, as part of the way from the last place to the new one
     */
    public record Crossing(boolean isForward, double fraction) {}

    /** Null if the way between two places does not lead through it. */
    public @Nullable Crossing crossing(Point from, Point to) {
        double before = along(from);
        double after = along(to);
        if (before < 0 == after < 0) return null;
        double fraction = before / (before - after);
        double side = side(from) + (side(to) - side(from)) * fraction;
        return Math.abs(side) > this.halfWidth ? null : new Crossing(this.isBothWays || before < 0, fraction);
    }

    /** How far somebody is beyond it. */
    private double along(Point somebody) {
        Point gate = this.spot.at();
        return (somebody.x() - gate.x()) * Math.cos(this.spot.heading())
                + (somebody.z() - gate.z()) * Math.sin(this.spot.heading());
    }

    private double side(Point somebody) {
        Point gate = this.spot.at();
        return (somebody.z() - gate.z()) * Math.cos(this.spot.heading())
                - (somebody.x() - gate.x()) * Math.sin(this.spot.heading());
    }
}
