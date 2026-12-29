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
package de.datenente.cyberente.space.suit.bench;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.datenente.cyberente.space.suit.SuitConfig;
import de.datenente.cyberente.space.suit.modules.SuitModule;
import de.datenente.cyberente.space.upgrades.Price;
import de.datenente.cyberente.utils.configuration.JsonFiles;
import java.util.logging.Logger;
import org.junit.jupiter.api.Test;

class SuitPricesTest {

    private static final Logger LOGGER = Logger.getLogger(SuitPricesTest.class.getName());
    private static final JsonObject BUNDLED =
            JsonFiles.resource(SuitPrices.class, SuitConfig.FILE_NAME, LOGGER).orElseThrow();

    private static SuitPrices read(String json) {
        return SuitPrices.read(JsonParser.parseString(json).getAsJsonObject(), BUNDLED, LOGGER);
    }

    @Test
    void everyLevelCostsMoreThanTheOneBefore() {
        SuitPrices prices = SuitPrices.read(BUNDLED, BUNDLED, LOGGER);
        for (SuitModule module : SuitModule.values()) {
            assertTrue(BUNDLED.getAsJsonObject("modules").has(module.id()), module.id());
            for (int level = 2; level <= SuitModule.MAX_LEVEL; level++) {
                Price before = prices.price(module, level - 1);
                Price price = prices.price(module, level);
                assertTrue(price.coins() > before.coins(), module.id());
                assertTrue(price.crystals() > before.crystals(), module.id());
                assertTrue(price.ore() > before.ore(), module.id());
            }
        }
    }

    @Test
    void ownPricesCount() {
        SuitPrices prices = read("""
                {"modules": {"magnet": [{"coins": 1}, {"coins": 2, "ore": 3}, {"crystals": 4}]}}""");
        assertEquals(new Price(1, 0, 0), prices.price(SuitModule.MAGNET, 1));
        assertEquals(new Price(2, 0, 3), prices.price(SuitModule.MAGNET, 2));
        assertEquals(new Price(0, 4, 0), prices.price(SuitModule.MAGNET, 3));
    }

    @Test
    void mistakesLeadToTheBundledPrice() {
        SuitPrices bundled = SuitPrices.read(BUNDLED, BUNDLED, LOGGER);
        for (String mistake : new String[] {
            "{}",
            "{\"modules\": 3}",
            "{\"modules\": {\"magnet\": []}}",
            "{\"modules\": {\"magnet\": [{\"coins\": 1}, null, {\"coins\": 1}]}}",
            "{\"modules\": {\"magnet\": [{\"coins\": 1}, {\"coins\": -1}, {\"coins\": 1}]}}",
        }) {
            assertEquals(bundled, read(mistake), mistake);
        }
    }
}
