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
package de.datenente.cyberente.space.town.residents;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.datenente.cyberente.space.town.TownLayout.Kind;
import de.datenente.cyberente.space.town.residents.DuckAnimation.Activity;
import de.datenente.cyberente.space.town.residents.ResidentSchedule.Stay;
import java.util.EnumSet;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class ResidentScheduleTest {

    private final Random random = new Random(5);

    @ParameterizedTest
    @EnumSource(Townsfolk.class)
    void theDayIsADayAndTheNightIsANight(Townsfolk who) {
        for (long day : new long[] {0, 240_000}) {
            assertFalse(ResidentSchedule.isNight(day + 1000, who));
            assertFalse(ResidentSchedule.isNight(day + 12_000, who));
            assertTrue(ResidentSchedule.isNight(day + 14_000, who));
            assertTrue(ResidentSchedule.isNight(day + 22_900, who));
            assertFalse(ResidentSchedule.isNight(day + 23_999, who));
        }
    }

    @Test
    void theyGoHomeOneAfterTheOther() {
        assertTrue(ResidentSchedule.isNight(12_500, Townsfolk.MATHILDE));
        assertFalse(ResidentSchedule.isNight(12_500, Townsfolk.ANTON));
    }

    @Test
    void whoHasAPostStaysThere() {
        for (int i = 0; i < 50; i++) {
            assertEquals(Optional.empty(), ResidentSchedule.next(Townsfolk.JULE, false, this.random));
        }
    }

    @Test
    void theOthersGoWhereTheyLikeItAndHomeAtNight() {
        Set<Kind> kinds = EnumSet.noneOf(Kind.class);
        for (int i = 0; i < 200; i++) {
            ResidentSchedule.next(Townsfolk.PELLE, false, this.random).ifPresent(kinds::add);
            assertEquals(Optional.empty(), ResidentSchedule.next(Townsfolk.PELLE, true, this.random));
        }
        assertEquals(EnumSet.of(Kind.SWIM, Kind.JETTY), kinds);
    }

    @Test
    void atNightTheySit() {
        assertEquals(
                Activity.SIT,
                ResidentSchedule.stay(Kind.DOOR, true, this.random).activity());
        for (Kind kind : Kind.values()) {
            Stay stay = ResidentSchedule.stay(kind, false, this.random);
            assertTrue(stay.ticks() > 0 && stay.ticks() < 1000, stay.toString());
        }
        assertNotEquals(
                Activity.SIT,
                ResidentSchedule.stay(Kind.SWIM, false, this.random).activity());
    }
}
