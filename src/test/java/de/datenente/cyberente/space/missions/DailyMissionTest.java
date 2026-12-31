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
package de.datenente.cyberente.space.missions;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class DailyMissionTest {

    private static final UUID PLAYER = new UUID(1, 2);
    private static final LocalDate TODAY = LocalDate.of(2026, 5, 4);
    private static final List<Mission> MISSIONS = Stream.of("a", "b", "c")
            .map(id -> TestMissions.mission(id, MissionType.MINING, Requirement.NONE))
            .toList();

    @Test
    void aDayHasOneMissionAndTheDaysDiffer() {
        Set<String> chosen = new HashSet<>();
        for (int day = 0; day < 40; day++) {
            LocalDate date = TODAY.plusDays(day);
            Optional<DailyMission> daily = DailyMission.choose(MISSIONS, PLAYER, Leader.LUNA, date);
            assertEquals(daily, DailyMission.choose(MISSIONS, PLAYER, Leader.LUNA, date));
            chosen.add(daily.orElseThrow().mission());
        }
        assertEquals(Set.of("a", "b", "c"), chosen);
        assertTrue(DailyMission.choose(List.of(), PLAYER, Leader.LUNA, TODAY).isEmpty());
    }

    @Test
    void itCountsOnce() {
        DailyMission daily = new DailyMission(TODAY, "a", false);
        assertTrue(daily.isOpen(MISSIONS.getFirst()));
        assertFalse(daily.isOpen(MISSIONS.getLast()));
        assertFalse(daily.asTaken().isOpen(MISSIONS.getFirst()));
    }

    @Test
    void itIsSavedAsItIs() {
        SQLDailyMission row = new SQLDailyMission("server", PLAYER.toString(), Leader.LUNA.id());
        DailyMission daily = new DailyMission(TODAY, "a", true);
        row.store(daily);
        assertEquals(daily, row.daily());
    }
}
