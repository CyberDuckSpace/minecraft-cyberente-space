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
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.OptionalLong;
import java.util.logging.Logger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class StorageConfigTest {

    private static final Logger LOGGER = Logger.getLogger(StorageConfigTest.class.getName());

    @TempDir
    Path folder;

    private static List<Long> prices(String json) {
        return StorageConfig.read(JsonParser.parseString(json).getAsJsonObject(), LOGGER)
                .prices();
    }

    @Test
    void theFileIsWrittenOnceAndThenDecides() throws IOException {
        StorageConfig bundled = StorageConfig.load(this.folder, LOGGER);
        assertFalse(bundled.prices().isEmpty());
        Path file = this.folder.resolve(StorageConfig.FILE_NAME);
        assertTrue(Files.exists(file));
        Files.writeString(file, "{\"prices\": [7]}");
        assertEquals(List.of(7L), StorageConfig.load(this.folder, LOGGER).prices());
    }

    @Test
    void theFirstCompartmentHasNoPrice() {
        StorageConfig config = new StorageConfig(List.of(10L, 20L));
        assertEquals(OptionalLong.empty(), config.price(1));
        assertEquals(OptionalLong.of(10), config.price(2));
        assertEquals(OptionalLong.of(20), config.price(3));
        assertEquals(OptionalLong.empty(), config.price(4));
    }

    /** Skipping one would give the compartments behind it the wrong price. */
    @Test
    void aMistakeEndsTheList() {
        assertEquals(List.of(5L), prices("{\"prices\": [5, 0, 9]}"));
        assertEquals(List.of(5L), prices("{\"prices\": [5, null, 9]}"));
        assertEquals(List.of(), prices("{\"prices\": [\"many\"]}"));
        assertEquals(List.of(), prices("{\"prices\": 5}"));
        assertEquals(List.of(), prices("{}"));
        assertEquals(List.of(), prices("{\"prices\": []}"));
    }
}
