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
package de.datenente.cyberente.space.recipes;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.TemporalAdjusters;

/**
 * The week of the recipes, from Monday 4 o'clock of the server to the next. Nothing of it is saved: the recipes follow from the
 * week, so a server that was off has the right ones at once, and the same week never brings others. Thread-safe.
 */
final class RecipeCalendar {

    private static final int HOUR = 4;

    private final Clock clock;

    /** Only {@link #turn} changes it, so everybody notices the new recipes at the same moment. */
    private volatile LocalDate monday;

    RecipeCalendar(Clock clock) {
        this.clock = clock;
        this.monday = now();
    }

    private LocalDate now() {
        return LocalDateTime.now(this.clock)
                .minusHours(HOUR)
                .toLocalDate()
                .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
    }

    /** The day the week began. */
    LocalDate monday() {
        return this.monday;
    }

    /** Whether another week has begun since the last time. */
    boolean turn() {
        LocalDate now = now();
        if (now.equals(this.monday)) return false;
        this.monday = now;
        return true;
    }
}
