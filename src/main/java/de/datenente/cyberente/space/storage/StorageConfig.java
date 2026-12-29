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

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import de.datenente.cyberente.space.features.SpaceConfig;
import de.datenente.cyberente.utils.configuration.JsonFiles;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.jspecify.annotations.Nullable;

/**
 * The section {@value #SECTION} of {@code config.json}: what more room costs and how much there is.
 *
 * @param own for the storage of each player
 * @param station for the chest all players of a station pay for together
 */
public record StorageConfig(Growth own, Growth station) {

    static final String SECTION = "storage";

    /** Had the prices of the pages up to 1.2, see {@link #first}. */
    static final String OLD_FILE = "storage.json";

    private static final String OLD_PRICES = "prices";
    private static final String TAKEN_OVER = ".old";

    private static final String MAX_PAGES = "maxPages";
    private static final String OWN = "own";
    private static final String STATION = "station";
    private static final String ROW_PRICES = "rowPrices";
    private static final String PAGE_PRICES = "pagePrices";

    private static final int USUAL_MAX_PAGES = 2;
    private static final Growth USUAL_OWN = new Growth(List.of(50L, 100L, 150L), List.of(500L), USUAL_MAX_PAGES);
    private static final Growth USUAL_STATION = new Growth(List.of(250L, 500L, 750L), List.of(1500L), USUAL_MAX_PAGES);

    /** As many as a menu shown as chest has buttons. */
    private static final int MOST_PAGES = 36;

    private static final long MAX_PRICE = 1_000_000;

    /** @param dataDirectory the folder of this plugin */
    public static StorageConfig load(SpaceConfig config, Path dataDirectory, Logger logger) {
        return read(config.storage(() -> first(dataDirectory, logger)), logger);
    }

    // region First time
    /** With the prices of the file from before, which gets another name then: it does nothing any more. */
    private static JsonObject first(Path dataDirectory, Logger logger) {
        JsonObject section = new JsonObject();
        section.addProperty(MAX_PAGES, USUAL_MAX_PAGES);
        JsonObject own = prices(USUAL_OWN);
        section.add(OWN, own);
        section.add(STATION, prices(USUAL_STATION));
        Path file = dataDirectory.resolve(OLD_FILE);
        JsonObject old = JsonFiles.file(file, logger).orElse(null);
        if (old == null || !(old.get(OLD_PRICES) instanceof JsonArray prices)) return section;
        own.add(PAGE_PRICES, prices.deepCopy());
        try {
            Files.move(file, file.resolveSibling(OLD_FILE + TAKEN_OVER));
            logger.info("Took the prices of " + OLD_FILE + " over into " + SpaceConfig.FILE_NAME);
        } catch (IOException ex) {
            logger.log(Level.WARNING, OLD_FILE + " is not used any more, please delete it", ex);
        }
        return section;
    }

    private static JsonObject prices(Growth growth) {
        JsonObject prices = new JsonObject();
        prices.add(ROW_PRICES, array(growth.rowPrices()));
        prices.add(PAGE_PRICES, array(growth.pagePrices()));
        return prices;
    }

    private static JsonArray array(List<Long> numbers) {
        JsonArray array = new JsonArray();
        numbers.forEach(array::add);
        return array;
    }
    // endregion

    // region Reading
    static StorageConfig read(JsonObject section, Logger logger) {
        Long written = section.has(MAX_PAGES) ? number(section.get(MAX_PAGES), MOST_PAGES) : null;
        if (written == null && section.has(MAX_PAGES)) {
            logger.warning(
                    place(MAX_PAGES) + " is not between 1 and " + MOST_PAGES + ", " + USUAL_MAX_PAGES + " is used");
        }
        int maxPages = written == null ? USUAL_MAX_PAGES : written.intValue();
        return new StorageConfig(
                growth(section, OWN, USUAL_OWN, maxPages, logger),
                growth(section, STATION, USUAL_STATION, maxPages, logger));
    }

    private static Growth growth(JsonObject section, String key, Growth usual, int maxPages, Logger logger) {
        JsonObject prices = section.get(key) instanceof JsonObject own ? own : new JsonObject();
        return new Growth(
                list(prices, key, ROW_PRICES, usual.rowPrices(), logger),
                list(prices, key, PAGE_PRICES, usual.pagePrices(), logger),
                maxPages);
    }

    /** Stops at the first mistake: the prices belong to rows and pages by their order. */
    private static List<Long> list(JsonObject prices, String part, String key, List<Long> usual, Logger logger) {
        if (!prices.has(key)) return usual;
        List<Long> read = new ArrayList<>();
        JsonArray written = prices.get(key) instanceof JsonArray array ? array : null;
        if (written != null) {
            for (JsonElement element : written) {
                Long price = number(element, MAX_PRICE);
                if (price == null) break;
                read.add(price);
            }
        }
        if (written == null || read.size() < written.size()) {
            logger.warning("Mistake in " + place(part + "." + key) + ", only the " + read.size()
                    + " before it are used: prices are whole numbers from 1 to " + MAX_PRICE);
        }
        return read;
    }

    private static @Nullable Long number(JsonElement element, long max) {
        if (!(element instanceof JsonPrimitive primitive) || !primitive.isNumber()) return null;
        try {
            long number = primitive.getAsBigDecimal().longValueExact();
            return number >= 1 && number <= max ? number : null;
        } catch (ArithmeticException ex) {
            // A fraction or too long
            return null;
        }
    }

    private static String place(String key) {
        return SpaceConfig.FILE_NAME + ": " + SECTION + "." + key;
    }
    // endregion
}
