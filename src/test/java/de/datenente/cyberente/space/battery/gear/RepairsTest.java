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
package de.datenente.cyberente.space.battery.gear;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import de.datenente.cyberente.space.battery.BatteryConfig;
import de.datenente.cyberente.space.battery.DeviceKind;
import de.datenente.cyberente.space.battery.gear.Repairs.Paid;
import de.datenente.cyberente.space.battery.gear.Repairs.Way;
import de.datenente.cyberente.space.upgrades.Price;
import org.junit.jupiter.api.Test;

class RepairsTest {

    private final BatteryConfig config = mock();
    private final Repairs repairs = new Repairs(mock(), this.config, mock(), mock(), () -> true);

    private Price price(int percent, Way way) {
        when(this.config.repair(any())).thenReturn(new Price(150, 30, 0, 2));
        return this.repairs.price(new Paid(DeviceKind.LASER_RIFLE, percent), way);
    }

    @Test
    void itCostsTheShareThatIsWorn() {
        assertEquals(new Price(150, 0, 0), price(100, Way.COINS));
        assertEquals(new Price(75, 0, 0), price(50, Way.COINS));
        assertEquals(new Price(0, 15, 0, 1), price(50, Way.MATERIAL));
    }

    /** Many small repairs are never cheaper than a big one. */
    @Test
    void aSmallOneIsNotFree() {
        assertEquals(new Price(2, 0, 0), price(1, Way.COINS));
        assertEquals(new Price(0, 1, 0, 1), price(1, Way.MATERIAL));
    }
}
