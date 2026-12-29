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

import static org.junit.jupiter.api.Assertions.assertEquals;

import de.datenente.cyberente.space.suit.effects.AttributeModules.Change;
import de.datenente.cyberente.space.suit.effects.AttributeModules.Gain;
import de.datenente.cyberente.space.suit.effects.Worn.Power;
import de.datenente.cyberente.space.suit.improvements.Improvement;
import de.datenente.cyberente.space.suit.modules.SuitModule;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class WornTest {

    private static Worn worn(SuitModule module, int level, double effect) {
        return new Worn(Map.of(module, new Power(level, effect)), Map.of());
    }

    @Test
    void weakArmorHasASmallerShield() {
        assertEquals(12, Shield.points(worn(SuitModule.SHIELD, 3, 1)), 1e-9);
        assertEquals(3.6, Shield.points(worn(SuitModule.SHIELD, 3, 0.3)), 1e-9);
        assertEquals(1, Shield.points(worn(SuitModule.SHIELD, 1, 0.15)), 1e-9);
        assertEquals(0, Shield.points(Worn.NOTHING));
    }

    @Test
    void modulesWorkAsStrongAsTheMaterial() {
        Change speed = new Change(SuitModule.SPEED, null, null, List.of(0.1, 0.2, 0.3));
        assertEquals(0.3, speed.amount(worn(SuitModule.SPEED, 3, 1)), 1e-9);
        assertEquals(0.12, speed.amount(worn(SuitModule.SPEED, 2, 0.6)), 1e-9);
        assertEquals(0, speed.amount(Worn.NOTHING));
    }

    @Test
    void improvementsArePercentOfTheAttribute() {
        Gain speed = new Gain(Improvement.SPEED, null, null, 0.01);
        assertEquals(0.12, speed.amount(new Worn(Map.of(), Map.of(Improvement.SPEED, 12.0))), 1e-9);
        assertEquals(0, speed.amount(Worn.NOTHING));
    }
}
