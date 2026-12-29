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

/**
 * Which slot of a window shows which slot of a compartment. With a bar the last row has buttons; what does not fit above it
 * is on another page.
 *
 * @param slots of the compartment
 */
record StorageLayout(int slots, boolean hasBar) {

    static final int NONE = -1;

    private static final int ROW = 9;

    /** The largest window. */
    private static final int MAX_SIZE = 6 * ROW;

    /** How many slots of the window are above the bar. */
    int perPage() {
        return this.hasBar ? Math.min(this.slots, MAX_SIZE - ROW) : this.slots;
    }

    /** Of the window, the same on every page. */
    int size() {
        return perPage() + (this.hasBar ? ROW : 0);
    }

    int pages() {
        return Math.ceilDiv(this.slots, perPage());
    }

    /**
     * @param page from 0
     * @return the slot of the compartment, or {@link #NONE} for a button and a place that is not there
     */
    int slotAt(int page, int slot) {
        if (slot < 0 || slot >= perPage()) return NONE;
        int inside = page * perPage() + slot;
        return inside < this.slots ? inside : NONE;
    }
}
