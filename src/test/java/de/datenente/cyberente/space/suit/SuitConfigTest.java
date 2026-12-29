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
package de.datenente.cyberente.space.suit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.datenente.cyberente.space.suit.SuitRules.Grade;
import de.datenente.cyberente.space.suit.improvements.Improvement;
import de.datenente.cyberente.space.suit.modules.SuitModule;
import de.datenente.cyberente.space.upgrades.Price;
import de.datenente.cyberente.space.upgrades.Upgradable;
import de.datenente.cyberente.utils.configuration.JsonFiles;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.logging.Logger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SuitConfigTest {

    private final Logger logger = mock();

    @TempDir
    private Path folder;

    private SuitConfig load(String json) throws Exception {
        Files.writeString(this.folder.resolve(SuitConfig.FILE_NAME), json);
        return SuitConfig.load(this.folder, this.logger);
    }

    @Test
    void theTemplateHasNoMistakes() {
        SuitConfig config = SuitConfig.load(this.folder, this.logger);
        verify(this.logger, never()).warning(anyString());
        assertEquals(
                List.of(15, 30, 45, 60, 80, 100),
                Arrays.stream(SuitMaterial.values())
                        .map(material -> config.materials().get(material).effectPercent())
                        .toList());
        assertEquals(
                List.of(1, 1, 1, 2, 2, 3),
                Arrays.stream(SuitMaterial.values())
                        .map(material -> config.materials().get(material).slots())
                        .toList());
        for (Improvement improvement : Improvement.values()) {
            assertEquals(
                    List.of(150L, 400L, 1000L),
                    config.improvements().get(improvement).prices().stream()
                            .map(Price::coins)
                            .toList());
        }
    }

    @Test
    void theWindowHasRoomForAllOfAPart() {
        for (SuitPiece piece : SuitPiece.values()) {
            assertTrue(Improvement.of(piece).size() <= Upgradable.MAX_UPGRADES);
            assertTrue(SuitModule.of(piece).size() <= SuitModule.MAX_SLOTS);
        }
    }

    /** The file of a server from before keeps its prices and gets the rest. */
    @Test
    void anOldFileGetsTheNewParts() throws Exception {
        SuitConfig config = load("""
                {"modules": {"magnet": [{"coins": 1}, {"coins": 2}, {"coins": 3}]}}""");
        assertEquals(2, config.modules().price(SuitModule.MAGNET, 2).coins());
        assertEquals(new Grade(60, 2), config.materials().get(SuitMaterial.IRON));
        JsonObject written = JsonParser.parseString(Files.readString(this.folder.resolve(SuitConfig.FILE_NAME)))
                .getAsJsonObject();
        assertTrue(written.has("materials") && written.has("improvements"));
        assertEquals(1, written.getAsJsonObject("modules").size());
    }

    @Test
    void anOldFileGetsTheResinOnce() throws Exception {
        String old = """
                {"modules": {
                  "air": [{"coins": 30, "crystals": 4, "ore": 0}, {"coins": 60, "crystals": 6, "ore": 2},
                          {"coins": 120, "crystals": 8, "ore": 6}],
                  "scanner": [{"coins": 60, "crystals": 6, "ore": 0}, {"coins": 120, "crystals": 8, "ore": 6},
                              {"coins": 999, "crystals": 12, "ore": 12}]}}""";
        SuitConfig config = load(old);
        assertEquals(6, config.modules().price(SuitModule.AIR, 3).resin());
        assertEquals(0, config.modules().price(SuitModule.AIR, 2).resin());
        assertEquals(0, config.modules().price(SuitModule.SCANNER, 3).resin(), "the price of the admin");

        String written = Files.readString(this.folder.resolve(SuitConfig.FILE_NAME));
        config = load(written.replace(",\n        \"resin\": 6", ""));
        assertEquals(0, config.modules().price(SuitModule.AIR, 3).resin(), "he does not want it");
    }

    @Test
    void wrongValuesAreTheUsualOnes() throws Exception {
        JsonObject json = JsonFiles.resource(SuitConfig.class, SuitConfig.FILE_NAME, this.logger)
                .orElseThrow();
        JsonObject iron = json.getAsJsonObject("materials").getAsJsonObject("iron");
        iron.addProperty("slots", 9);
        iron.addProperty("effectPercent", 50);
        json.getAsJsonObject("improvements").getAsJsonObject("speed").addProperty("perLevel", "fast");
        SuitConfig config = load(json.toString());
        assertEquals(new Grade(50, 2), config.materials().get(SuitMaterial.IRON));
        assertEquals(4, config.improvements().get(Improvement.SPEED).perLevel());
    }

    // region Rules
    private final AtomicBoolean combat = new AtomicBoolean(true);

    private SuitRules rules() {
        return SuitConfig.load(this.folder, this.logger).rules(this.combat::get);
    }

    @Test
    void theMaterialDecidesHowStrongItIs() {
        SuitRules rules = rules();
        assertEquals(12, rules.value(Improvement.LASER_PROTECTION, SuitMaterial.NETHERITE, 3), 1e-9);
        assertEquals(1.8, rules.value(Improvement.LASER_PROTECTION, SuitMaterial.LEATHER, 3), 1e-9);
        assertEquals(0.3, rules.effect(SuitMaterial.CHAIN), 1e-9);
        assertEquals(2, rules.slots(SuitMaterial.IRON));
    }

    @Test
    void switchedOffEverythingIsAsBefore() {
        SuitRules rules = rules();
        this.combat.set(false);
        for (SuitMaterial material : SuitMaterial.values()) {
            assertEquals(1, rules.effect(material));
            assertEquals(material.slots(), rules.slots(material));
            assertEquals(0, rules.value(Improvement.PROTECTION, material, 3));
        }
    }

    @Test
    void nobodyIsSafeFromLasers() {
        assertEquals(1, SuitRules.laserShare(0));
        assertEquals(0.52, SuitRules.laserShare(48), 1e-9);
        assertEquals(0.2, SuitRules.laserShare(400), 1e-9);
    }
    // endregion
}
