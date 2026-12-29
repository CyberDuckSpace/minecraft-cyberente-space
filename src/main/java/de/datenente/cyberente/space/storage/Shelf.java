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

import java.util.SortedMap;
import java.util.TreeMap;

/**
 * What a player has in one base, for the menu.
 *
 * @param pages by their number; the first one is always there
 * @param isDelivered whether something new waits to be put in
 */
record Shelf(SortedMap<Integer, Page> pages, boolean isDelivered) {

    /** @param used how many of its slots have something in them */
    record Page(int used, int slots) {}

    static final Shelf EMPTY =
            new Shelf(new TreeMap<>(), false).with(Compartment.FIRST, new Page(0, Growth.FIRST_SLOTS));

    Shelf with(int number, Page page) {
        SortedMap<Integer, Page> more = new TreeMap<>(this.pages);
        more.put(number, page);
        return new Shelf(more, this.isDelivered);
    }

    Shelf withDelivery() {
        return new Shelf(this.pages, true);
    }

    Shelf and(Shelf other) {
        SortedMap<Integer, Page> all = new TreeMap<>(this.pages);
        other.pages.forEach((number, page) -> all.merge(
                number,
                page,
                (one, two) -> new Page(Math.max(one.used(), two.used()), Math.max(one.slots(), two.slots()))));
        return new Shelf(all, this.isDelivered || other.isDelivered);
    }

    int used() {
        return this.pages.values().stream().mapToInt(Page::used).sum();
    }

    int slots() {
        return this.pages.values().stream().mapToInt(Page::slots).sum();
    }

    /** For {@link Growth#next}. */
    SortedMap<Integer, Integer> sizes() {
        SortedMap<Integer, Integer> sizes = new TreeMap<>();
        this.pages.forEach((number, page) -> sizes.put(number, page.slots()));
        return sizes;
    }
}
