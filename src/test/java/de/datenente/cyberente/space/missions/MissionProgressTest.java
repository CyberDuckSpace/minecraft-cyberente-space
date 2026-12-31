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
import java.util.Set;
import org.junit.jupiter.api.Test;

class MissionProgressTest {

    private static final long NOW = 1_000_000_000L;
    private static final List<MissionStage> STAGES = List.of(stage(1, 8), stage(2, 16), stage(3, 32));
    private static final Mission MISSION = mission(true, STAGES);

    private static MissionStage stage(int number, int goal) {
        return new MissionStage(number, goal, 10 * number, 0, List.of());
    }

    private static Mission mission(boolean repeatLast, List<MissionStage> stages) {
        return new Mission(
                "test",
                "Test",
                "",
                MissionType.MINING,
                Set.of(Leader.LUNA),
                Requirement.NONE,
                mock(),
                repeatLast,
                stages,
                FieldWork.NONE,
                Failing.NEVER);
    }

    @Test
    void crystalsCanBeHandedInInParts() {
        MissionProgress progress = MissionProgress.NONE.accept(MISSION).deliver(MISSION, 5, NOW);
        assertEquals(new MissionProgress(0, true, 5, 0), progress);
        assertEquals(3, progress.missing(MISSION));

        MissionProgress finished = progress.deliver(MISSION, 3, NOW);

        assertEquals(new MissionProgress(1, false, 0, 1, 0, NOW, false, 0, false), finished);
        assertEquals(Optional.of(STAGES.getFirst()), finished.reward(MISSION));
        assertEquals(STAGES.get(1), finished.stage(MISSION));
    }

    @Test
    void theLastStageRepeats() {
        MissionProgress progress = MissionProgress.NONE;
        for (int goal : new int[] {8, 16, 32, 32, 32}) {
            progress = progress.accept(MISSION).deliver(MISSION, goal, NOW);
            assertFalse(progress.active());
        }
        assertEquals(5, progress.completed());
        assertEquals(Optional.of(STAGES.getLast()), progress.reward(MISSION));
    }

    @Test
    void acceptingAgainKeepsWhatIsDelivered() {
        MissionProgress progress = MissionProgress.NONE.accept(MISSION).deliver(MISSION, 4, NOW);
        assertEquals(progress, progress.accept(MISSION));
    }

    @Test
    void neverMoreThanMissing() {
        MissionProgress active = MissionProgress.NONE.accept(MISSION);
        assertThrows(IllegalArgumentException.class, () -> active.deliver(MISSION, 9, NOW));
        assertThrows(IllegalArgumentException.class, () -> MissionProgress.NONE.deliver(MISSION, 1, NOW));
    }

    @Test
    void aDueRewardSurvivesTheNextMission() {
        MissionProgress progress =
                MissionProgress.NONE.accept(MISSION).deliver(MISSION, 8, NOW).accept(MISSION);
        assertTrue(progress.active());
        assertEquals(1, progress.rewardDue());
        assertTrue(progress.withRewardDue(0).reward(MISSION).isEmpty());
    }

    @Test
    void whatIsDoneOutsideCountsOneByOne() {
        assertEquals(MissionProgress.NONE, MissionProgress.NONE.advance(MISSION, NOW));
        MissionProgress almost = new MissionProgress(0, true, 7, 0);
        assertEquals(almost, new MissionProgress(0, true, 6, 0).advance(MISSION, NOW));
        MissionProgress finished = almost.advance(MISSION, NOW);
        assertEquals(new MissionProgress(1, false, 0, 1, 0, NOW, false, 0, false), finished);
        assertEquals(finished, finished.advance(MISSION, NOW));
    }

    @Test
    void aMissionCanEnd() {
        Mission once = mission(false, List.of(stage(1, 1)));
        MissionProgress progress = MissionProgress.NONE.accept(once).deliver(once, 1, NOW);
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
        assertEquals(3, progress.deliver(smaller, 1, NOW).completed());
    }

