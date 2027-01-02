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
package de.datenente.cyberente.space.freight;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;

import de.datenente.cyberente.space.TestMessages;
import de.datenente.cyberente.space.auction.AuctionConfig;
import de.datenente.cyberente.space.auction.AuctionConfig.Refunds;
import de.datenente.cyberente.space.auction.AuctionConfig.Share;
import de.datenente.cyberente.space.freight.Order.Trip;
import de.datenente.cyberente.space.storage.StationBases;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;

/** What players read about the time of an order. */
class OrderTextsTest {

    private static final Instant NOW = Instant.EPOCH;

    private final OrderTexts texts = new OrderTexts(
            TestMessages.bundled(),
            mock(StationBases.class),
            new AuctionConfig.Orders(
                    3, Duration.ofHours(2), List.of(), 1, 100, new Refunds(new Share(1, 2), new Share(1, 3))),
            Clock.fixed(NOW, ZoneOffset.UTC));

    private static Order order(@Nullable Duration left, OrderState state) {
        Crate crate = new Crate(new UUID(1, 1), new UUID(0, 1), "Owner", "minecraft:moon", 1, 2, 3);
        Trip trip = state == OrderState.ACCEPTED ? new Trip(new UUID(0, 2), "Carrier", null) : null;
        Instant arrival = left == null ? null : NOW.plus(left);
        return new Order(new UUID(3, 1), crate, "minecraft:mars", 50, 1, 6, arrival, state, trip);
    }

    private String timeLeft(@Nullable Duration left) {
        return TestMessages.plain(this.texts.timeLeft(order(left, OrderState.OPEN)));
    }

    @Test
    void theTimeLeftCountsForEverybody() {
        assertEquals("6 Std.", timeLeft(null), "not paid yet");
        assertEquals("5 Std.", timeLeft(Duration.ofHours(6).minusSeconds(1)));
        assertEquals("119 Min.", timeLeft(Duration.ofHours(2).minusSeconds(1)));
        assertEquals("0 Min.", timeLeft(Duration.ofSeconds(-20)), "about to arrive");
    }

    @Test
    void theOwnerReadsWhatHappensNext() {
        Duration left = Duration.ofMinutes(30);
        assertEquals(
                "Noch hat ihn niemand angenommen. In 30 Min. kommt die Fracht von selbst.",
                TestMessages.plain(this.texts.stateForOwner(order(left, OrderState.OPEN))));
        assertEquals(
                "Carrier holt die Fracht, noch 30 Min.",
                TestMessages.plain(this.texts.stateForOwner(order(left, OrderState.ACCEPTED))));
    }
}
