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
package de.datenente.cyberente.space.rounds;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.TaskHandle;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.payments.Cashier.Outcome;
import de.datenente.cyberente.space.stakes.GameResult;
import de.datenente.cyberente.space.stakes.Stakes;
import de.datenente.cyberente.space.worlds.WorldChangedEvent;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Logger;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerQuitEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** The way of a round: everybody pays once, and the pot goes to the winners or back. */
class RoundsTest {

    private static final long STAKE = 25;

    /** Longer than the players need to arrive and the countdown. */
    private static final int LONG_ENOUGH = 30;

    private final TaskScheduler scheduler = mock(TaskScheduler.class);
    private final Stakes stakes = mock(Stakes.class);
    private final RoundThings things = mock(RoundThings.class);
    private final World islands = mock(World.class);
    private final World elsewhere = mock(World.class);
    private final Map<UUID, Player> online = new HashMap<>();
    private final Messages messages = Messages.bundled(Logger.getAnonymousLogger());
    private final CountingGoal goal = new CountingGoal(
            this.messages,
            new RoundGoal.About("rounds.go", "rounds.go", Material.STONE, RoundRule.LAST, RoundHands.EMPTY, 1),
            (score, player) -> Component.empty());
    private final Mode mode = new Mode();
    private final Player anna = player("Anna");
    private final Player ben = player("Ben");
    private final Player cora = player("Cora");
    private Instant now = Instant.EPOCH;
    private Rounds rounds;

    /** A game where everybody arrives at once. */
    private final class Mode implements RoundMode {

        private boolean isOpen = true;
        private CompletableFuture<Boolean> way = CompletableFuture.completedFuture(true);

        @Override
        public Component name() {
            return Component.text("Test");
        }

        @Override
        public String permission() {
            return "test";
        }

        @Override
        public List<RoundGoal> goals() {
            return List.of(RoundsTest.this.goal);
        }

        @Override
        public boolean isOpen() {
            return this.isOpen;
        }

        @Override
        public boolean isHere(World world) {
            return world.equals(RoundsTest.this.islands);
        }

        @Override
        public boolean isReady(Player player) {
            return true;
        }

        @Override
        public CompletableFuture<Boolean> bring(Player player) {
            return this.way;
        }
    }

    private Player player(String name) {
        Player player = mock(Player.class);
        UUID id = UUID.nameUUIDFromBytes(name.getBytes());
        when(player.getUniqueId()).thenReturn(id);
        when(player.getName()).thenReturn(name);
        when(player.getWorld()).thenReturn(this.islands);
        when(player.hasPermission("test")).thenReturn(true);
        this.online.put(id, player);
        return player;
    }

    @BeforeEach
    void setUp() {
        when(this.scheduler.runOn(any(), any(), any())).thenAnswer(call -> {
            call.<Runnable>getArgument(1).run();
            return mock(TaskHandle.class);
        });
        when(this.stakes.collect(any(), any(), anyLong())).thenAnswer(call -> {
            Map<UUID, Outcome> outcomes = new HashMap<>();
            call.<Collection<UUID>>getArgument(1).forEach(player -> outcomes.put(player, Outcome.PAID));
            return CompletableFuture.completedFuture(outcomes);
        });
        when(this.things.putAway(any())).thenReturn(true);
        Clock clock = mock(Clock.class);
        when(clock.instant()).thenAnswer(call -> this.now);
        this.rounds = new Rounds(
                new RoundServices(
                        Logger.getAnonymousLogger(),
                        this.scheduler,
                        this.messages,
                        () -> this.stakes,
                        Optional::empty,
                        this.things,
                        this.online::get),
                clock);
    }

    // region Steps
    private void gather(long stake) {
        assertTrue(this.rounds.open(this.anna, new RoundSettings(this.mode, this.goal, stake)));
        UUID room = this.rounds.open().getFirst().id();
        assertTrue(this.rounds.join(this.ben, room));
        assertTrue(this.rounds.join(this.cora, room));
    }

    private void start(long stake) {
        gather(stake);
        this.rounds.start(this.anna);
    }

    private void pass(int seconds) {
        for (int second = 0; second < seconds; second++) this.rounds.second();
    }

    private void play(long stake) {
        start(stake);
        pass(10);
    }

    private void lose(Player player) {
        this.goal.score(player).orElseThrow().out(player.getUniqueId());
    }

    private void isSettledFor(Player... winners) {
        List<UUID> ids = List.of(winners).stream().map(Player::getUniqueId).toList();
        verify(this.stakes, times(1)).settle(any(), eq(GameResult.equal(ids)), any());
        verify(this.stakes, never()).giveBackAll(any());
    }

    private void isBackWith(Player player) {
        UUID id = player.getUniqueId();
        verify(this.stakes, times(1)).giveBack(any(), eq(id));
    }

    private void isAllBack() {
        verify(this.stakes, times(1)).giveBackAll(any());
        verify(this.stakes, never()).settle(any(), any(), any());
    }
    // endregion

    @Test
    void theLastOneGetsThePot() {
        play(STAKE);
        lose(this.anna);
        pass(1);
        assertFalse(this.rounds.isPlaying(this.anna.getUniqueId()));
        lose(this.ben);
        pass(1);
        isSettledFor(this.cora);
        assertFalse(this.rounds.isPlaying(this.cora.getUniqueId()));
    }

    @Test
    void everybodyGetsHisThingsBackOnceHeIsOut() {
        play(STAKE);
        for (Player player : List.of(this.anna, this.ben, this.cora))
            verify(this.things, times(1)).putAway(player);
        assertTrue(this.rounds.hasEmptyHands(this.anna.getUniqueId()));
        lose(this.anna);
        pass(1);
        verify(this.things, times(1)).giveBack(this.anna);
        verify(this.things, never()).giveBack(this.cora);
        assertFalse(this.rounds.hasEmptyHands(this.anna.getUniqueId()));
        this.rounds.giveUp(this.ben);
        pass(1);
        verify(this.things, times(1)).giveBack(this.ben);
        verify(this.things, times(1)).giveBack(this.cora);
    }

