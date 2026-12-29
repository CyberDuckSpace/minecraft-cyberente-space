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
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.logging.Logger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class FlagPricesTest {

    @TempDir
    Path folder;

    private FlagSettings settings() {
        return new FlagSettings(Logger.getLogger("test"), this.folder);
    }

    @Test
    void largerFlagsCostMore() {
        FlagPrices prices = settings().prices();
        assertEquals(150, prices.of(FlagItem.Size.KLEIN));
        assertEquals(300, prices.of(FlagItem.Size.MITTEL));
        assertEquals(600, prices.of(FlagItem.Size.GROSS));
    }

    @Test
    void anOldFileGetsThePricesAndKeepsItsValues() throws IOException {
        Path file = this.folder.resolve(FlagSettings.FILE_NAME);
        Files.writeString(file, "{\"maxPerChunk\": 20, \"priceLarge\": 900}");
        FlagSettings settings = settings();
        assertEquals(new FlagPrices(150, 300, 900), settings.prices());
        assertEquals(20, settings.maxPerChunk());
        assertTrue(Files.readString(file).contains("priceSmall"));
    }

    @Test
    void nothingIsFree() throws IOException {
        Files.writeString(this.folder.resolve(FlagSettings.FILE_NAME), "{\"priceSmall\": -5}");
        assertEquals(1, settings().prices().small());
    }
}