    @Test
    void afterAStageComesABreak() {
        MissionProgress finished = MissionProgress.NONE.accept(MISSION).deliver(MISSION, 8, NOW);
        assertEquals(MissionProgress.BREAK_MILLIS, finished.waitMillis(NOW));
        assertEquals(1, finished.waitMillis(NOW + MissionProgress.BREAK_MILLIS - 1));
        assertEquals(0, finished.waitMillis(NOW + MissionProgress.BREAK_MILLIS));
        // The clock was set back
        assertEquals(MissionProgress.BREAK_MILLIS, finished.waitMillis(NOW - 1_000_000));
        assertEquals(0, MissionProgress.NONE.waitMillis(NOW));
    }

    @Test
    void theDailyMissionDoublesTheCoinsAndStartsNoBreak() {
        MissionProgress daily = MissionProgress.NONE.accept(MISSION).asDaily();
        assertTrue(daily.isDaily());
        assertEquals(20, daily.coins(MISSION));
        assertTrue(daily.deliver(MISSION, 3, NOW).isDaily());

        MissionProgress finished = daily.deliver(MISSION, 8, NOW);

        assertEquals(20, finished.rewardCoins(MISSION));
        assertEquals(0, finished.waitMillis(NOW));
        MissionProgress next = finished.withRewardDue(0).accept(MISSION);
        assertFalse(next.isDaily());
        assertEquals(20, next.coins(MISSION));
        assertEquals(20, next.deliver(MISSION, 16, NOW).rewardCoins(MISSION));
        assertThrows(IllegalStateException.class, finished::asDaily);
    }

    /** Only the accepted stage is given up. */
    @Test
    void cancellingCostsNothing() {
        MissionProgress before = new MissionProgress(4, true, 3, 2, 3, NOW - 60_000, true, 0, false);
        MissionProgress after = before.cancel();
        assertEquals(new MissionProgress(4, false, 0, 2, 3, NOW - 60_000, false, 0, false), after);
        assertEquals(after, after.cancel());
        assertEquals(0, new MissionProgress(4, true, 3, 0).cancel().waitMillis(NOW), "no break");

        MissionProgress daily = MissionProgress.NONE.accept(MISSION).asDaily().cancel();
        assertEquals(MissionProgress.NONE, daily);
        assertFalse(daily.accept(MISSION).isDaily(), "only if it is still the mission of the day");
    }

    @Test
    void onlyAnAcceptedStageIsTracked() {
        assertFalse(MissionProgress.NONE.withTracked(true).tracked());
        MissionProgress tracked = MissionProgress.NONE.accept(MISSION).withTracked(true);
        assertTrue(tracked.deliver(MISSION, 5, NOW).tracked());
        assertFalse(tracked.deliver(MISSION, 8, NOW).tracked());
        assertEquals(5, tracked.deliver(MISSION, 5, NOW).withTracked(false).delivered(), "it keeps its progress");
    }

    /** Rows from before there were breaks and daily missions. */
    @Test
    void anOldRowStillWorks() {
        SQLMission row = new SQLMission("server", "player", "test");
        MissionProgress old = new MissionProgress(4, true, 3, 0);
        row.store(old);
        assertEquals(old, row.progress());
        MissionProgress daily = old.asDaily().deliver(MISSION, 29, NOW);
        row.store(daily);
        assertEquals(daily, row.progress());
    }

    @Test
    void aFailedStageIsOverAndHasABreak() {
        MissionProgress before = new MissionProgress(4, true, 3, 2, 5, 0, true, 9000, true);
        assertTrue(before.isDaily());
        MissionProgress after = before.fail(NOW);
        assertEquals(new MissionProgress(4, false, 0, 2, 0, NOW, false, 0, true), after);
        assertEquals(MissionProgress.BREAK_MILLIS, after.waitMillis(NOW));
        assertEquals(after, after.fail(NOW + 1), "it is over already");
        assertEquals(0, after.accept(MISSION).usedMillis());
    }

    @Test
    void anAdminChangesTheBreak() {
        MissionProgress progress = MissionProgress.NONE.withBreak(60_000, NOW);
        assertEquals(60_000, progress.waitMillis(NOW));
        assertEquals(0, progress.waitMillis(NOW + 60_000));
        assertEquals(0, progress.withBreak(0, NOW).waitMillis(NOW));
    }
}
