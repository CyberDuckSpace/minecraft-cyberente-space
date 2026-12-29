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
package de.datenente.cyberente.space.vehicles;

import de.datenente.cyberente.space.moon.station.Runway;
import org.bukkit.Location;

/**
 * The way to a runway as its pilot sees it.
 *
 * @param arrow where it is, seen from the cockpit
 * @param distance to its nearer end, in blocks
 */
record RunwayView(char arrow, int distance) {

    /** From further away the pilot follows the compass. */
    static final int VISIBLE = 300;

    /** Straight ahead first, then clockwise. */
    private static final String ARROWS = "\u2191\u2197\u2192\u2198\u2193\u2199\u2190\u2196";

    /** @param plane with the yaw it flies to */
    static RunwayView of(Location plane, Runway runway) {
        Location end = squared(plane, runway.start()) <= squared(plane, runway.end()) ? runway.start() : runway.end();
        double x = end.getX() - plane.getX();
        double z = end.getZ() - plane.getZ();
        double turn = Math.toDegrees(Math.atan2(-x, z)) - plane.getYaw();
        int arrow = Math.floorMod(Math.round(turn / 360 * ARROWS.length()), ARROWS.length());
        return new RunwayView(ARROWS.charAt(arrow), (int) Math.round(Math.hypot(x, z)));
    }

    boolean isVisible() {
        return this.distance <= VISIBLE;
    }

    /** Without the height. */
    private static double squared(Location one, Location other) {
        double x = one.getX() - other.getX();
        double z = one.getZ() - other.getZ();
        return x * x + z * z;
    }
}
