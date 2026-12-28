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

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import de.datenente.cyberente.space.suit.modules.SuitModule;
import de.datenente.cyberente.utils.configuration.JsonFiles;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;
import org.jspecify.annotations.Nullable;

/** {@code suit.json}: what the modules cost at the suit bench, for each level. */
public record SuitPrices(Map<SuitModule, List<Price>> modules) {

    static final String FILE_NAME = "suit.json";

    private static final long MAX_COINS = 1_000_000;

    /** As many as fit into an inventory. */
    private static final int MAX_ITEMS = 36 * 64;

    /** @param coins not asked for while the server has no money */
    public record Price(long coins, int crystals, int ore) {

        private boolean isValid() {
            return this.coins >= 0
                    && this.coins <= MAX_COINS
                    && this.crystals >= 0
                    && this.crystals <= MAX_ITEMS
                    && this.ore >= 0
                    && this.ore <= MAX_ITEMS;
        }
    }

    private static final class Content {
        @Nullable Map<String, @Nullable List<@Nullable Price>> modules;
    }

    public static SuitPrices load(Path dataDirectory, Logger logger) {
        JsonObject bundled = JsonFiles.resource(SuitPrices.class, FILE_NAME, logger)
                .orElseThrow(() -> new IllegalStateException(FILE_NAME + " is missing in the jar"));
        Path file = dataDirectory.resolve(FILE_NAME);
        if (Files.notExists(file)) {
            JsonFiles.write(file, bundled, logger);
            return read(bundled, bundled, logger);
        }
        return read(JsonFiles.file(file, logger).orElse(bundled), bundled, logger);
    }

    /** Modules that are missing or have a mistake cost what they cost in {@code bundled}. */
    static SuitPrices read(JsonObject json, JsonObject bundled, Logger logger) {
        Map<String, List<Price>> defaults = new Gson().fromJson(bundled, Content.class).modules;
        Map<String, List<Price>> own = Map.of();
        try {
            Content content = new Gson().fromJson(json, Content.class);
            if (content.modules != null) own = content.modules;
        } catch (JsonParseException problem) {
            logger.warning("Mistake in " + FILE_NAME + ", the default prices are used: " + problem.getMessage());
        }
        Map<SuitModule, List<Price>> prices = new EnumMap<>(SuitModule.class);
        for (SuitModule module : SuitModule.values()) {
            List<Price> levels = own.get(module.id());
            if (isValid(levels)) {
                prices.put(module, List.copyOf(levels));
                continue;
            }
            if (levels != null) {
                logger.warning("\"" + module.id() + "\" in " + FILE_NAME + " needs " + SuitModule.MAX_LEVEL
                        + " levels with coins, crystals and ore, the default prices are used");
            }
            prices.put(module, List.copyOf(defaults.get(module.id())));
        }
        return new SuitPrices(prices);
    }

    private static boolean isValid(@Nullable List<@Nullable Price> levels) {
        return levels != null
                && levels.size() == SuitModule.MAX_LEVEL
                && levels.stream().allMatch(price -> price != null && price.isValid());
    }

    public Price price(SuitModule module, int level) {
        return this.modules.get(module).get(level - 1);
    }
}
