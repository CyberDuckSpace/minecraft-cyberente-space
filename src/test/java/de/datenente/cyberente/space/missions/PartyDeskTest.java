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
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.party.Party;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.TestMessages;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Logger;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Sharing a mission a player has started alone. */
class PartyDeskTest {

    private static final UUID ANNA = TestParties.ANNA;
    private static final UUID BEN = TestParties.BEN;

    private final Mission mission = TestMissions.mission("crystals", MissionType.MINING, Requirement.NONE);
    private final MissionProgress started = new MissionProgress(0, true, 1, 0);
    private final Assignment own = Assignment.of(ANNA, this.mission, this.started);
    private final MissionRules rules = new MissionRules(List.of(this.mission));
    private final TestParties parties = new TestParties();
    private final PartyDatabase database = mock();
    private final MissionDatabase missions = mock();
    private final Messages messages = TestMessages.bundled();
    private final TaskScheduler scheduler = mock();
    private final Player anna = mock();
    private final List<String> told = new ArrayList<>();
    private final List<Assignment> followed = new ArrayList<>();
    private final List<UUID> informed = new ArrayList<>();

    @BeforeEach
    void everythingRunsAtOnce() {
        when(this.anna.getUniqueId()).thenReturn(ANNA);
        when(this.mission.task().isOpen()).thenReturn(true);
        when(this.missions.load(any())).thenReturn(new CompletableFuture<>());
        when(this.scheduler.runOn(any(), any(Runnable.class), any())).thenAnswer(call -> {
            call.getArgument(1, Runnable.class).run();
            return mock(ScheduledTask.class);
        });
        doAnswer(call -> this.told.add(
                        PlainTextComponentSerializer.plainText().serialize(call.getArgument(0, Component.class))))
                .when(this.anna)
                .sendMessage(any(Component.class));
    }

    private MissionBoard share(PartyRuns runs, String expected) {
        MissionBoard board = new MissionBoard(this.missions, this.rules, runs, () -> true);
        board.arrive(this.anna);
        board.learn(ANNA, Map.of("crystals", this.started));
        MissionSteps steps = new MissionSteps(Logger.getAnonymousLogger(), this.scheduler, this.messages);
        new PartyDesk(steps, this.messages, this.rules, board, runs, mock())
                .share(this.anna, this.own, PartyMode.TOGETHER, expected, this.followed::add);
        return board;
    }

    private PartyRuns runs() {
        PartyRuns runs = new PartyRuns(this.database, this.rules, () -> Optional.of(this.parties.parties));
        when(this.database.load(any())).thenReturn(CompletableFuture.completedFuture(List.of()));
        runs.refresh(this.parties.parties).join();
        runs.onChange((party, before, after, player) -> this.informed.add(player));
        return runs;
    }

    private void answers(PartyDatabase.Sharing answer) {
        when(this.database.share(any(), any(), any(), anyLong(), any()))
                .thenReturn(CompletableFuture.completedFuture(answer));
    }

    private void isRefused(PartyRuns runs, String why) {
        share(runs, null);
        assertEquals(1, this.told.size());
        assertTrue(this.told.getFirst().contains(why), this.told.toString());
        verify(this.database, never()).share(any(), any(), any(), anyLong(), any());
    }

    @Test
    void theMissionIsThatOfThePartyAndNotTheOwnOneAnyMore() {
        Party party = this.parties.set(ANNA, BEN);
        answers(new PartyDatabase.Sharing(
                TestParties.shared(PartyMode.TOGETHER, true, 1), Map.of("crystals", MissionProgress.NONE), true));
        MissionBoard board = share(runs(), null);
        verify(this.database).share(party, this.own, PartyMode.TOGETHER, 0, null);
        List<Assignment> accepted = board.accepted(ANNA);
        assertEquals(1, accepted.size());
        assertTrue(accepted.getFirst().isParty());
        assertEquals(accepted, this.followed);
        assertTrue(board.runs(ANNA).orElseThrow().contains(this.own.stepId()), "she keeps what she carries");
        assertEquals(List.of(ANNA), this.informed, "the news are for the others");
    }

    /** Somebody else has shared or accepted one at the same moment. */
    @Test
    void theOwnMissionStaysIfSomebodyWasFaster() {
        this.parties.set(ANNA, BEN);
        answers(new PartyDatabase.Sharing(null, Map.of("crystals", this.started), false));
        MissionBoard board = share(runs(), null);
        assertEquals(List.of(this.own), board.accepted(ANNA));
        assertTrue(this.followed.isEmpty());
        assertTrue(this.told.getFirst().contains("nicht mehr aktuell"), this.told.toString());
    }

    @Test
    void itNeedsAParty() {
        isRefused(runs(), "mindestens zwei");
    }

    @Test
    void aPartyOfOneIsNotEnough() {
        this.parties.set(ANNA);
        isRefused(runs(), "mindestens zwei");
    }

    @Test
    void switchedOffItSaysSo() {
        PartyRuns off = new PartyRuns(this.database, this.rules, Optional::empty);
        assertFalse(off.areOn());
        isRefused(off, "ausgeschaltet");
    }

    @Test
    void whatCannotBeDoneAtTheMomentIsNotShared() {
        this.parties.set(ANNA, BEN);
        when(this.mission.task().isOpen()).thenReturn(false);
        isRefused(runs(), "geht gerade nicht");
    }
}
