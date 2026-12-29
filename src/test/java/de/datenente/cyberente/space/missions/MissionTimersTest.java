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
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.OptionalLong;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class MissionTimersTest {

    private static final UUID PLAYER = new UUID(1, 2);

    private final Mission mission = TestMissions.mission("crystals", MissionType.MINING, Requirement.NONE);
    private final MissionTimers timers = new MissionTimers();
    private final List<Long> saved = new ArrayList<>();

    private static Mission limited(Mission of, Failing failing) {
        return new Mission(
                of.id(),
                of.name(),
                "",
                of.type(),
                of.leaders(),
                of.requirement(),
                of.task(),
                true,
                of.stages(),
                of.work(),
                failing);
    }

    private Assignment assignment(long usedMillis) {
        Mission limited = limited(this.mission, new Failing(10_000, Set.of()));
        return Assignment.of(
                PLAYER, limited, MissionProgress.NONE.accept(limited).withUsedMillis(usedMillis));
    }

    private void save() {
        this.timers.save(assignment -> true, (assignment, used) -> this.saved.add(used));
    }

    @Test
    void theTimeRunsOnWhereItWasSaved() {
        assertEquals(OptionalLong.of(6000), this.timers.left(assignment(4000)));
        this.timers.count(assignment(4000), 1000);
        // The board still knows the old number
        this.timers.count(assignment(4000), 1000);
        assertEquals(OptionalLong.of(4000), this.timers.left(assignment(4000)));
        save();
        save();
        assertEquals(List.of(6000L), this.saved, "saved once");
        // Counted by another server meanwhile
        assertEquals(OptionalLong.of(1000), this.timers.left(assignment(9000)));
        this.timers.count(assignment(9000), 5000);
        assertEquals(OptionalLong.of(0), this.timers.left(assignment(9000)));
    }

    @Test
    void whatIsAcceptedAgainStartsAnew() {
        this.timers.count(assignment(0), 3000);
        this.timers.forget(assignment -> assignment.player().equals(PLAYER));
        assertEquals(OptionalLong.of(10_000), this.timers.left(assignment(0)));
        save();
        assertTrue(this.saved.isEmpty());
    }

    @Test
    void mostMissionsHaveNoLimit() {
        assertTrue(this.timers
                .left(Assignment.of(PLAYER, this.mission, MissionProgress.NONE.accept(this.mission)))
                .isEmpty());
        assertTrue(
                this.timers
                        .left(Assignment.of(PLAYER, assignment(0).mission(), MissionProgress.NONE))
                        .isEmpty(),
                "not accepted");
    }

    @Test
    void aFarStageGetsMoreTime() {
        Failing failing = new Failing(600_000, Set.of());
        assertEquals(600_000, failing.limitMillis(new MissionStage(3, 0, 0, 0, List.of())));
        MissionStage far = new MissionStage(3, 0, 0, 0, List.of(), new Distance(300, 650), 0);
        assertEquals(1_200_000, failing.limitMillis(far));
    }
}
