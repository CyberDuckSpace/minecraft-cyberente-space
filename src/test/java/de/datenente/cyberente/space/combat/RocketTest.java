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
package de.datenente.cyberente.space.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class RocketTest {
    @Test
    void theBlastGetsWeakerWithTheDistance() {
        assertEquals(Rocket.DAMAGE, Rocket.damageAt(0));
        assertEquals(10, Rocket.damageAt(Rocket.BLAST_RADIUS / 2));
        assertEquals(Rocket.EDGE_DAMAGE, Rocket.damageAt(Rocket.BLAST_RADIUS));
        assertEquals(0, Rocket.damageAt(Rocket.BLAST_RADIUS + 0.01));
    }

    /** As v.step in the attachable: floor(degrees / 4), 13 is level, two digits. */
    @Test
    void bedrockLearnsHowSteepItFlies() {
        assertEquals(13, step(0));
        assertEquals(14, step(7.5f), "down");
        assertEquals(7, step(-45), "up");
        assertEquals(1, step(-90));
        assertEquals(24, step(90));
        assertTrue(RocketBody.signal(90) < 100);
    }

    private static int step(float pitch) {
        return (int) Math.floor(RocketBody.signal(pitch) / 4);
    }
}
