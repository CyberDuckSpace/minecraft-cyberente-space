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
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class MissionProgressTest {

    private static final List<MissionStage> STAGES = List.of(stage(1, 8), stage(2, 16), stage(3, 32));
    private static final Mission MISSION = mission(true, STAGES);

    private static MissionStage stage(int number, int goal) {
        return new MissionStage(number, goal, 0, 0, List.of());
    }

    private static Mission mission(boolean repeatLast, List<MissionStage> stages) {
        return new Mission("test", "Test", "", mock(), repeatLast, stages);
    }

    @Test
    void crystalsCanBeHandedInInParts() {
        MissionProgress progress = MissionProgress.NONE.accept(MISSION).deliver(MISSION, 5);
        assertEquals(new MissionProgress(0, true, 5, 0), progress);
        assertEquals(3, progress.missing(MISSION));

        MissionProgress finished = progress.deliver(MISSION, 3);

        assertEquals(new MissionProgress(1, false, 0, 1), finished);
        assertEquals(Optional.of(STAGES.getFirst()), finished.reward(MISSION));
        assertEquals(STAGES.get(1), finished.stage(MISSION));
    }

    @Test
    void theLastStageRepeats() {
        MissionProgress progress = MissionProgress.NONE;
        for (int goal : new int[] {8, 16, 32, 32, 32}) {
            progress = progress.accept(MISSION).deliver(MISSION, goal);
            assertFalse(progress.active());
        }
        assertEquals(5, progress.completed());
        assertEquals(Optional.of(STAGES.getLast()), progress.reward(MISSION));
    }

    @Test
    void acceptingAgainKeepsWhatIsDelivered() {
        MissionProgress progress = MissionProgress.NONE.accept(MISSION).deliver(MISSION, 4);
        assertEquals(progress, progress.accept(MISSION));
    }

    @Test
    void neverMoreThanMissing() {
        MissionProgress active = MissionProgress.NONE.accept(MISSION);
        assertThrows(IllegalArgumentException.class, () -> active.deliver(MISSION, 9));
        assertThrows(IllegalArgumentException.class, () -> MissionProgress.NONE.deliver(MISSION, 1));
    }

    @Test
    void aDueRewardSurvivesTheNextMission() {
        MissionProgress progress =
                MissionProgress.NONE.accept(MISSION).deliver(MISSION, 8).accept(MISSION);
        assertTrue(progress.active());
        assertEquals(1, progress.rewardDue());
        assertTrue(progress.withRewardDue(0).reward(MISSION).isEmpty());
    }

    @Test
    void whatIsDoneOutsideCountsOneByOne() {
        assertEquals(MissionProgress.NONE, MissionProgress.NONE.advance(MISSION));
        MissionProgress almost = new MissionProgress(0, true, 7, 0);
        assertEquals(almost, new MissionProgress(0, true, 6, 0).advance(MISSION));
        MissionProgress finished = almost.advance(MISSION);
        assertEquals(new MissionProgress(1, false, 0, 1), finished);
        assertEquals(finished, finished.advance(MISSION));
    }

    @Test
    void aMissionCanEnd() {
        Mission once = mission(false, List.of(stage(1, 1)));
        MissionProgress progress = MissionProgress.NONE.accept(once).deliver(once, 1);
        assertTrue(progress.isFinished(once));
        assertEquals(progress, progress.accept(once));
        assertFalse(progress.isFinished(MISSION));
    }

    @Test
    void aMissionCanGetSmaller() {
        MissionProgress progress = new MissionProgress(2, true, 20, 3);
        Mission smaller = mission(true, List.of(stage(1, 8)));
        assertEquals(1, progress.missing(smaller));
        assertEquals(Optional.of(smaller.stages().getFirst()), progress.reward(smaller));
        assertEquals(3, progress.deliver(smaller, 1).completed());
    }
}
