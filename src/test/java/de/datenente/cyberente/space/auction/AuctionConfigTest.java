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

import com.google.gson.JsonParser;
import de.datenente.cyberente.space.auction.AuctionConfig.TimeLimit;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.logging.Logger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class AuctionConfigTest {

    private static final Logger LOGGER = Logger.getLogger(AuctionConfigTest.class.getName());

    @TempDir
    Path folder;

    private static AuctionConfig read(String json) {
        return AuctionConfig.read(JsonParser.parseString(json).getAsJsonObject(), LOGGER);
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
    void moreTimeCostsLess() {
        AuctionConfig.Orders orders = read("{}").orders();
        assertEquals(
                List.of(1, 2, 6, 12, 24),
                orders.times().stream().map(TimeLimit::hours).toList());
        assertEquals(List.of(33L, 22L, 17L, 14L, 11L), wages(orders, 1000));
        assertEquals(List.of(63L, 42L, 32L, 26L, 21L), wages(orders, 2000));
        assertEquals(List.of(3L, 2L, 2L, 2L, 1L), wages(orders, 0));
    }

    private static List<Long> wages(AuctionConfig.Orders orders, long blocks) {
        return orders.times().stream()
                .map(time -> orders.lowestWage(time, blocks))
                .toList();
    }

    @Test
    void theLowestWageStaysBetweenTheLimits() {
        AuctionConfig.Orders orders = read("""
                {"pickupOrders": {"minWage": 10, "maxWage": 40, "times": [
                  {"hours": 1, "factor": 3}, {"hours": 5, "factor": 0.1}, {"hours": 0, "factor": 1}, {"hours": 3}]}}""").orders();
        assertEquals(
                List.of(1, 5), orders.times().stream().map(TimeLimit::hours).toList(), "the others are wrong");
        assertEquals(List.of(40L, 10L), wages(orders, 1000));
    }

    @Test
    void withoutTimesToChooseThereIsTheOneFromBefore() {
        AuctionConfig.Orders orders =
                read("{\"pickupOrders\": {\"hours\": 5, \"times\": []}}").orders();
        assertEquals(List.of(new TimeLimit(5, 1, false)), orders.times());
        assertEquals(Duration.ofHours(5), orders.duration(null), "an order from before");
        assertEquals(Duration.ofHours(12), orders.duration(12));
    }

    @Test
    void ofAnOrderNobodyBroughtAPartComesBack() {
        AuctionConfig.Orders orders = read("{}").orders();
        assertEquals(List.of(33L, 33L, 50L, 50L, 50L), refunds(orders, 100));
        assertEquals(List.of(0L, 0L, 0L, 0L, 0L), refunds(orders, 1), "rounded down");
        assertEquals(List.of(1L, 1L, 1L, 1L, 1L), refunds(orders, 3));
        assertEquals(333_333_333, orders.refund(1, 1_000_000_000));
        assertEquals(33, orders.refund(null, 100), "an order from before has two hours");
        assertEquals(50, orders.refund(3, 100), "a time that is not in the file any more");
    }

    private static List<Long> refunds(AuctionConfig.Orders orders, long wage) {
        return orders.times().stream()
                .map(time -> orders.refund(time.hours(), wage))
                .toList();
    }

    /** As it was written before there were express orders. */
    @Test
    void anOldFileHasExpressOrdersToo() {
        AuctionConfig.Orders orders = read("""
                {"pickupOrders": {"times": [
                  {"hours": 1, "factor": 3}, {"hours": 2, "factor": 2}, {"hours": 6, "factor": 1.5}]}}""").orders();
        assertEquals(
                List.of(true, true, false),
                orders.times().stream().map(TimeLimit::isExpress).toList());
        assertEquals(List.of(33L, 33L, 50L), refunds(orders, 100));
    }

    @Test
    void expressAndRefundCanBeSet() {
        AuctionConfig.Orders orders = read("""
                {"pickupOrders": {"refund": {"normal": "3/4", "express": "0/1"}, "times": [
                  {"hours": 1, "factor": 3, "express": false}, {"hours": 6, "factor": 1, "express": true}]}}""").orders();
        assertEquals(List.of(75L, 0L), refunds(orders, 100));
        for (String wrong : List.of("\"4/3\"", "\"1/0\"", "\"half\"", "0.5", "\"-1/2\"")) {
            AuctionConfig.Orders usual = read("{\"pickupOrders\": {\"refund\": {\"normal\": " + wrong + "}}}")
                    .orders();
            assertEquals(50, usual.refund(6, 100), wrong);
        }
    }

    @Test
    void theFeeIsRoundedDown() {
        AuctionConfig.Offers offers = read("{\"offers\": {\"feePercent\": 10}}").offers();
        assertEquals(0, offers.fee(9));
        assertEquals(1, offers.fee(19));
        assertEquals(10, offers.fee(100));
    }
}
