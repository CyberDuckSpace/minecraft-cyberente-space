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

/** Flat ground seen from above, relative to the middle of a site. */
public interface Area {

    /** Blocks from its edge to this column, 0 or less inside. */
    double distance(int dx, int dz);

    /** All of it is this close to the middle of the site, along both axes. */
    int reach();

    static Area circle(int radius) {
        return circle(0, 0, radius);
    }

    static Area circle(int middleX, int middleZ, int radius) {
        return new Circle(middleX, middleZ, radius);
    }

    /** All columns between two opposite corners, both included. */
    static Area rectangle(BlockPos from, BlockPos to) {
        return new Rectangle(
                Math.min(from.x(), to.x()),
                Math.min(from.z(), to.z()),
                Math.max(from.x(), to.x()),
                Math.max(from.z(), to.z()));
    }

    default Area and(Area other) {
        return new Both(this, other);
    }

    private static int farthest(int... coordinates) {
        int farthest = 0;
        for (int coordinate : coordinates) farthest = Math.max(farthest, Math.abs(coordinate));
        return farthest;
    }

    /** Around a middle. */
    record Circle(int middleX, int middleZ, int radius) implements Area {

        @Override
        public double distance(int dx, int dz) {
            int x = dx - this.middleX;
            int z = dz - this.middleZ;
            return Math.sqrt(x * x + z * z) - this.radius;
        }

        @Override
        public int reach() {
            return farthest(this.middleX, this.middleZ) + this.radius;
        }
    }

    /** Its edges run along the axes. */
    record Rectangle(int west, int north, int east, int south) implements Area {

        @Override
        public double distance(int dx, int dz) {
            int x = Math.max(0, Math.max(this.west - dx, dx - this.east));
            int z = Math.max(0, Math.max(this.north - dz, dz - this.south));
            return Math.sqrt(x * x + z * z);
        }

        @Override
        public int reach() {
            return farthest(this.west, this.north, this.east, this.south);
        }
    }

    /** What lies in one of them. */
    record Both(Area one, Area other) implements Area {

        @Override
        public double distance(int dx, int dz) {
            return Math.min(this.one.distance(dx, dz), this.other.distance(dx, dz));
        }

        @Override
        public int reach() {
            return Math.max(this.one.reach(), this.other.reach());
        }
    }
}
