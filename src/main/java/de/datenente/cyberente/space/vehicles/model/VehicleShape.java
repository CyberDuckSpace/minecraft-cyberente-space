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
package de.datenente.cyberente.space.vehicles.model;

import org.joml.Vector2d;

/**
 * The room a vehicle takes: a box around its root, which turns with it. All numbers are blocks from the root.
 *
 * @param front how far it reaches forwards
 * @param rear how far it reaches backwards
 * @param left how far it reaches to the left
 * @param right how far it reaches to the right
 * @param height from the ground to the top
 */
public record VehicleShape(double front, double rear, double left, double right, double height) {

    public static VehicleShape square(double half, double height) {
        return new VehicleShape(half, half, half, half, height);
    }

    public Footprint at(double x, double y, double z, float yaw) {
        return new Footprint(this, x, y, z, yaw);
    }

    /** A vehicle on its place. */
    public record Footprint(VehicleShape shape, double x, double y, double z, float yaw) {

        /** Whether two vehicles would stand inside each other. */
        public boolean overlaps(Footprint other) {
            boolean sameHeight = this.y < other.y + other.shape.height && other.y < this.y + this.shape.height;
            return sameHeight && !isApart(this, other) && !isApart(other, this);
        }

        /** Whether a place on the ground is below the vehicle. */
        public boolean covers(double px, double pz) {
            Vector2d local = local(px, pz);
            return local.x <= this.shape.left
                    && local.x >= -this.shape.right
                    && local.y <= this.shape.front
                    && local.y >= -this.shape.rear;
        }

        /** How far away its farthest corner is. */
        public double reach() {
            return Math.hypot(Math.max(this.shape.front, this.shape.rear), Math.max(this.shape.left, this.shape.right));
        }

        /** Seen from one box: whether the other one is completely on one side of it. */
        private static boolean isApart(Footprint box, Footprint other) {
            Vector2d min = new Vector2d(Double.MAX_VALUE);
            Vector2d max = new Vector2d(-Double.MAX_VALUE);
            for (Vector2d corner : other.corners()) {
                Vector2d local = box.local(corner.x, corner.y);
                min.min(local);
                max.max(local);
            }
            return min.x >= box.shape.left
                    || max.x <= -box.shape.right
                    || min.y >= box.shape.front
                    || max.y <= -box.shape.rear;
        }

        private Vector2d[] corners() {
            return new Vector2d[] {
                world(this.shape.left, this.shape.front),
                world(this.shape.left, -this.shape.rear),
                world(-this.shape.right, this.shape.front),
                world(-this.shape.right, -this.shape.rear)
            };
        }

        /** From (left, forwards) to (x, z). */
        private Vector2d world(double left, double forwards) {
            double sin = Math.sin(Math.toRadians(this.yaw));
            double cos = Math.cos(Math.toRadians(this.yaw));
            return new Vector2d(this.x + left * cos - forwards * sin, this.z + left * sin + forwards * cos);
        }

        /** From (x, z) to (left, forwards). */
        private Vector2d local(double px, double pz) {
            double sin = Math.sin(Math.toRadians(this.yaw));
            double cos = Math.cos(Math.toRadians(this.yaw));
            double dx = px - this.x;
            double dz = pz - this.z;
            return new Vector2d(dx * cos + dz * sin, dz * cos - dx * sin);
        }
    }
}
