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

import java.util.Collections;
import java.util.SortedMap;
import java.util.TreeMap;

/**
 * What a player has in one base, for the menu.
 *
 * @param stacks how many slots are used, by the number of the compartment; the first one is always there
 * @param isDelivered whether something new waits to be put in
 */
record Shelf(SortedMap<Integer, Integer> stacks, boolean isDelivered) {

    static final Shelf EMPTY = new Shelf(new TreeMap<>(Collections.singletonMap(Compartment.FIRST, 0)), false);

    Shelf with(int number, int used) {
        SortedMap<Integer, Integer> more = new TreeMap<>(this.stacks);
        more.put(number, used);
        return new Shelf(more, this.isDelivered);
    }

    Shelf withDelivery() {
        return new Shelf(this.stacks, true);
    }

    Shelf and(Shelf other) {
        SortedMap<Integer, Integer> all = new TreeMap<>(this.stacks);
        other.stacks.forEach((number, used) -> all.merge(number, used, Math::max));
        return new Shelf(all, this.isDelivered || other.isDelivered);
    }

    /** The number of the one that can be bought. */
    int next() {
        return this.stacks.lastKey() + 1;
    }
}
