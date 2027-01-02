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
package de.datenente.cyberente.space.rounds;

import de.datenente.cyberente.money.Amounts;
import de.datenente.cyberente.space.rooms.RoomSettings;
import java.util.OptionalLong;
import java.util.regex.Pattern;

/**
 * What whoever opens a round has chosen.
 *
 * @param stake everybody pays it at the start, 0 for nothing
 */
public record RoundSettings(RoundMode mode, RoundGoal goal, long stake) implements RoomSettings {

    static final int PLACES = 16;

    /** There is no limit but that an account has to have room for the pot. */
    static final long MAX_STAKE = Amounts.MAX / PLACES;

    /** As many digits as that has; dots only between thousands, as amounts are shown. */
    private static final Pattern AMOUNT = Pattern.compile("\\d{1,14}|\\d{1,3}(\\.\\d{3}){1,4}");

    @Override
    public boolean isOpen() {
        return true;
    }

    @Override
    public int places() {
        return PLACES;
    }

    /** What a player typed; empty if it is no whole number from 0 on. */
    static OptionalLong stake(String text) {
        if (!AMOUNT.matcher(text).matches()) return OptionalLong.empty();
        long stake = Long.parseLong(text.replace(".", ""));
        return stake <= MAX_STAKE ? OptionalLong.of(stake) : OptionalLong.empty();
    }
}
