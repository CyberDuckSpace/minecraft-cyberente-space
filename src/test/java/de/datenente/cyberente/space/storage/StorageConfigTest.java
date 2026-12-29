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
package de.datenente.cyberente.space.storage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import de.datenente.cyberente.space.features.Feature;
import de.datenente.cyberente.space.features.SpaceConfig;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.logging.Logger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class StorageConfigTest {

    private static final Logger LOGGER = Logger.getLogger(StorageConfigTest.class.getName());

    @TempDir
    Path folder;

    private StorageConfig load() {
        return StorageConfig.load(new SpaceConfig(LOGGER, this.folder), this.folder, LOGGER);
    }

    private static StorageConfig read(String json) {
        return StorageConfig.read(JsonParser.parseString(json).getAsJsonObject(), LOGGER);
    }

    private static List<Long> pages(String prices) {
        return read("{\"own\": {\"pagePrices\": " + prices + "}}").own().pagePrices();
    }

    @Test
    void aNewServerHasAPriceForEveryStep() throws IOException {
        StorageConfig config = load();
        Growth growth = config.own();
        assertEquals(2, growth.maxPages());
        assertEquals(Growth.ROWS_TO_BUY, growth.rowPrices().size());
        assertEquals(growth.maxPages() - 1, growth.pagePrices().size());
        assertTrue(Files.readString(this.folder.resolve(SpaceConfig.FILE_NAME)).contains("\"maxPages\": 2"));
        assertEquals(config, load());
    }

    @Test
    void pricesFromBeforeAreTakenOverOnce() throws IOException {
        Path old = this.folder.resolve(StorageConfig.OLD_FILE);
        Files.writeString(old, "{\"prices\": [7, 8, 9]}");
        assertEquals(List.of(7L, 8L, 9L), load().own().pagePrices());
        assertFalse(Files.exists(old));
        assertTrue(Files.exists(this.folder.resolve("storage.json.old")));
        // A file that comes back does nothing: the config decides now
        Files.writeString(old, "{\"prices\": [1]}");
        assertEquals(List.of(7L, 8L, 9L), load().own().pagePrices());
    }

    /** The chest of a station had prices, now its room is free. */
    @Test
    void pricesNobodyNeedsAnyMoreStayInTheFile() throws IOException {
        Path file = this.folder.resolve(SpaceConfig.FILE_NAME);
        Files.writeString(
                file,
                "{\"configVersion\": 3, \"features\": {}, \"storage\": {\"maxPages\": 3,"
                        + " \"own\": {\"rowPrices\": [7], \"pagePrices\": [8]},"
                        + " \"station\": {\"rowPrices\": [4321], \"pagePrices\": \"broken\"}}}");
        SpaceConfig config = new SpaceConfig(LOGGER, this.folder);
        assertEquals(
                new StorageConfig(new Growth(List.of(7L), List.of(8L), 3)),
                StorageConfig.load(config, this.folder, LOGGER));
        config.set(Feature.STORAGE, true);
        assertTrue(Files.readString(file).contains("4321"));
    }

    @Test
    void theSwitchesStayWhenASectionIsWrong() throws IOException {
        Files.writeString(
                this.folder.resolve(SpaceConfig.FILE_NAME),
                "{\"configVersion\": 3, \"features\": {\"storage\": true}, \"storage\": 5}");
        SpaceConfig config = new SpaceConfig(LOGGER, this.folder);
        assertTrue(config.isOn(Feature.STORAGE));
        assertEquals(2, StorageConfig.load(config, this.folder, LOGGER).own().maxPages());
    }

    /** Skipping one would give those behind it the wrong price. */
    @Test
    void aMistakeEndsTheList() {
        assertEquals(List.of(5L), pages("[5, 0, 9]"));
        assertEquals(List.of(5L), pages("[5, null, 9]"));
        assertEquals(List.of(5L), pages("[5, 1.5]"));
        assertEquals(List.of(), pages("[\"many\"]"));
        assertEquals(List.of(), pages("5"));
        assertEquals(List.of(), pages("[]"));
    }

    @Test
    void whatIsMissingIsAsUsual() {
        assertEquals(2, read("{}").own().maxPages());
        assertEquals(2, read("{\"maxPages\": 0}").own().maxPages());
        assertEquals(5, read("{\"maxPages\": 5}").own().maxPages());
        assertEquals(1, read("{}").own().pagePrices().size());
    }
}
