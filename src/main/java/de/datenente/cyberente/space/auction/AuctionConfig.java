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

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import de.datenente.cyberente.utils.configuration.JsonFiles;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.logging.Logger;

/**
 * {@code auction.json}: the limits of the auction house, of the pickup orders and of the cargo boxes.
 *
 * @param maxBoxes how many cargo boxes a player can have at the same time
 */
public record AuctionConfig(Offers offers, Orders orders, int maxBoxes) {

    static final String FILE_NAME = "auction.json";

    private static final int MAX_COUNT = 100;
    private static final int MAX_HOURS = 24 * 365;
    private static final int MAX_FEE = 50;

    /** The most one booking should move. */
    private static final int MAX_PRICE = 1_000_000_000;

    private static final long PERCENT = 100;

    /**
     * @param maxPerPlayer how many a player can have at the same time
     * @param duration how long an offer stands
     * @param feePercent how much of the price the seller does not get
     */
    public record Offers(int maxPerPlayer, Duration duration, long minPrice, long maxPrice, int feePercent) {

        public boolean isPrice(long price) {
            return price >= this.minPrice && price <= this.maxPrice;
        }

        /** Rounded down. */
        public long fee(long price) {
            return price * this.feePercent / PERCENT;
        }
    }

    /**
     * @param maxCrates how many crates a player can have at the same time
     * @param duration how long whoever has accepted an order has for it
     */
    public record Orders(int maxCrates, Duration duration, long minWage, long maxWage) {

        public boolean isWage(long wage) {
            return wage >= this.minWage && wage <= this.maxWage;
        }
    }

    /** Writes the file if there is none. */
    public static AuctionConfig load(Path dataDirectory, Logger logger) {
        JsonObject bundled = JsonFiles.resource(AuctionConfig.class, FILE_NAME, logger)
                .orElseThrow(() -> new IllegalStateException(FILE_NAME + " is missing in the jar"));
        Path file = dataDirectory.resolve(FILE_NAME);
        if (Files.notExists(file)) {
            JsonFiles.write(file, bundled, logger);
            return read(bundled, bundled, logger);
        }
        return read(JsonFiles.file(file, logger).orElse(bundled), bundled, logger);
    }

    /** What is missing or wrong is as in the jar. */
    static AuctionConfig read(JsonObject json, JsonObject bundled, Logger logger) {
        Section offers = Section.of(json, bundled, "offers", logger);
        int minPrice = offers.number("minPrice", 1, MAX_PRICE);
        Section orders = Section.of(json, bundled, "pickupOrders", logger);
        int minWage = orders.number("minWage", 1, MAX_PRICE);
        return new AuctionConfig(
                new Offers(
                        offers.number("maxPerPlayer", 1, MAX_COUNT),
                        Duration.ofHours(offers.number("hours", 1, MAX_HOURS)),
                        minPrice,
                        Math.max(minPrice, offers.number("maxPrice", 1, MAX_PRICE)),
                        offers.number("feePercent", 0, MAX_FEE)),
                new Orders(
                        orders.number("maxCrates", 1, MAX_COUNT),
                        Duration.ofHours(orders.number("hours", 1, MAX_HOURS)),
                        minWage,
                        Math.max(minWage, orders.number("maxWage", 1, MAX_PRICE))),
                Section.of(json, bundled, "cargoBoxes", logger).number("maxPerPlayer", 1, MAX_COUNT));
    }

    /** One part of the file. */
    private record Section(String name, JsonObject json, JsonObject bundled, Logger logger) {

        static Section of(JsonObject json, JsonObject bundled, String name, Logger logger) {
            JsonObject own = json.get(name) instanceof JsonObject section ? section : new JsonObject();
            return new Section(name, own, bundled.getAsJsonObject(name), logger);
        }

        int number(String key, int min, int max) {
            int usual = this.bundled.get(key).getAsInt();
            JsonElement written = this.json.get(key);
            if (written == null) return usual;
            try {
                int number = written.getAsBigDecimal().intValueExact();
                if (number >= min && number <= max) return number;
            } catch (NumberFormatException
                    | ArithmeticException
                    | IllegalStateException
                    | UnsupportedOperationException problem) {
                // The same message as for a number out of range
            }
            this.logger.warning("Mistake in \"" + this.name + "." + key + "\" in " + FILE_NAME
                    + ": it has to be between " + min + " and " + max + ", " + usual + " is used");
            return usual;
        }
    }
}
