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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

class RecipeCalendarTest {

    private static final LocalDate MONDAY = LocalDate.of(2026, 9, 28);

    /** Stands still until somebody sets it. */
    private static final class HandClock extends Clock {

        private LocalDateTime now;

        private HandClock(LocalDateTime now) {
            this.now = now;
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return this.now.toInstant(ZoneOffset.UTC);
        }
    }

    @Test
    void theWeekTurnsOnMondayAtFourAndOnlyOnce() {
        HandClock clock = new HandClock(MONDAY.plusDays(7).atTime(3, 59, 59));
        RecipeCalendar calendar = new RecipeCalendar(clock);
        assertEquals(MONDAY, calendar.monday());
        assertFalse(calendar.turn());

        clock.now = MONDAY.plusDays(7).atTime(4, 0);
        assertEquals(MONDAY, calendar.monday(), "nobody notices before the turn");
        assertTrue(calendar.turn());
        assertEquals(MONDAY.plusDays(7), calendar.monday());
        assertFalse(calendar.turn());
        clock.now = MONDAY.plusDays(13).atTime(23, 0);
        assertFalse(calendar.turn());
    }

    /** Started on Wednesday or on Sunday, or after weeks: always the week it is. */
    @Test
    void aServerThatWasOffHasTheRightWeekAtOnce() {
        for (LocalDateTime start : new LocalDateTime[] {
            MONDAY.atTime(4, 0),
            MONDAY.plusDays(2).atTime(12, 0),
            MONDAY.plusDays(6).atTime(23, 59)
        }) {
            RecipeCalendar calendar = new RecipeCalendar(new HandClock(start));
            assertEquals(MONDAY, calendar.monday(), start.toString());
            assertFalse(calendar.turn(), "the start is no second shuffle");
        }
    }
}
