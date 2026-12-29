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
package de.datenente.cyberente.space.stationchest;

import de.datenente.cyberente.space.storage.Growth;
import de.datenente.cyberente.space.storage.Growth.Step;
import java.util.Optional;
import java.util.SortedMap;
import java.util.TreeMap;

/**
 * What a station has paid for more room together.
 *
 * @param sizes the slots of each page
 * @param paid for the next step, less than it costs
 */
public record Funding(SortedMap<Integer, Integer> sizes, long paid) {

    /**
     * @param now what the station has then
     * @param refund what nothing can be bought for
     */
    record Paid(Funding now, long refund) {}

    /** Buys as many steps as the money is enough for; the rest counts for the next one. */
    Paid pay(Growth growth, long amount) {
        SortedMap<Integer, Integer> grown = new TreeMap<>(this.sizes);
        long money = this.paid + amount;
        Optional<Step> next = growth.next(grown);
        while (next.isPresent() && money >= next.get().price()) {
            Step step = next.get();
            money -= step.price();
            grown.put(step.page(), step.slots());
            next = growth.next(grown);
        }
        if (next.isPresent()) return new Paid(new Funding(grown, money), 0);
        // What was paid before nothing was for sale any more stays: only what comes now goes back
        long refund = Math.min(money, amount);
        return new Paid(new Funding(grown, money - refund), refund);
    }

    /** What is missing for the next step; empty if there is none. */
    Optional<Long> missing(Growth growth) {
        return growth.next(this.sizes).map(step -> Math.max(1, step.price() - this.paid));
    }
}
