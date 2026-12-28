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
package de.datenente.cyberente.space.moon.station;

/**
 * One block of the border of a zone: the side between the last column of the zone and the first one outside.
 *
 * @param x of the column inside
 * @param stepX from there to the column outside: one step along x or z
 */
record BorderEdge(int x, int z, int stepX, int stepZ) {

    int outsideX() {
        return this.x + this.stepX;
    }

    int outsideZ() {
        return this.z + this.stepZ;
    }

    BorderEdge moved(int dx, int dz) {
        return new BorderEdge(this.x + dx, this.z + dz, this.stepX, this.stepZ);
    }

    /** The middle of the side between both columns. */
    double middleX() {
        return this.x + (1 + this.stepX) / 2.0;
    }

    double middleZ() {
        return this.z + (1 + this.stepZ) / 2.0;
    }

    double distanceSquared(double toX, double toZ) {
        double dx = middleX() - toX;
        double dz = middleZ() - toZ;
        return dx * dx + dz * dz;
    }
}
