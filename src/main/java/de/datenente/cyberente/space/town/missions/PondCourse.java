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
package de.datenente.cyberente.space.town.missions;

import de.datenente.cyberente.space.town.TownLayout;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * The course of the boat race: gates between two buoys, one after the other. Without server, relative to the middle of the town.
 *
 * @param gates at least two
 */
record PondCourse(List<Gate> gates) {

    /** Of a boat that is steered with care (blocks per second). A free one is about twice as fast. */
    private static final double FIRST_SPEED = 3.0;

    /** Each lap of a stage has to be faster than the one before, up to here. */
    private static final double MORE_SPEED = 0.5;

    private static final double LAST_SPEED = 4.5;
    private static final int MIN_GATES = 2;
    private static final double HALF_BLOCK = 0.5;

    record Point(double x, double z) {

        double to(Point other) {
            return Math.hypot(other.x - this.x, other.z - this.z);
        }
    }

    record Gate(Point left, Point right) {

        Point middle() {
            return new Point((this.left.x + this.right.x) / 2, (this.left.z + this.right.z) / 2);
        }

        /** Whether the way from one place to the other leads through it, in any direction. */
        boolean isCrossed(Point from, Point to) {
            return side(this.left, this.right, from) != side(this.left, this.right, to)
                    && side(from, to, this.left) != side(from, to, this.right);
        }

        private static boolean side(Point from, Point to, Point point) {
            return (to.x - from.x) * (point.z - from.z) - (to.z - from.z) * (point.x - from.x) > 0;
        }
    }

    /** Two buoys in a row are a gate; empty if there are not enough. */
    static Optional<PondCourse> of(TownLayout layout) {
        List<Point> buoys = layout.spots(TownLayout.Kind.BUOY).stream()
                .map(spot -> new Point(spot.feet().x() + HALF_BLOCK, spot.feet().z() + HALF_BLOCK))
                .toList();
        List<Gate> gates = new ArrayList<>();
        for (int i = 1; i < buoys.size(); i += 2) gates.add(new Gate(buoys.get(i - 1), buoys.get(i)));
        return gates.size() < MIN_GATES ? Optional.empty() : Optional.of(new PondCourse(List.copyOf(gates)));
    }

    /** How a boat has to be turned to look at the first gate (degrees, as the game counts them: 0 is south). */
    float yawFrom(Point place) {
        Point gate = this.gates.getFirst().middle();
        return (float) Math.toDegrees(Math.atan2(place.x - gate.x, gate.z - place.z));
    }

    /** From the first gate to the last one (blocks). */
    double length() {
        double length = 0;
        for (int i = 1; i < this.gates.size(); i++) {
            length += this.gates.get(i - 1).middle().to(this.gates.get(i).middle());
        }
        return length;
    }

    /** @param lap of the stage, from 0 */
    long limitMillis(int lap) {
        double speed = Math.min(LAST_SPEED, FIRST_SPEED + lap * MORE_SPEED);
        return Math.round(length() / speed * 1000);
    }
}
