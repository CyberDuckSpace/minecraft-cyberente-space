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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import de.datenente.cyberente.party.JoinWarning;
import de.datenente.cyberente.party.Party;
import de.datenente.cyberente.party.PartyMember;
import de.datenente.cyberente.party.PartyRole;
import de.datenente.cyberente.scheduler.TaskHandle;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.TestMessages;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Logger;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

/** The memory of the missions of parties, together with the board and what happens in a party. */
class PartyRunsTest {

    private static final UUID ANNA = TestParties.ANNA;
    private static final UUID BEN = TestParties.BEN;
    private static final UUID CARLA = TestParties.CARLA;

    private final Mission crystals = TestMissions.mission("crystals", MissionType.MINING, Requirement.NONE);
    private final Mission cows = TestMissions.mission("cows", MissionType.RESCUE, Requirement.NONE);
    private final MissionRules rules = new MissionRules(List.of(this.crystals, this.cows));
    private final TestParties parties = new TestParties();
    private final PartyDatabase database = mock();
    private final MissionDatabase missions = mock();
    private final PartyRuns runs = new PartyRuns(this.database, this.rules, () -> Optional.of(this.parties.parties));
    private final MissionBoard board = new MissionBoard(this.missions, this.rules, this.runs, () -> true);
    private final PartyNews news = mock();
    private final PartyWatch watch = new PartyWatch(
            Logger.getAnonymousLogger(), TestMessages.bundled(), this.missions, this.board, this.runs, this.news);
    private final List<Integer> told = new ArrayList<>();

    @BeforeEach
    void everybodyIsOnline() {
        when(this.missions.load(any())).thenReturn(new CompletableFuture<>());
        for (UUID player : List.of(ANNA, BEN, CARLA)) {
            this.board.arrive(player(player));
            this.board.learn(player, Map.of("cows", new MissionProgress(3, true, 1, 0)));
        }
        this.runs.onChange((party, before, after, informed) -> this.told.add(after.version()));
        when(this.database.dissolve(any())).thenReturn(CompletableFuture.completedFuture(null));
        when(this.database.settle(any())).thenReturn(CompletableFuture.completedFuture(Optional.empty()));
    }

    private static Player player(UUID id) {
        Player player = mock();
        when(player.getUniqueId()).thenReturn(id);
        return player;
    }

    private static PartyRun together(int delivered, boolean active, int version) {
        return TestParties.run(PartyMode.TOGETHER, delivered, Map.of(), active, version);
    }

    private void refresh(PartyRun... all) {
        when(this.database.load(any())).thenReturn(CompletableFuture.completedFuture(List.of(all)));
        this.runs.refresh(this.parties.parties).join();
    }

    /** What the database answers to counting. */
    private void counted(PartyRun after) {
        when(this.database.advance(any(), any(), anyInt(), anyBoolean(), any(), any()))
                .thenReturn(CompletableFuture.completedFuture(new PartyDatabase.Advance(after, true, List.of())));
        this.runs
                .advance(this.runs.assignment(ANNA).orElseThrow(), 1, false, null, null, null)
                .join();
    }

    private String tracked(UUID player) {
        return this.board.tracked(player).orElseThrow().mission().id();
    }

    @Test
    void theMissionOfThePartyComesFirstAndTheOwnOneRests() {
        assertTrue(this.board.runs(ANNA).isEmpty(), "nothing is taken before the parties are known");
        this.parties.set(ANNA, BEN);
        refresh(together(0, true, 1));
        assertEquals("crystals", tracked(ANNA));
        assertEquals("crystals", tracked(BEN));
        assertEquals("cows", tracked(CARLA));
        assertEquals(2, this.board.accepted(ANNA).size());
        assertTrue(this.board.runs(ANNA).orElseThrow().containsAll(List.of("party/run", ANNA + "/cows/3")));

        // Out of the party the own one goes on, the others keep theirs
        this.parties.set(BEN, CARLA);
        assertEquals("cows", tracked(ANNA));
        assertEquals("crystals", tracked(CARLA));
        assertEquals(1, this.board.accepted(ANNA).getFirst().progress().delivered());
    }

    @Test
    void everybodyOnThisServerWorksTogether() {
        this.parties.set(ANNA, BEN, new UUID(7, 7));
        refresh(together(0, true, 1));
        assertEquals(List.of(BEN, ANNA), this.board.workers(BEN, "party/run"));
        assertEquals(List.of(ANNA, BEN), this.board.workers(CARLA, "party/run"));
        assertEquals(List.of(CARLA), this.board.workers(CARLA, CARLA + "/cows/3"));
        assertTrue(this.board.workers(ANNA, ANNA + "/cows/3").isEmpty(), "it rests");
    }

    @Test
    void theFirstLookIsQuietAndEachStepIsToldOnce() {
        this.parties.set(ANNA, BEN);
        refresh(together(0, true, 1));
        assertTrue(this.told.isEmpty());
        counted(together(1, true, 2));
        refresh(together(1, true, 2));
        assertEquals(List.of(2), this.told);
        // Made on another server
        refresh(together(2, false, 3));
        assertEquals(List.of(2, 3), this.told);
        assertEquals("cows", tracked(ANNA));
    }

    @Test
    void anOldAnswerChangesNothing() {
        this.parties.set(ANNA, BEN);
        refresh(together(1, true, 5));
        counted(together(0, true, 4));
        assertEquals(1, this.runs.assignment(BEN).orElseThrow().progress().delivered());
    }

