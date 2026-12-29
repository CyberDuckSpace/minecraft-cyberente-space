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
import java.util.Map;
import java.util.SortedMap;
import java.util.TreeMap;

/**
 * The chest of a station, for the menu. Its room is free: {@link #PAGES} pages with {@link #SLOTS} slots each.
 *
 * @param pages by their number; those are always there, a station from before can have more
 */
public record StationChest(SortedMap<Integer, Page> pages) {

    static final int FIRST_PAGE = 1;
    public static final int PAGES = 6;
    public static final int SLOTS = Growth.FULL;

    /** @param used how many of its slots have something in them */
    public record Page(int used, int slots) {}

    /** @param saved the pages somebody has needed so far; older ones can still be smaller, they grow when they are opened */
    static StationChest of(Map<Integer, Page> saved) {
        SortedMap<Integer, Page> pages = new TreeMap<>();
        for (int number = FIRST_PAGE; number <= PAGES; number++) pages.put(number, new Page(0, SLOTS));
        saved.forEach((number, page) -> pages.put(number, new Page(page.used(), Math.max(page.slots(), SLOTS))));
        return new StationChest(pages);
    }

    /** Whether every station has this page. */
    static boolean isFree(int page) {
        return page >= FIRST_PAGE && page <= PAGES;
    }
}
