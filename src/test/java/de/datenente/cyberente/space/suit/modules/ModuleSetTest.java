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
package de.datenente.cyberente.space.suit.modules;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** How it is saved in the item is tested on a server: {@code SuitChecks}. */
class ModuleSetTest {

    @Test
    void anotherLevelTakesThePlaceOfTheOldOne() {
        ModuleSet modules = ModuleSet.NONE
                .with(SuitModule.SPEED, 1)
                .with(SuitModule.MINING, 2)
                .with(SuitModule.SPEED, 3);
        assertEquals(2, modules.size());
        assertEquals(3, modules.level(SuitModule.SPEED));
        assertEquals(0, modules.level(SuitModule.MAGNET));
    }

    @Test
    void switchingKeepsTheLevel() {
        ModuleSet off = ModuleSet.NONE.with(SuitModule.SHIELD, 2).switched(SuitModule.SHIELD, false);
        assertFalse(off.find(SuitModule.SHIELD).orElseThrow().isOn());
        assertEquals(2, off.level(SuitModule.SHIELD));
        assertTrue(off.switched(SuitModule.SHIELD, true)
                .find(SuitModule.SHIELD)
                .orElseThrow()
                .isOn());
        assertEquals(ModuleSet.NONE, ModuleSet.NONE.switched(SuitModule.SHIELD, true));
    }

    @Test
    void whatIsSwitchedOffStaysOffWhenItGetsBetter() {
        ModuleSet off = ModuleSet.NONE.with(SuitModule.SHIELD, 1).switched(SuitModule.SHIELD, false);
        assertEquals(
                new ModuleSet.Installed(2, false),
                off.raised(SuitModule.SHIELD, 2).find(SuitModule.SHIELD).orElseThrow());
        assertEquals(ModuleSet.NONE, ModuleSet.NONE.raised(SuitModule.SHIELD, 2), "not there");
    }

    @Test
    void removedModulesAreGone() {
        ModuleSet modules = ModuleSet.NONE.with(SuitModule.AIR, 1);
        assertEquals(ModuleSet.NONE, modules.without(SuitModule.AIR));
        assertEquals(1, modules.size());
    }
}
