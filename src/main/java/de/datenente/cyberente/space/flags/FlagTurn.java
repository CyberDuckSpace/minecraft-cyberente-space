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
package de.datenente.cyberente.space.flags;

import java.util.List;

/**
 * Which way a flag points at the moment (pure math, no Bukkit dependency). It turns around its mast at a limited speed,
 * so it never jumps, and around blocks instead of through them if one way is free.
 */
final class FlagTurn {

    /** Much faster than the wind changes: only for the way back, or to the wind when the flag may turn again. */
    static final double MAX_SPEED = Math.toRadians(20);

    /**
     * A column of blocks in reach of the cloth.
     *
     * @param x distance from the mast in blocks (east)
     * @param z distance from the mast in blocks (south)
     */
    record Obstacle(int x, int z) {

        /** Whether the cloth touches the column on its way from {@code start}, turning by {@code by}. */
        boolean isInWay(double start, double by) {
            if (this.x == 0 && this.z == 0) return true;
            double middle = Math.atan2(-this.z, this.x);
            double half = 0;
            for (double cornerX : new double[] {this.x - 0.5, this.x + 0.5}) {
                for (double cornerZ : new double[] {this.z - 0.5, this.z + 0.5}) {
                    half = Math.max(half, Math.abs(wrap(Math.atan2(-cornerZ, cornerX) - middle)));
                }
            }
            double from = Math.min(by, 0) - half;
            double to = Math.max(by, 0) + half;
            double distance = wrap(middle - start);
            return isBetween(distance, from, to)
                    || isBetween(distance + 2 * Math.PI, from, to)
                    || isBetween(distance - 2 * Math.PI, from, to);
        }

        private static boolean isBetween(double value, double from, double to) {
            return value > from && value < to;
        }
    }

    private final double home;
    private final double homeOffset;

    private double angle;
    private List<Obstacle> obstacles = List.of();

    /**
     * @param home where the flag points as it was placed ({@link FlagData#baseAngle()}), along the edges of its block
     * @param homeOffset where the cloth starts there ({@link FlagMount#offset()})
     */
    FlagTurn(double home, double homeOffset) {
        this.home = home;
        this.homeOffset = homeOffset;
        this.angle = home;
    }

    double home() {
        return this.home;
    }

    double angle() {
        return this.angle;
    }

    boolean isHome() {
        return this.angle == this.home;
    }

    /**
     * Distance of the first column from the middle of the mast. Masts are square: the cloth goes around them in a square
     * as well, so it is never deeper in the mast than it was placed.
     */
    double offset() {
        double side = Math.max(Math.abs(Math.cos(this.angle)), Math.abs(Math.sin(this.angle)));
        return this.homeOffset / side;
    }

    /** The largest {@link #offset()} in any direction. */
    double maxOffset() {
        return this.homeOffset * Math.sqrt(2);
    }

    void obstacles(List<Obstacle> obstacles) {
        this.obstacles = List.copyOf(obstacles);
    }

    /** Only a flag with nothing around it goes with the wind. */
    double target(double wind) {
        return this.obstacles.isEmpty() ? wind : this.home;
    }

    /** Points there at once; for a flag that nobody sees. */
    void jump(double target) {
        this.angle = target;
    }

    /** Turns towards the target for this long. */
    void turn(double target, double seconds) {
        double way = way(target);
        double step = MAX_SPEED * seconds;
        this.angle = Math.abs(way) <= step ? target : this.angle + Math.copySign(step, way);
    }

    private double way(double target) {
        double shorter = wrap(target - this.angle);
        double longer = shorter - Math.copySign(2 * Math.PI, shorter);
        return !isFree(shorter) && isFree(longer) ? longer : shorter;
    }

    private boolean isFree(double way) {
        return this.obstacles.stream().noneMatch(obstacle -> obstacle.isInWay(this.angle, way));
    }

    /** The same direction between −π and π. */
    static double wrap(double angle) {
        return Math.IEEEremainder(angle, 2 * Math.PI);
    }
}
