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
package de.datenente.cyberente.space.flags;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.datenente.cyberente.space.features.Feature;
import de.datenente.cyberente.space.features.Features;
import de.datenente.cyberente.space.features.SpaceConfig;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.logging.Logger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class FlagTakeoverTest {

    static final Logger LOGGER = Logger.getLogger(FlagTakeoverTest.class.getName());

    static final String LIMITS = "\"flags\": {\"maxPerChunk\": 3, \"maxLength\": 12.5}";

    @TempDir
    Path plugins;

    Path old;
    Path space;

    @BeforeEach
    void folders() throws IOException {
        this.old = Files.createDirectory(this.plugins.resolve(FlagTakeover.CYBERENTE_FOLDER));
        this.space = Files.createDirectory(this.plugins.resolve("CyberEnte-Space"));
    }

    void cyberEnte(String config) throws IOException {
        Files.writeString(this.old.resolve("config.json"), config);
    }

    /** A start of the server. */
    Features start() {
        Features features = new Features(new SpaceConfig(LOGGER, this.space));
        new FlagTakeover(LOGGER, this.space).run(features);
        return features;
    }

    FlagSettings settings() {
        return new FlagSettings(LOGGER, this.space);
    }

    @Test
    void theSwitchAndTheLimitsAreTaken() throws IOException {
        cyberEnte("{\"features\": {\"flags\": true}, " + LIMITS + "}");
        assertTrue(start().isOn(Feature.FLAGS));
        assertEquals(3, settings().maxPerChunk());
        assertEquals(new FlagItem.Limits(12.5, 6.0), settings().itemLimits());
        assertEquals(4, settings().updatePeriod(), "a missing value has its default");
    }

    /** New, so it waits for its command: beside flags from CyberEnte as well as in a file of 0.2.10, which does not know it. */
    @Test
    void theWindStaysOffAndKeepsItsSwitch() throws IOException {
        cyberEnte("{\"features\": {\"flags\": true}, " + LIMITS + "}");
        Files.writeString(
                this.space.resolve(SpaceConfig.FILE_NAME), "{\"configVersion\": 3, \"features\": {\"worlds\": true}}");
        Features first = start();
        assertTrue(first.isOn(Feature.FLAGS));
        assertFalse(first.isOn(Feature.FLAG_WIND));

        first.set(Feature.FLAG_WIND, true);
        assertTrue(start().isOn(Feature.FLAG_WIND));
    }

    @Test
    void whatWasOffStaysOff() throws IOException {
        cyberEnte("{\"features\": {\"flags\": false}, " + LIMITS + "}");
        assertFalse(start().isOn(Feature.FLAGS));
        assertEquals(3, settings().maxPerChunk());
    }

    /** The file of 3.8.0 to 3.11.0 has limits but no switch. */
    @Test
    void beforeTheSwitchFlagsWereAlwaysOn() throws IOException {
        cyberEnte("{\"features\": {\"cheatBlock\": false}, " + LIMITS + "}");
        assertTrue(start().isOn(Feature.FLAGS));
    }

    @Test
    void aNewInstallationHasNoFlags() throws IOException {
        cyberEnte("{\"features\": {\"homes\": true}}");
        assertFalse(start().isOn(Feature.FLAGS));
        assertEquals(FlagItem.Limits.DEFAULT, settings().itemLimits());
    }

    @Test
    void whatTheAdminChangesLaterStays() throws IOException {
        cyberEnte("{\"features\": {\"flags\": true}, " + LIMITS + "}");
        start().set(Feature.FLAGS, false);
        Files.writeString(this.space.resolve(FlagSettings.FILE_NAME), "{\"maxPerChunk\": 20}");

        assertFalse(start().isOn(Feature.FLAGS));
        assertEquals(20, settings().maxPerChunk());
    }

    /** With an older CyberEnte the switch here had no effect. */
    @Test
    void theSwitchOfCyberEnteCountsUntilThen() throws IOException {
        new Features(new SpaceConfig(LOGGER, this.space)).set(Feature.FLAGS, true);
        cyberEnte("{\"features\": {\"flags\": false}, " + LIMITS + "}");
        assertFalse(start().isOn(Feature.FLAGS));
    }

    @Test
    void ownDesignsAreCopiedOnce() throws IOException {
        Path original = this.old.resolve(FlagDesigns.FILE_NAME);
        Path copy = this.space.resolve(FlagDesigns.FILE_NAME);
        Files.writeString(original, "{\"own\": {}}");
        start();
        assertEquals("{\"own\": {}}", Files.readString(copy));
        assertTrue(Files.exists(original));

        Files.delete(copy);
        start();
        assertFalse(Files.exists(copy));
    }

    @Test
    void limitsOutsideTheirRangeAreClamped() throws IOException {
        cyberEnte("{\"flags\": {\"maxLength\": 100, \"updatePeriod\": 0, \"maxDesignSize\": 2}}");
        start();
        assertEquals(FlagSettings.MAX_LENGTH, settings().itemLimits().maxLength());
        assertEquals(1, settings().updatePeriod());
        assertEquals(FlagSettings.MIN_DESIGN_SIZE, settings().maxDesignSize());
        assertTrue(Files.readString(this.space.resolve(FlagSettings.FILE_NAME)).contains("100"));
    }
}
