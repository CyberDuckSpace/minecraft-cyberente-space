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

import com.google.gson.JsonObject;
import de.datenente.cyberente.utils.configuration.JsonPart;
import de.datenente.cyberente.utils.configuration.TemplateFile;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.logging.Logger;
import org.jspecify.annotations.Nullable;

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
    private static final int MAX_FACTOR = 100;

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
     * @param duration how long whoever has accepted an order without a time of its own has for it
     * @param times to choose from; without any there is only {@code duration}
     */
    public record Orders(int maxCrates, Duration duration, List<TimeLimit> times, long minWage, long maxWage) {

        /** For each of these the lowest wage is one coin higher. */
        private static final double BLOCKS_PER_COIN = 100;

        /** Factors are fractions. */
        private static final double ROUNDING_ERROR = 1e-6;

        public Orders {
            times = times.isEmpty() ? List.of(new TimeLimit((int) duration.toHours(), 1)) : List.copyOf(times);
        }

        /** The lowest wage for bringing something so far in this time. Rounded up. */
        public long lowestWage(TimeLimit time, long blocks) {
            double wage = (this.minWage + blocks / BLOCKS_PER_COIN) * time.factor();
            return Math.clamp((long) Math.ceil(wage - ROUNDING_ERROR), this.minWage, this.maxWage);
        }

        /** @param hours null for an order from before customers chose the time */
        public Duration duration(@Nullable Integer hours) {
            return hours == null ? this.duration : Duration.ofHours(hours);
        }
    }

    /**
     * How long a carrier has for an order.
     *
     * @param factor of the lowest wage: less time costs more
     */
    public record TimeLimit(int hours, double factor) {

        public Duration duration() {
            return Duration.ofHours(this.hours);
        }

        private static TimeLimit read(JsonPart json) {
            return new TimeLimit(json.number("hours", 1, MAX_HOURS), json.decimal("factor", 0, MAX_FACTOR));
        }
    }

    /** Writes the file if there is none. */
    public static AuctionConfig load(Path dataDirectory, Logger logger) {
        return read(file(logger).load(dataDirectory));
    }

    /** Without a file, for tests. */
    static AuctionConfig read(JsonObject json, Logger logger) {
        return read(file(logger).read(json));
    }

    private static TemplateFile file(Logger logger) {
        return new TemplateFile(AuctionConfig.class, FILE_NAME, logger);
    }

    private static AuctionConfig read(JsonPart json) {
        JsonPart offers = json.part("offers");
        int minPrice = offers.number("minPrice", 1, MAX_PRICE);
        JsonPart orders = json.part("pickupOrders");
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
                        orders.list("times", TimeLimit::read),
                        minWage,
                        Math.max(minWage, orders.number("maxWage", 1, MAX_PRICE))),
                json.part("cargoBoxes").number("maxPerPlayer", 1, MAX_COUNT));
    }
}
