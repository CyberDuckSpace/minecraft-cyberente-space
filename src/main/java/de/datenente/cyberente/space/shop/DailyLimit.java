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
package de.datenente.cyberente.space.shop;

/**
 * How much a player can earn with selling on one day, on all servers together: a fixed number, or a share of what the dearest
 * thing in the shop costs.
 *
 * @param coins 0 for a share
 * @param percent of the dearest price; 0 for a fixed number
 */
record DailyLimit(int coins, int percent) {

    private static final long HUNDRED = 100;

    /** While nothing is for sale there is nothing to take a share of. */
    private static final long WITHOUT_OFFERS = 500;

    static DailyLimit fixed(int coins) {
        return new DailyLimit(coins, 0);
    }

    static DailyLimit share(int percent) {
        return new DailyLimit(0, percent);
    }

    /** @param dearest price in the shop at the moment, 0 if nothing is for sale */
    long of(long dearest) {
        if (this.percent == 0) return this.coins;
        return dearest == 0 ? WITHOUT_OFFERS : Math.max(1, dearest * this.percent / HUNDRED);
    }
}
