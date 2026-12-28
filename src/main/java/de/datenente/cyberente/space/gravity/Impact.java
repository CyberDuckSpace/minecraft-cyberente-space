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

import org.bukkit.util.Vector;

/** How much a flung monster is hurt where it hits something. 2 damage = 1 heart. */
final class Impact {

    /** Blocks per tick when it leaves the laser. */
    static final double FLING_SPEED = 1.6;

    /** Six hearts. */
    static final double MAX_DAMAGE = 12;

    /** Blocks per tick it can lose without harm: steps and landing softly. */
    static final double SOFT = 0.3;

    private static final double DAMAGE_PER_SPEED = MAX_DAMAGE / FLING_SPEED;

    private Impact() {}

    /**
     * @param speed with which it wanted to move in a tick
     * @param moved how far it came
     */
    static double damage(Vector speed, Vector moved) {
        double lost = speed.distance(moved);
        return lost < SOFT ? 0 : Math.min(lost * DAMAGE_PER_SPEED, MAX_DAMAGE);
    }
}
