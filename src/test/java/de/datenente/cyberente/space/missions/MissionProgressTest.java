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

import java.util.Optional;
import org.junit.jupiter.api.Test;

class MissionProgressTest {

    @Test
    void crystalsCanBeHandedInInParts() {
        MissionProgress progress = MissionProgress.NONE.accept().deliver(5);
        assertEquals(new MissionProgress(0, true, 5, 0), progress);
        assertEquals(3, progress.missing());

        MissionProgress finished = progress.deliver(3);

        assertEquals(new MissionProgress(1, false, 0, 1), finished);
        assertEquals(Optional.of(MissionStage.FIRST), finished.reward());
        assertEquals(MissionStage.SECOND, finished.stage());
    }

    @Test
    void theLastStageRepeats() {
        MissionProgress progress = MissionProgress.NONE;
        for (int goal : new int[] {8, 16, 32, 32, 32}) {
            progress = progress.accept().deliver(goal);
            assertFalse(progress.active());
        }
        assertEquals(5, progress.completed());
        assertEquals(Optional.of(MissionStage.THIRD), progress.reward());
    }

    @Test
    void acceptingAgainKeepsWhatIsDelivered() {
        MissionProgress progress = MissionProgress.NONE.accept().deliver(4);
        assertEquals(progress, progress.accept());
    }

    @Test
    void neverMoreThanMissing() {
        MissionProgress active = MissionProgress.NONE.accept();
        assertThrows(IllegalArgumentException.class, () -> active.deliver(9));
        assertThrows(IllegalArgumentException.class, () -> MissionProgress.NONE.deliver(1));
    }

    @Test
    void aDueRewardSurvivesTheNextMission() {
        MissionProgress progress = MissionProgress.NONE.accept().deliver(8).accept();
        assertTrue(progress.active());
        assertEquals(1, progress.rewardDue());
        assertTrue(progress.withRewardDue(0).reward().isEmpty());
    }
}
