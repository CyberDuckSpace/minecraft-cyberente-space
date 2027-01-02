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

/** A place seen from above. */
public record Point(double x, double z) {

    Point plus(double dx, double dz) {
        return new Point(this.x + dx, this.z + dz);
    }

    /** Further along a direction, {@code side} blocks to its right. */
    public Point ahead(double heading, double distance, double side) {
        double cos = Math.cos(heading);
        double sin = Math.sin(heading);
        return plus(cos * distance - sin * side, sin * distance + cos * side);
    }

    public double distance(Point other) {
        return Math.hypot(this.x - other.x, this.z - other.z);
    }

    /** The direction to another point in radians: 0 is east (+x), a quarter turn is south (+z). */
    public double headingTo(Point other) {
        return Math.atan2(other.z - this.z, other.x - this.x);
    }
}
