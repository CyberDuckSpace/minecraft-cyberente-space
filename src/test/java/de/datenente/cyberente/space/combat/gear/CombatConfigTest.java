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
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class CombatConfigTest {

    private final List<String> warnings = new ArrayList<>();
    private final Logger logger = Logger.getAnonymousLogger();

    @BeforeEach
    void listen() {
        this.logger.setUseParentHandlers(false);
        this.logger.addHandler(new Handler() {
            @Override
            public void publish(LogRecord log) {
                CombatConfigTest.this.warnings.add(log.getMessage());
            }

            @Override
            public void flush() {}

            @Override
            public void close() {}
        });
    }

    private CombatConfig read(String json) {
        return CombatConfig.read(JsonParser.parseString(json).getAsJsonObject(), this.logger);
    }

    @Test
    void theBundledValuesAreBetterThanTheNormalItems(@TempDir Path folder) {
        CombatConfig config = CombatConfig.load(folder, this.logger);
        assertTrue(Files.exists(folder.resolve(CombatConfig.FILE_NAME)));
        assertTrue(config.blade().damage() > 6 && config.blade().push() > BladeListener.USUAL_PUSH);
        assertTrue(config.shieldDurability() > 336);
        assertTrue(config.ration().food() > 8 && config.ration().saturation() > 12.8);
        assertEquals(List.of(), this.warnings);
    }

    @Test
    void aMistakeIsLoggedAndTheUsualValueCounts() {
        CombatConfig config = read("{\"medKit\": {\"heal\": 4, \"cooldownSeconds\": 0}}");
        assertEquals(new CombatConfig.MedKit(4, 30), config.medKit());
        assertEquals(600, config.medKit().cooldownTicks());
        assertEquals(1, this.warnings.size(), this.warnings.toString());
    }

    @Test
    void theCarKeepsAPartOfTheDamageAway() {
        assertEquals(5, new CombatConfig.ArmoredCar(50, 5, 5).reduce(10), 1e-9);
        assertEquals(10, new CombatConfig.ArmoredCar(0, 5, 5).reduce(10), 1e-9);
        assertEquals(0, new CombatConfig.ArmoredCar(100, 5, 5).reduce(10), 1e-9);
    }

    @Test
    void theTextsHaveNoNeedlessZeros() {
        assertEquals("5", CombatItems.hearts(10));
        assertEquals("2.5", CombatItems.hearts(5));
        assertEquals(1, MedKitListener.seconds(1));
        assertEquals(30, MedKitListener.seconds(600));
    }
}
