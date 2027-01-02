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
package de.datenente.cyberente.space.lobby;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.datenente.cyberente.space.lobby.FallCount.Help;
import org.junit.jupiter.api.Test;

class FallCountTest {

    private final FallCount falls = new FallCount();

    @Test
    void twiceThrownThenTeleportedThenToTheSpawn() {
        assertEquals(Help.THROW, this.falls.fall(0));
        this.falls.arrive(3_000);
        assertEquals(Help.THROW, this.falls.fall(10_000));
        // Never touched the ground
        assertEquals(Help.TELEPORT, this.falls.fall(13_000));
        this.falls.arrive(13_000);
        assertEquals(Help.SPAWN, this.falls.fall(20_000));
    }

    @Test
    void halfAMinuteOnTheStationForgetsThem() {
        this.falls.fall(0);
        this.falls.fall(5_000);
        this.falls.arrive(8_000);
        this.falls.arrive(37_000);
        assertEquals(Help.THROW, this.falls.fall(8_000 + FallCount.FORGET_AFTER));
        assertEquals(Help.THROW, this.falls.fall(60_000));
        assertEquals(Help.TELEPORT, this.falls.fall(62_000));
    }

    @Test
    void outsideRightAfterAThrowIsTheSameFall() {
        assertFalse(this.falls.isSameFall(0));
        this.falls.fall(5_000);
        assertTrue(this.falls.isSameFall(5_000 + FallCount.PATIENCE - 1));
        assertFalse(this.falls.isSameFall(5_000 + FallCount.PATIENCE));
    }
}
