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

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/**
 * Brings a {@code suit.json} from Space 2.0 up to date, where each level of an improvement brought the same
 * ({@code perLevel}) and went as far in every material. What an admin has changed stays, and no level that somebody can
 * have gets worse. Only about materials and improvements, the modules are not touched.
 */
final class SameSteps {

    private static final String PER_LEVEL = "perLevel";
    private static final String VALUES = "values";
    private static final String LEVELS = "levels";
    private static final String COINS = "coins";
    private static final String MAX_LEVEL = "maxLevel";

    /** So many were bundled; whoever has another number has chosen it. */
    private static final int BUNDLED_LEVELS = 3;

    private static final double MAX_VALUE = 100;

    private SameSteps() {}

    static boolean isIn(JsonObject own) {
        return own.get("improvements") instanceof JsonObject improvements
                && improvements.asMap().values().stream()
                        .anyMatch(part -> part instanceof JsonObject track && track.has(PER_LEVEL));
    }

    static void convert(JsonObject own, JsonObject template) {
        JsonObject improvements = own.getAsJsonObject("improvements");
        template.getAsJsonObject("improvements").entrySet().forEach(entry -> {
            if (improvements.get(entry.getKey()) instanceof JsonObject track && track.has(PER_LEVEL)) {
                convertTrack(track, entry.getValue().getAsJsonObject());
            }
        });
        if (!(own.get("materials") instanceof JsonObject materials)) return;
        template.getAsJsonObject("materials").entrySet().forEach(entry -> {
            if (materials.get(entry.getKey()) instanceof JsonObject grade && !grade.has(MAX_LEVEL)) {
                grade.add(MAX_LEVEL, entry.getValue().getAsJsonObject().get(MAX_LEVEL));
            }
        });
    }

    private static void convertTrack(JsonObject track, JsonObject now) {
        List<Double> usual = now.getAsJsonArray(VALUES).asList().stream()
                .map(JsonElement::getAsDouble)
                .toList();
        JsonElement levels = track.get(LEVELS);
        int offered = levels instanceof JsonArray prices ? prices.size() : BUNDLED_LEVELS;
        double perLevel = perLevel(track.remove(PER_LEVEL), usual.getFirst());
        if (!track.has(VALUES)) track.add(VALUES, values(perLevel, usual, offered));
        if (levels instanceof JsonArray prices && offered == BUNDLED_LEVELS) {
            addPrices(prices, now.getAsJsonArray(LEVELS).asList());
        }
    }

    /** A wrong one was the usual one, which is what the first level brings. */
    private static double perLevel(JsonElement own, double usual) {
        if (!(own instanceof JsonPrimitive number) || !number.isNumber()) return usual;
        double perLevel = number.getAsDouble();
        return perLevel >= 0 && perLevel <= MAX_VALUE ? perLevel : usual;
    }

    /** As before for the levels that were there, then as today, in the same proportion to an own strength. */
    private static JsonArray values(double perLevel, List<Double> usual, int offered) {
        JsonArray values = new JsonArray();
        double before = 0;
        for (int level = 1; level <= usual.size(); level++) {
            double value = level <= Math.max(offered, BUNDLED_LEVELS)
                    ? perLevel * level
                    : Math.max(before, usual.get(level - 1) * perLevel / usual.getFirst());
            before = Math.min(value, MAX_VALUE);
            values.add(BigDecimal.valueOf(before)
                    .setScale(4, RoundingMode.HALF_UP)
                    .stripTrailingZeros()
                    .doubleValue());
        }
        return values;
    }

    /** After an own price the next one is not cheaper. */
    private static void addPrices(JsonArray prices, List<JsonElement> now) {
        double coins =
                prices.asList().stream().mapToDouble(SameSteps::coins).max().orElse(0);
        for (JsonElement level : now.subList(prices.size(), now.size())) {
            JsonObject price = level.getAsJsonObject().deepCopy();
            if (coins(price) < coins) price.addProperty(COINS, (long) coins);
            prices.add(price);
        }
    }

    private static double coins(JsonElement level) {
        return level instanceof JsonObject price && price.get(COINS) instanceof JsonPrimitive coins && coins.isNumber()
                ? coins.getAsDouble()
                : 0;
    }
}
