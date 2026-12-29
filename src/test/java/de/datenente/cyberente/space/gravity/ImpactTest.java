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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.datenente.cyberente.space.upgrades.GravityPower;
import org.bukkit.util.Vector;
import org.junit.jupiter.api.Test;

/** What hurts a flung monster, and which ones are too heavy. */
class ImpactTest {

    @Test
    void onlyLostSpeedHurts() {
        Vector fling = new Vector(Impact.FLING_SPEED, 0, 0);
        assertEquals(0, Impact.damage(fling, fling));
        assertEquals(Impact.MAX_DAMAGE, Impact.damage(fling, new Vector()), 1e-9);
        assertEquals(Impact.MAX_DAMAGE / 2, Impact.damage(fling, new Vector(Impact.FLING_SPEED / 2, 0, 0)), 1e-9);
    }

    @Test
    void aStepOrASoftLandingDoesNotHurt() {
        assertEquals(0, Impact.damage(new Vector(0.5, -0.2, 0), new Vector(0.5, 0, 0)));
        assertTrue(Impact.damage(new Vector(0.5, -0.5, 0), new Vector(0.5, 0, 0)) > 0);
    }

    @Test
    void nothingHurtsMoreThanTheMost() {
        assertEquals(Impact.MAX_DAMAGE, Impact.damage(new Vector(9, 0, 0), new Vector()));
    }

    @Test
    void hoglinsAndEndermenFitRavagersDoNot() {
        double usual = GravityPower.USUAL.size();
        assertFalse(HeldMobs.isTooBig(1.3964844, 1.4, usual));
        assertFalse(HeldMobs.isTooBig(0.6, 2.9, usual));
        assertTrue(HeldMobs.isTooBig(1.95, 2.2, usual));
        assertFalse(HeldMobs.isTooBig(1.95, 2.2, 2), "with a better laser");
        assertTrue(HeldMobs.isTooBig(4, 4, 5));
    }
}
