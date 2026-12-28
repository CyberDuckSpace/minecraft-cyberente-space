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

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import de.datenente.cyberente.utils.configuration.JsonFiles;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.OptionalLong;
import java.util.logging.Logger;
import org.jspecify.annotations.Nullable;

/** {@code storage.json}: what the compartments after the first one cost, so also how many there are. */
record StorageConfig(List<Long> prices) {

    static final String FILE_NAME = "storage.json";

    /** With the first compartment as many as a menu shown as chest has buttons. */
    private static final int MAX_PRICES = 35;

    private static final long MAX_PRICE = 1_000_000;

    private static final class Content {
        @Nullable List<@Nullable Long> prices;
    }

    static StorageConfig load(Path dataDirectory, Logger logger) {
        JsonObject bundled = JsonFiles.resource(StorageConfig.class, FILE_NAME, logger)
                .orElseThrow(() -> new IllegalStateException(FILE_NAME + " is missing in the jar"));
        Path file = dataDirectory.resolve(FILE_NAME);
        if (Files.notExists(file)) {
            JsonFiles.write(file, bundled, logger);
            return read(bundled, logger);
        }
        return read(JsonFiles.file(file, logger).orElse(bundled), logger);
    }

    /** Stops at the first mistake: the prices belong to the compartments by their order. */
    static StorageConfig read(JsonObject json, Logger logger) {
        List<Long> prices = new ArrayList<>();
        try {
            Content content = new Gson().fromJson(json, Content.class);
            if (content.prices == null) throw new JsonParseException("there is no list");
            for (Long price : content.prices) {
                if (price == null || price < 1 || price > MAX_PRICE) {
                    throw new JsonParseException(price + " is not between 1 and " + MAX_PRICE);
                }
                if (prices.size() == MAX_PRICES) throw new JsonParseException("there are more than " + MAX_PRICES);
                prices.add(price);
            }
        } catch (JsonParseException problem) {
            logger.warning("Mistake in \"prices\" in " + FILE_NAME + ", only the " + prices.size()
                    + " before it are used: " + problem.getMessage());
        }
        return new StorageConfig(List.copyOf(prices));
    }

    /** Empty if this compartment cannot be bought. */
    OptionalLong price(int number) {
        int index = number - Compartment.FIRST - 1;
        return index < 0 || index >= this.prices.size()
                ? OptionalLong.empty()
                : OptionalLong.of(this.prices.get(index));
    }
}
