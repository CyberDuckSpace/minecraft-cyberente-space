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
package de.datenente.cyberente.space.compass;

/** The points of the compass, for everybody who reads the way instead of looking at a needle. */
public enum Direction {
    NORTH("compass.direction.north"),
    NORTH_EAST("compass.direction.north-east"),
    EAST("compass.direction.east"),
    SOUTH_EAST("compass.direction.south-east"),
    SOUTH("compass.direction.south"),
    SOUTH_WEST("compass.direction.south-west"),
    WEST("compass.direction.west"),
    NORTH_WEST("compass.direction.north-west");

    private static final double DEGREES = 360.0 / values().length;

    private final String nameKey;

    Direction(String nameKey) {
        this.nameKey = nameKey;
    }

    public String nameKey() {
        return this.nameKey;
    }

    /**
     * @param x blocks to the east
     * @param z blocks to the south
     */
    public static Direction of(double x, double z) {
        double degrees = Math.toDegrees(Math.atan2(x, -z));
        return values()[Math.floorMod(Math.round(degrees / DEGREES), values().length)];
    }

    /** Where something with this yaw looks. */
    public static Direction ofYaw(float yaw) {
        double radians = Math.toRadians(yaw);
        return of(-Math.sin(radians), Math.cos(radians));
    }
}
