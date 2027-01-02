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
package de.datenente.cyberente.space.lobby;

/** How often a player left the station in a row. Times are in milliseconds. */
final class FallCount {

    /** What brings a player back. */
    enum Help {
        THROW,
        /** To where they stood last. */
        TELEPORT,
        SPAWN
    }

    /** So often in a row they are thrown back. */
    static final int THROWS = 2;

    /** So long back on the station and the next fall is the first one again. */
    static final long FORGET_AFTER = 30_000;

    /** A player on the way back is still outside at first. */
    static final long PATIENCE = 1_000;

    private int falls;
    private long lastFall = -PATIENCE;
    private long back;
    private boolean isBack = true;

    /** Whether this is still the last fall. */
    boolean isSameFall(long now) {
        return now - this.lastFall < PATIENCE;
    }

    Help fall(long now) {
        if (this.isBack && now - this.back >= FORGET_AFTER) this.falls = 0;
        this.falls++;
        this.lastFall = now;
        this.isBack = false;
        if (this.falls <= THROWS) return Help.THROW;
        return this.falls == THROWS + 1 ? Help.TELEPORT : Help.SPAWN;
    }

    /** The player stands on the station again. */
    void arrive(long now) {
        if (this.isBack) return;
        this.isBack = true;
        this.back = now;
    }

    boolean isBack() {
        return this.isBack;
    }

    long lastFall() {
        return this.lastFall;
    }
}
