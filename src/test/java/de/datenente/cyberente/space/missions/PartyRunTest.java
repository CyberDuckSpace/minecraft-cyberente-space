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
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.datenente.cyberente.party.Party;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class PartyRunTest {

    private final Mission mission = TestMissions.mission("crystals", MissionType.MINING, Requirement.NONE);

    private Assignment of(PartyRun run, UUID player) {
        return run.assignment(player, this.mission).orElseThrow();
    }

    @Test
    void togetherThereIsOneCount() {
        PartyRun run = TestParties.run(PartyMode.TOGETHER, 1, Map.of(), true, 1);
        Assignment anna = of(run, TestParties.ANNA);
        Assignment ben = of(run, TestParties.BEN);
        assertEquals(anna.stepId(), ben.stepId());
        assertEquals(1, anna.missing());
        assertTrue(anna.isParty() && anna.progress().tracked());
        assertTrue(run.isRunOf(anna));
        assertFalse(run.isRunOf(Assignment.of(TestParties.ANNA, this.mission, new MissionProgress(0, true, 1, 0))));
    }

    /** Same places, but what one finds is of no use to the others. */
    @Test
    void aloneTheTargetIsTheSameAndTheCountIsNot() {
        PartyRun run =
                TestParties.run(PartyMode.ALONE, 0, Map.of(TestParties.ANNA, new PartyRun.Worker(1, false)), true, 1);
        Assignment anna = of(run, TestParties.ANNA);
        Assignment ben = of(run, TestParties.BEN);
        assertEquals(anna.stageSeed(), ben.stageSeed());
        assertEquals(anna.at(0).stepSeed(), ben.stepSeed());
        assertNotEquals(anna.stageId(), ben.stageId());
        assertTrue(anna.stageId().startsWith(TestParties.ANNA.toString()));
        assertEquals(1, anna.missing());
        assertEquals(2, ben.missing());
    }

    @Test
    void whoIsDoneHasNothingToDoWhileTheOthersWork() {
        PartyRun run =
                TestParties.run(PartyMode.ALONE, 0, Map.of(TestParties.ANNA, new PartyRun.Worker(2, true)), true, 1);
        assertTrue(run.assignment(TestParties.ANNA, this.mission).isEmpty());
        assertTrue(run.isFinishedFor(TestParties.ANNA, this.mission));
        assertTrue(run.assignment(TestParties.BEN, this.mission).isPresent());
    }

    @Test
    void onlyWhatIsLeftOfOthersHasToBeSettled() {
        Party party = new TestParties().set(TestParties.ANNA, TestParties.BEN);
        PartyRun.Worker working = new PartyRun.Worker(1, false);
        PartyRun.Worker done = new PartyRun.Worker(2, true);
        assertFalse(isUnsettled(party, Map.of(TestParties.ANNA, working)));
        assertTrue(isUnsettled(party, Map.of(TestParties.CARLA, working)));
        assertFalse(isUnsettled(party, Map.of(TestParties.CARLA, done)), "stays, against coming back for more");
        assertTrue(isUnsettled(party, Map.of(TestParties.ANNA, done, TestParties.BEN, done)), "is over");
        assertFalse(PartyDatabase.isUnsettled(TestParties.run(PartyMode.TOGETHER, 1, Map.of(), true, 1), party));
    }

    private Assignment own() {
        return Assignment.of(TestParties.ANNA, this.mission, new MissionProgress(0, true, 1, 0));
    }

    @Test
    void aSharedMissionGoesOnWhereItWas() {
        for (PartyMode mode : PartyMode.values()) {
            PartyRun run = TestParties.shared(mode, true, 1);
            Assignment anna = of(run, TestParties.ANNA);
            Assignment ben = of(run, TestParties.BEN);
            assertEquals(own().stepId(), anna.stepId(), "what she carries is still good");
            assertEquals(own().stepSeed(), anna.stepSeed());
            assertEquals(own().stageSeed(), ben.stageSeed(), "the same target for all");
            assertEquals(1, anna.progress().delivered());
            assertEquals(mode == PartyMode.TOGETHER ? 1 : 0, ben.progress().delivered());
            assertEquals(5000, ben.progress().usedMillis());
            assertEquals(mode == PartyMode.TOGETHER, anna.stageId().equals(ben.stageId()));
            assertTrue(run.isRunOf(anna) && run.isRunOf(ben));
            assertFalse(run.isRunOf(own()), "an old menu");
        }
    }

    /** She can accept the same stage again: what belongs to it must not count for both. */
    @Test
    void withoutWhoHasSharedItOnlyTheTargetStays() {
        Party rest = new TestParties().set(TestParties.BEN, TestParties.CARLA);
        assertTrue(PartyDatabase.isUnsettled(TestParties.shared(PartyMode.TOGETHER, true, 1), rest));
        PartyRun run = TestParties.shared(PartyMode.TOGETHER, false, 2);
        assertFalse(PartyDatabase.isUnsettled(run, rest));
        Assignment ben = of(run, TestParties.BEN);
        assertNotEquals(own().stageId(), ben.stageId());
        assertEquals(own().stepSeed(), ben.stepSeed());
        assertEquals(1, ben.progress().delivered());
    }

    private static boolean isUnsettled(Party party, Map<UUID, PartyRun.Worker> workers) {
        return PartyDatabase.isUnsettled(TestParties.run(PartyMode.ALONE, 0, workers, true, 1), party);
    }
}
