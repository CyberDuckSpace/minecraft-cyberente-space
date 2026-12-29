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

/**
 * A straight or a curve of a {@link Centerline}.
 *
 * @param heading where it leads at its start, see {@link Point#headingTo}
 * @param curvature how much the heading changes for each block (1 / radius), 0 for a straight
 */
record Piece(Point start, double heading, double length, double curvature) {

    static Piece straight(Point from, Point to) {
        return new Piece(from, from.headingTo(to), from.distance(to), 0);
    }

    boolean isStraight() {
        return this.curvature == 0;
    }

    double headingAt(double distance) {
        return this.heading + this.curvature * distance;
    }

    Point at(double distance) {
        if (isStraight()) return this.start.ahead(this.heading, distance, 0);
        double end = headingAt(distance);
        return this.start.plus(
                (Math.sin(end) - Math.sin(this.heading)) / this.curvature,
                (Math.cos(this.heading) - Math.cos(end)) / this.curvature);
    }

    Piece from(double distance) {
        return new Piece(at(distance), headingAt(distance), this.length - distance, this.curvature);
    }

    Piece until(double distance) {
        return new Piece(this.start, this.heading, distance, this.curvature);
    }

    Piece moved(double dx, double dz) {
        return new Piece(this.start.plus(dx, dz), this.heading, this.length, this.curvature);
    }
}
