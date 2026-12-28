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
package de.datenente.cyberente.space.gravity;

import java.util.List;
import java.util.function.Predicate;
import org.bukkit.util.Vector;

/**
 * How a box moves towards a place without going through anything: it slides along walls and rises over what is in its way.
 * Positions are the middle of its bottom. No tick is longer than a block, so nothing is skipped.
 */
final class HeavyMotion {

    /** Blocks per tick without a laser, down to the ground. */
    static final double SINKING = 0.3;

    /** Blocks per tick up a wall. */
    static final double CLIMBING = 0.25;

    /** This high it looks for a way over something. */
    private static final double STEP = 1.05;

    private static final double NOTHING = 1.0E-4;

    private HeavyMotion() {}

    /**
     * @param speed blocks per tick
     * @param isFree whether the box can be there
     * @return where it is afterwards
     */
    static Vector towards(Vector from, Vector target, double speed, Predicate<Vector> isFree) {
        Vector way = target.clone().subtract(from);
        double length = way.length();
        if (length < NOTHING) return from;
        if (length > speed) way.multiply(speed / length);
        Vector there = from.clone().add(way);
        if (isFree.test(there)) return there;

        boolean isBlocked = Math.hypot(way.getX(), way.getZ()) > NOTHING
                && !isFree.test(from.clone().add(new Vector(way.getX(), 0, way.getZ())));
        // Before sliding: beside a slope it could slide a little for ever and never get up
        if (isBlocked) {
            Vector over = from.clone().add(new Vector(way.getX(), STEP, way.getZ()));
            Vector raised = from.clone().add(new Vector(0, CLIMBING, 0));
            if (isFree.test(over) && isFree.test(raised)) return raised;
        }

        Vector slid = from;
        for (Vector part : List.of(new Vector(way.getX(), 0, 0), new Vector(0, 0, way.getZ()))) {
            Vector next = slid.clone().add(part);
            if (part.length() > NOTHING && isFree.test(next)) slid = next;
        }
        Vector high = slid.clone().add(new Vector(0, way.getY(), 0));
        return Math.abs(way.getY()) > NOTHING && isFree.test(high) ? high : slid;
    }

    /** One tick down; the last piece is shorter. The same place if it lies on something. */
    static Vector sink(Vector from, Predicate<Vector> isFree) {
        for (double step = SINKING; step > 0.01; step /= 2) {
            Vector next = from.clone().subtract(new Vector(0, step, 0));
            if (isFree.test(next)) return next;
        }
        return from;
    }
}