    @Test
    void whoCannotPutHisThingsAwayDoesNotPlay() {
        when(this.things.putAway(this.ben)).thenReturn(false);
        play(STAKE);
        isBackWith(this.ben);
        assertFalse(this.rounds.isPlaying(this.ben.getUniqueId()));
    }

    @Test
    void whoPlaysForHimselfKeepsHisThings() {
        CountingGoal own = new CountingGoal(
                this.messages,
                new RoundGoal.About("rounds.go", "rounds.go", Material.STONE, RoundRule.MOST, RoundHands.OWN, 1),
                (score, player) -> Component.empty());
        this.rounds.open(this.anna, new RoundSettings(this.mode, own, 0));
        this.rounds.join(this.ben, this.rounds.open().getFirst().id());
        this.rounds.start(this.anna);
        pass(LONG_ENOUGH + 60);
        assertFalse(this.rounds.isPlaying(this.anna.getUniqueId()));
        verify(this.things, never()).putAway(any());
        verify(this.things, never()).giveBack(any());
    }

    @Test
    void afterTheTimeWhoIsLeftShares() {
        play(STAKE);
        lose(this.ben);
        pass(61);
        isSettledFor(this.anna, this.cora);
    }

    @Test
    void nobodyPaysForARoundWithoutAStake() {
        play(0);
        lose(this.anna);
        lose(this.ben);
        pass(1);
        verify(this.stakes, never()).collect(any(), any(), anyLong());
        verify(this.stakes, never()).settle(any(), any(), any());
        assertFalse(this.rounds.isPlaying(this.cora.getUniqueId()));
    }

    @Test
    void whoLeavesBeforeTheGoGetsTheStakeBack() {
        start(STAKE);
        pass(3);
        this.rounds.giveUp(this.ben);
        isBackWith(this.ben);
        pass(10);
        lose(this.anna);
        pass(1);
        isSettledFor(this.cora);
    }

    @Test
    void whoLeavesLaterLeavesTheStakeInThePot() {
        play(STAKE);
        this.rounds.onQuit(new PlayerQuitEvent(this.ben, Component.empty(), PlayerQuitEvent.QuitReason.DISCONNECTED));
        when(this.cora.getWorld()).thenReturn(this.elsewhere);
        this.rounds.onChangedWorld(new WorldChangedEvent(this.cora, this.islands));
        pass(1);
        verify(this.stakes, never()).giveBack(any(), any());
        isSettledFor(this.anna);
    }

    @Test
    void whoCannotPayDoesNotPlay() {
        doReturn(CompletableFuture.completedFuture(Map.of(
                        this.anna.getUniqueId(), Outcome.PAID,
                        this.ben.getUniqueId(), Outcome.NOT_ENOUGH,
                        this.cora.getUniqueId(), Outcome.NOT_ENOUGH)))
                .when(this.stakes)
                .collect(any(), any(), anyLong());
        start(STAKE);
        isAllBack();
        pass(1);
        assertFalse(this.rounds.isPlaying(this.anna.getUniqueId()));
    }

    @Test
    void withoutEnoughWhoArriveItIsCancelled() {
        this.mode.way = new CompletableFuture<>();
        start(STAKE);
        pass(LONG_ENOUGH);
        isAllBack();
    }

    @Test
    void whoSitsInAVehicleStaysOut() {
        when(this.ben.isInsideVehicle()).thenReturn(true);
        play(STAKE);
        isBackWith(this.ben);
        lose(this.cora);
        pass(1);
        isSettledFor(this.anna);
    }

    @Test
    void ifTheGameIsClosedAllGetTheirStakesBack() {
        play(STAKE);
        this.mode.isOpen = false;
        pass(2);
        isAllBack();
    }

    @Test
    void ifTheRoundsAreSwitchedOffAllGetTheirStakesBack() {
        play(STAKE);
        this.rounds.closeAll();
        pass(2);
        isAllBack();
    }

    @Test
    void aGoalThatCannotBeginGivesTheStakesBack() {
        RoundGoal broken = mock(RoundGoal.class);
        when(broken.about()).thenReturn(this.goal.about());
        when(broken.begin(any(), any())).thenReturn(CompletableFuture.failedFuture(new IllegalStateException("test")));
        this.rounds.open(this.anna, new RoundSettings(this.mode, broken, STAKE));
        this.rounds.join(this.ben, this.rounds.open().getFirst().id());
        this.rounds.start(this.anna);
        pass(LONG_ENOUGH);
        isAllBack();
    }

    @Test
    void nobodyPlaysTwoRounds() {
        play(0);
        assertFalse(this.rounds.open(this.ben, new RoundSettings(this.mode, this.goal, 0)));
        verify(this.ben, atLeastOnce()).sendMessage(any(Component.class));
        assertEquals(List.of(), this.rounds.open());
    }

    @Test
    void aloneNobodyStarts() {
        this.rounds.open(this.anna, new RoundSettings(this.mode, this.goal, STAKE));
        this.rounds.start(this.anna);
        assertEquals(1, this.rounds.open().size());
        verify(this.stakes, never()).collect(any(), any(), anyLong());
    }

    @Test
    void waitingCostsNothingAndEndsByItself() {
        gather(STAKE);
        this.now = this.now.plus(Duration.ofMinutes(11));
        pass(1);
        assertEquals(List.of(), this.rounds.open());
        verify(this.stakes, never()).collect(any(), any(), anyLong());
    }
}
