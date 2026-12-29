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
package de.datenente.cyberente.space.suit.effects;

/** What the points of {@link de.datenente.cyberente.space.suit.improvements.Improvement#PROTECTION} of all parts become. */
final class ArmorPoints {

    /** The game counts no more than 30 points of armor, and a suit of netherite has 20 by itself. */
    private static final double ARMOR_ROOM = 10;

    /** What finds no room as armor counts as toughness: level 7 of all parts reaches its limit of 20. */
    private static final double TOUGHNESS_PER_POINT = 2;

    private ArmorPoints() {}

    static double armor(double points) {
        return Math.min(points, ARMOR_ROOM);
    }

    static double toughness(double points) {
        return Math.max(0, points - ARMOR_ROOM) * TOUGHNESS_PER_POINT;
    }
}
