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
package de.datenente.cyberente.space.defense;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class LaserBatteryTest {

    private final LaserData fresh = new LaserData(UUID.randomUUID(), Set.of("monsters"), 0);
    private final LaserBattery battery = new LaserBattery(() -> true, 200, 50);

    @Test
    void eachShotCosts() {
        LaserData laser = this.fresh;
        assertEquals(100, this.battery.percent(laser));
        for (int shot = 0; shot < 199; shot++) laser = this.battery.used(laser);
        assertEquals(1, this.battery.percent(laser));
        assertFalse(this.battery.isEmpty(laser));
        laser = this.battery.used(laser);
        assertTrue(this.battery.isEmpty(laser));
        assertEquals(0, this.battery.percent(laser));
    }

    @Test
    void aCellChargesAPart() {
        LaserData empty = this.fresh.withShots(200);
        assertEquals(50, this.battery.percent(this.battery.charged(empty)));
        assertEquals(100, this.battery.percent(this.battery.charged(this.fresh.withShots(20))));
    }

    @Test
    void withoutBatteriesItShootsWithoutEnd() {
        LaserBattery off = new LaserBattery(() -> false, 200, 50);
        assertEquals(0, off.used(this.fresh).shots());
        assertFalse(off.isEmpty(this.fresh.withShots(500)));
    }

    @Test
    void targetsAreSwitchedOneByOne() {
        LaserData both = this.fresh.switched("players");
        assertEquals(Set.of("monsters", "players"), both.targets());
        assertEquals(Set.of("players"), both.switched("monsters").targets());
    }
}
