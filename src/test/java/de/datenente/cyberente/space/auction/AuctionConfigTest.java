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
package de.datenente.cyberente.space.auction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.datenente.cyberente.utils.configuration.JsonFiles;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.logging.Logger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class AuctionConfigTest {

    private static final Logger LOGGER = Logger.getLogger(AuctionConfigTest.class.getName());

    @TempDir
    Path folder;

    private static AuctionConfig read(String json) {
        JsonObject bundled = JsonFiles.resource(AuctionConfig.class, AuctionConfig.FILE_NAME, LOGGER)
                .orElseThrow();
        return AuctionConfig.read(JsonParser.parseString(json).getAsJsonObject(), bundled, LOGGER);
    }

    @Test
    void theFileIsWrittenOnceAndThenDecides() throws IOException {
        AuctionConfig bundled = AuctionConfig.load(this.folder, LOGGER);
        assertEquals(0, bundled.offers().feePercent());
        Files.writeString(this.folder.resolve(AuctionConfig.FILE_NAME), "{\"offers\": {\"hours\": 5}}");
        AuctionConfig own = AuctionConfig.load(this.folder, LOGGER);
        assertEquals(Duration.ofHours(5), own.offers().duration());
        assertEquals(bundled.offers().maxPerPlayer(), own.offers().maxPerPlayer());
        assertEquals(bundled.orders(), own.orders());
    }

    @Test
    void mistakesAreAsInTheJar() {
        AuctionConfig usual = read("{}");
        assertEquals(usual, read("{\"offers\": 5, \"pickupOrders\": null}"));
        assertEquals(
                usual,
                read("{\"offers\": {\"hours\": 0, \"feePercent\": 51, \"maxPerPlayer\": \"many\", \"minPrice\": 1.5,"
                        + " \"maxPrice\": null}, \"pickupOrders\": {\"maxCrates\": -1, \"maxWage\": 99999999999}}"));
    }

    /** Else nothing could be sold at all. */
    @Test
    void theHighestPriceIsNotBelowTheLowest() {
        AuctionConfig.Offers offers =
                read("{\"offers\": {\"minPrice\": 50, \"maxPrice\": 10}}").offers();
        assertTrue(offers.isPrice(50));
        assertFalse(offers.isPrice(49));
        assertFalse(offers.isPrice(51));
    }

    @Test
    void theFeeIsRoundedDown() {
        AuctionConfig.Offers offers = read("{\"offers\": {\"feePercent\": 10}}").offers();
        assertEquals(0, offers.fee(9));
        assertEquals(1, offers.fee(19));
        assertEquals(10, offers.fee(100));
    }
}
