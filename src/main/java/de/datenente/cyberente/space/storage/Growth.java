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

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.SortedMap;

/**
 * How a storage grows: the first page begins with {@link #FIRST_SLOTS} slots and gets one row after the other, then there are
 * more pages, each at once with {@link #FULL}. The same for the storage of a player and for the chest of a station.
 *
 * @param rowPrices of the rows of the first page, by their order; without a price a row cannot be bought
 * @param pagePrices of the pages after the first one, by their order
 * @param maxPages how many can be bought; whoever has more keeps them
 */
public record Growth(List<Long> rowPrices, List<Long> pagePrices, int maxPages) {

    /** What the first page begins with. */
    public static final int FIRST_SLOTS = 27;

    public static final int ROW = 9;

    /** A page has at most this many: a large chest. */
    public static final int FULL = Compartment.SLOTS;

    /** Of the first page. */
    static final int ROWS_TO_BUY = (FULL - FIRST_SLOTS) / ROW;

    public Growth {
        rowPrices = List.copyOf(rowPrices);
        pagePrices = List.copyOf(pagePrices);
    }

    /**
     * What comes next.
     *
     * @param page which one grows, or is new
     * @param slots how many it has then
     */
    public record Step(int page, int slots, boolean isNewPage, long price) {}

    /** What a page has that is there for the first time. */
    public static int slotsOfNew(int page) {
        return page == Compartment.FIRST ? FIRST_SLOTS : FULL;
    }

    /**
     * @param pages the slots of each page that is there, by its number
     * @return empty if there is no more to buy
     */
    public Optional<Step> next(SortedMap<Integer, Integer> pages) {
        return pages.entrySet().stream()
                .filter(page -> page.getValue() < FULL)
                .findFirst()
                .map(this::row)
                .orElseGet(() -> page(pages.isEmpty() ? Compartment.FIRST : pages.lastKey() + 1));
    }

    private Optional<Step> row(Map.Entry<Integer, Integer> page) {
        int index = (page.getValue() - FIRST_SLOTS) / ROW;
        return price(this.rowPrices, index)
                .map(price -> new Step(page.getKey(), Math.min(page.getValue() + ROW, FULL), false, price));
    }

    private Optional<Step> page(int number) {
        if (number > this.maxPages) return Optional.empty();
        return price(this.pagePrices, number - Compartment.FIRST - 1).map(price -> new Step(number, FULL, true, price));
    }

    private static Optional<Long> price(List<Long> prices, int index) {
        return index >= 0 && index < prices.size() ? Optional.of(prices.get(index)) : Optional.empty();
    }
}