    @Test
    void whatHappenedWhileTheServerWasOffIsMadeUpFor() {
        refresh(together(0, true, 1));
        verify(this.database).dissolve(TestParties.PARTY);
        Party rest = this.parties.set(ANNA, BEN);
        refresh(TestParties.run(PartyMode.ALONE, 0, Map.of(CARLA, new PartyRun.Worker(1, false)), true, 2));
        verify(this.database).settle(rest);
    }

    @Test
    void nobodyCountsForAPartyTheyHaveLeft() {
        this.parties.set(ANNA, BEN);
        refresh(together(0, true, 1));
        Assignment shown = this.runs.assignment(ANNA).orElseThrow();
        this.parties.set(BEN, CARLA);
        assertFalse(this.runs.advance(shown, 1, false, null, null, null).join().isCounted());
        verify(this.database, never()).advance(any(), any(), anyInt(), anyBoolean(), any(), any());
    }

    @Test
    void switchedOffThereAreNoParties() {
        PartyRuns off = new PartyRuns(this.database, this.rules, Optional::empty);
        assertTrue(off.isKnown());
        assertTrue(off.assignment(ANNA).isEmpty());
        assertTrue(off.acceptingFor(ANNA).isEmpty());
    }

    // region Joining and leaving
    private static PartyMember member(UUID player) {
        return new PartyMember(player, "somebody", PartyRole.MEMBER, true);
    }

    private void join(UUID player) {
        when(this.missions.cancel(any(), any()))
                .thenReturn(CompletableFuture.completedFuture(new MissionDatabase.Change(Map.of(), true)));
        this.watch.joined(this.parties.set(ANNA, BEN), member(player));
    }

    @Test
    void joiningEndsTheMissionThePlayerWasWarnedAbout() {
        ArgumentCaptor<JoinWarning> warning = ArgumentCaptor.captor();
        this.watch.start(this.parties.parties, mock());
        verify(this.parties.parties).addJoinWarning(warning.capture());
        assertTrue(warning.getValue().warning(player(BEN)).isPresent());
        join(BEN);
        verify(this.missions).cancel(BEN, Assignment.of(BEN, this.cows, new MissionProgress(3, true, 1, 0)));
        assertTrue(this.board.accepted(BEN).isEmpty());
        verify(this.news).ended(BEN, this.cows);

        // Once: the next party has a warning of its own
        join(BEN);
        verify(this.missions).cancel(any(), any());
    }

    /** For example on another server: nothing is lost without a warning. */
    @Test
    void joiningWithoutAWarningEndsNothing() {
        join(BEN);
        verify(this.missions, never()).cancel(any(), any());
        assertEquals("cows", tracked(BEN));
    }

    @Test
    void whoLeavesLosesTheMissionAndTheOthersKeepIt() {
        this.parties.set(ANNA, BEN, CARLA);
        PartyRun run = together(1, true, 1);
        refresh(run);
        Party rest = this.parties.set(BEN, CARLA);
        this.watch.left(rest, member(ANNA));
        verify(this.news).lost(ANNA, run);
        verify(this.database).settle(rest);
        assertEquals("crystals", tracked(BEN));
    }

    @Test
    void withThePartyTheMissionEnds() {
        Party last = this.parties.set(ANNA);
        PartyRun run = together(1, true, 1);
        refresh(run);
        this.parties.set();
        this.watch.dissolved(last);
        verify(this.news).lost(ANNA, run);
        verify(this.database).dissolve(TestParties.PARTY);
        assertEquals("cows", tracked(ANNA));
    }
    // endregion

    @Test
    void theMissionFailsForEverybodyOnce() {
        this.parties.set(ANNA, BEN);
        refresh(together(1, true, 1));
        List<String> heard = new ArrayList<>();
        TaskScheduler scheduler = mock();
        when(scheduler.runGlobal(any())).thenAnswer(call -> {
            call.getArgument(0, Runnable.class).run();
            return TaskHandle.NONE;
        });
        MissionEvents events = new MissionEvents(scheduler);
        events.add(new MissionListener() {
            @Override
            public void failed(UUID player, Mission mission, FailReason reason) {
                heard.add(player + " " + mission.id() + " " + reason);
            }

            @Override
            public void cancelled(UUID player, Mission mission) {
                heard.add("cancelled");
            }
        });
        this.runs.onChange(new PartyNews(
                events,
                mock(),
                TestMessages.bundled(),
                this.rules,
                this.board,
                this.runs,
                mock(),
                mock(),
                id -> id.equals(CARLA) ? null : player(id)));
        PartyRun failed = new PartyRun(
                TestParties.PARTY,
                "run",
                "crystals",
                1,
                PartyMode.TOGETHER,
                1,
                null,
                Map.of(),
                false,
                FailReason.CARGO_DESTROYED,
                0,
                null,
                2);
        when(this.database.fail(any(), any(), any()))
                .thenReturn(CompletableFuture.completedFuture(Optional.of(failed)));
        assertTrue(this.runs
                .fail(this.runs.assignment(ANNA).orElseThrow(), FailReason.CARGO_DESTROYED)
                .join());
        refresh(failed);
        assertEquals(List.of(ANNA + " crystals CARGO_DESTROYED", BEN + " crystals CARGO_DESTROYED"), heard);
        assertEquals("cows", tracked(ANNA), "the own one goes on");
    }
}
