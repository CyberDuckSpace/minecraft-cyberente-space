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
package de.datenente.cyberente.space.combat.gear;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.bukkit.util.Vector;
import org.junit.jupiter.api.Test;

class BladeListenerTest {

    private static final double SPEED = 1.2;

    @Test
    void theTargetFliesAwayInTheSameDirectionButFaster() {
        Vector velocity = new Vector(0.1, 0, 0);
        Vector after = velocity.clone().add(BladeListener.stronger(velocity, new Vector(0.2, 0.4, 0.4), SPEED));
        assertEquals(0.4, after.getY(), 1e-9);
        assertEquals(0.3 / 0.4, after.getX() / after.getZ(), 1e-9);
        assertEquals(SPEED, after.setY(0).length(), 1e-9);
    }

    /** A sprint pushes a second time. */
    @Test
    void pushingTwiceIsNotTwiceAsFar() {
        Vector fast = new Vector(0, 0, SPEED);
        Vector more = new Vector(0, 0, 0.1);
        assertEquals(more, BladeListener.stronger(fast, more, SPEED));
    }

    @Test
    void withoutADirectionNothingChanges() {
        Vector up = new Vector(0, 0.4, 0);
        assertEquals(up, BladeListener.stronger(new Vector(), up, SPEED));
    }
}
