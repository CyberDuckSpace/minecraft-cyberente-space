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
package de.datenente.cyberente.space.battery;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.datenente.cyberente.space.battery.BatteryConfig.Usage;
import de.datenente.cyberente.space.upgrades.Price;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.logging.Logger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class BatteryConfigTest {

    private static final Price FREE = new Price(0, 0, 0);

    /** What Vega gives for a moon crystal. */
    private static final int CRYSTAL_COINS = 5;

    private final Logger logger = mock();

    private BatteryConfig read(String json) {
        return BatteryConfig.read(JsonParser.parseString(json).getAsJsonObject(), this.logger);
    }

    @Test
    void theBundledFileHasEveryDevice(@TempDir Path folder) {
        BatteryConfig config = BatteryConfig.load(folder, this.logger);
        assertTrue(Files.exists(folder.resolve(BatteryConfig.FILE_NAME)));
        for (DeviceKind kind : DeviceKind.values()) {
            Usage usage = config.usage(kind);
            assertTrue(usage.perCharge() > 0, kind + " has no battery");
            // It is charged many times before it has to be repaired
            if (!kind.hasDurability())
                assertTrue(usage.untilWorn() >= 10 * usage.perCharge(), kind + " is worn too soon");
        }
        verify(this.logger, never()).warning(anyString());
    }

    /** Else one of the two ways would only be there for those who do not count. */
    @Test
    void bothWaysToPayForARepairCostTheSame() {
        BatteryConfig config = read("{}");
        for (DeviceKind kind : DeviceKind.values()) {
            Price price = config.repair(kind);
            assertTrue(price.coins() > 0, kind + " is repaired for free");
            assertEquals(price.coins(), price.crystals() * CRYSTAL_COINS, kind.id());
        }
    }

    @Test
    void padAndCellCanBeChosen() {
        BatteryConfig config = read("{\"padSecondsForFullCharge\": 30, \"cellPercent\": 50}");
        assertEquals(30, config.padSeconds());
        assertEquals(50, config.cellPercent());
    }

    @Test
    void aMistakeIsLoggedAndTheUsualValueCounts() {
        BatteryConfig config = read(
                "{\"devices\": {\"laser_gun\": {\"usesPerCharge\": 0, \"usesUntilWorn\": 500}}, \"warnBelowPercent\": 30}");
        assertEquals(new Usage(300, 500, new Price(40, 8, 0)), config.usage(DeviceKind.LASER_GUN));
        assertEquals(read("{}").usage(DeviceKind.JETPACK), config.usage(DeviceKind.JETPACK));
        assertEquals(30, config.warnBelow());
        verify(this.logger).warning(anyString());
    }

    @Test
    void useIsCountedInPercentOrPoints() {
        assertEquals(1, new Usage(100, 0, FREE).drain(1), 1e-9);
        assertEquals(0.5, new Usage(10, 0, FREE).drain(0.05), 1e-9);
        assertEquals(2, new Usage(1, 50, FREE).wear(DeviceKind.LASER_GUN, 1), 1e-9);
        assertEquals(0.5, new Usage(1, 2, FREE).wear(DeviceKind.JETPACK, 1), 1e-9, "points of durability");
        assertEquals(0, new Usage(1, 0, FREE).wear(DeviceKind.LASER_GUN, 1000), "never");
    }

    @Test
    void anEmptyFileIsAsTheBundledOne() {
        assertEquals(BatteryConfig.read(new JsonObject(), this.logger), read("{\"devices\": {}}"));
    }
}
