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
package de.datenente.cyberente.space.moon.meteor;

/**
 * How hard a meteoroid hits.
 *
 * @param damage right at the impact (half hearts), less further out
 * @param radius nobody is hurt further away (blocks)
 * @param size of the rock (blocks)
 * @param maxCrater the largest radius of its crater (blocks)
 */
public record MeteorPower(double damage, double radius, float size, int maxCrater) {

    /** The usual one: two hearts. */
    public static final MeteorPower LIGHT = new MeteorPower(4, 6, 1.8f, 5);

    private static final float HEAVY_SIZE = 3.2f;
    private static final int HEAVY_CRATER = 7;

    public static MeteorPower heavy(double damage, double radius) {
        return new MeteorPower(damage, radius, HEAVY_SIZE, HEAVY_CRATER);
    }

    /** It looks the same but hurts nobody. */
    MeteorPower harmless() {
        return new MeteorPower(0, this.radius, this.size, this.maxCrater);
    }

    double damage(double distance) {
        return Math.max(0, this.damage * (1 - distance / this.radius));
    }

    /** Animals are too slow to get away, and the cows of a mission have to live: never more than from a light one. */
    double damageToAnimals(double distance) {
        return Math.min(damage(distance), LIGHT.damage(distance));
    }
}
