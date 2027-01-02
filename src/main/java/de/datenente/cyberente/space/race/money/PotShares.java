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
package de.datenente.cyberente.space.race.money;

import de.datenente.cyberente.space.stakes.PotSplit;
import java.util.ArrayList;
import java.util.List;

/** Who gets how much: 60, 30 and 10 % for the first three, with two drivers 70 and 30 %. */
public final class PotShares {

    private static final List<Integer> USUAL = List.of(60, 30, 10);
    private static final List<Integer> DUEL = List.of(70, 30);
    private static final int PERCENT = 100;

    private PotShares() {}

    /** @param drivers who started */
    public static PotSplit among(int drivers) {
        return (pot, finishers) -> split(pot, drivers, finishers);
    }

    /**
     * What is left goes to the first: what does not divide evenly, and the shares of places nobody has reached.
     *
     * @param drivers who started
     * @param finishers how many of them arrived, at least one
     * @return one amount for each place, together the whole pot
     */
    static List<Long> split(long pot, int drivers, int finishers) {
        List<Integer> percents = drivers <= 2 ? DUEL : USUAL;
        List<Long> shares = new ArrayList<>();
        long left = pot;
        for (int place = 1; place < Math.min(finishers, percents.size()); place++) {
            long share = pot * percents.get(place) / PERCENT;
            shares.add(share);
            left -= share;
        }
        shares.addFirst(left);
        return List.copyOf(shares);
    }
}
