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
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import de.datenente.cyberente.menu.Menus;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.TestMessages;
import de.datenente.cyberente.space.TestModes;
import de.datenente.cyberente.space.features.TestFree;
import de.datenente.cyberente.space.missions.gear.GearKeeper;
import de.datenente.cyberente.space.storage.RewardStorage;
import de.datenente.cyberente.space.waiting.PlayerData;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.logging.Logger;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.persistence.PersistentDataContainer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

/** Buttons can be clicked long after the menu was shown and from anywhere: every click is checked again. */
class MissionDeskTest {

    private static final UUID PLAYER = new UUID(1, 2);

    private final Messages messages = TestMessages.bundled();
    /** Where the player stands: the reward goes there. */
    private static final String BASE = "minecraft:moon";

    private final TaskScheduler scheduler = mock();
    private final MissionDatabase database = mock();
    private final MissionWallet wallet = mock();
    private final Player player = mock();
    private final MissionItem crystal = mock();
    private final MissionTask task = TestMissions.task();
    private final Mission mission = new Mission(
            "crystals",
            "Kristalle",
            "",
            MissionType.MINING,
            Set.of(Leader.LUNA),
            Requirement.NONE,
            this.task,
            true,
            List.of(TestMissions.stage(1, 8)),
            FieldWork.NONE,
            Failing.NEVER);

    private final AtomicBoolean enabled = new AtomicBoolean(true);
    private final AtomicBoolean near = new AtomicBoolean(true);
    private final Talk talk = new Talk(Leader.LUNA, this.near::get);
    private final MissionRules rules = new MissionRules(List.of(this.mission));
    private final PartyRuns runs = new PartyRuns(mock(), this.rules, Optional::empty);
    private final MissionBoard board = new MissionBoard(this.database, this.rules, this.runs, this.enabled::get);
    private final GearKeeper gear = mock();
    private final RewardStorage storage = mock();
    private final MissionDesk desk = new MissionDesk(
            Logger.getAnonymousLogger(),
            this.scheduler,
            this.messages,
            new Menus(this.scheduler, this.messages),
            this.database,
            this.rules,
            this.wallet,
            TestModes.space(),
            this.board,
            this.gear,
            this.runs,
            mock(),
            mock(),
            this.storage,
            TestFree.ALL);
    private final List<String> told = new ArrayList<>();

    @BeforeEach
    void everythingRunsAtOnce() {
        when(this.player.getUniqueId()).thenReturn(PLAYER);
        when(this.storage.baseAt(any())).thenReturn(BASE);
        when(this.storage.baseForAccepted(any())).thenReturn(BASE);
        PlayerInventory inventory = mock();
        when(inventory.getContents()).thenReturn(new ItemStack[0]);
        when(this.player.getInventory()).thenReturn(inventory);
        when(this.scheduler.runOn(any(), any(Runnable.class), any())).thenAnswer(call -> {
            call.getArgument(1, Runnable.class).run();
            return mock(ScheduledTask.class);
        });
        doAnswer(call -> this.told.add(
                        PlainTextComponentSerializer.plainText().serialize(call.getArgument(0, Component.class))))
                .when(this.player)
                .sendMessage(any(Component.class));
        when(this.task.item(any())).thenReturn(Optional.of(this.crystal));
        when(this.task.receivers(any())).thenReturn(Set.of(Leader.LUNA));
        when(this.crystal.name()).thenReturn(Component.text("Kristall"));
        when(this.crystal.take(any(), anyInt())).thenReturn(2);
        when(this.database.load(PLAYER)).thenReturn(new CompletableFuture<>());
    }

    private void saved(MissionProgress progress) {
        this.board.arrive(this.player);
        this.board.update(PLAYER, this.mission, progress);
    }

    private static MissionProgress active(int delivered) {
        return new MissionProgress(0, true, delivered, 0);
    }

    private void isTold(String part) {
        assertTrue(this.told.toString().contains(part), this.told.toString());
    }

    /** All that can be clicked. */
    private void clickEverything() {
        Assignment shown = Assignment.of(PLAYER, this.mission, active(0));
        this.desk.visit(this.player, this.talk);
        this.desk.open(this.player, this.mission, this.talk);
        this.desk.accept(this.player, this.mission, this.talk, Tracking.NOW);
        this.desk.fetch(this.player, shown, this.talk);
        this.desk.deliver(this.player, shown, this.talk);
    }

    private void nothingHappened() {
        verify(this.database, never()).visit(any(), any());
        verify(this.database, never()).accept(any(), any(), any(), any(), any());
        verify(this.database, never()).deliver(any(), any(), anyInt(), any(), any());
        verify(this.database, never()).claimReward(any(), any(), anyInt());
        verify(this.crystal, never()).take(any(), anyInt());
        verify(this.crystal, never()).create(anyInt());
    }

    @Test
    void farFromTheLeaderNothingWorks() {
        saved(active(0));
        this.near.set(false);
        clickEverything();
        nothingHappened();
        assertEquals(5, this.told.size());
        isTold("Geh dafür zu Luna in der Mondstation.");
    }

    @Test
    void switchedOffNothingWorks() {
        saved(active(0));
        this.enabled.set(false);
        clickEverything();
        this.desk.overview().showLevels(this.player);
        nothingHappened();
        isTold("Missionen sind gerade ausgeschaltet.");
    }

    private void acceptIsRefused(Offer.State state, List<Requirement.Missing> missing, long wait, String told) {
        saved(MissionProgress.NONE);
        Offer now = new Offer(Assignment.of(PLAYER, this.mission, MissionProgress.NONE), state, missing, wait);
        when(this.database.accept(PLAYER, this.mission, Leader.LUNA, Tracking.NOW, BASE))
                .thenReturn(CompletableFuture.completedFuture(new MissionDatabase.Acceptance(Map.of(), now)));
        this.desk.accept(this.player, this.mission, this.talk, Tracking.NOW);
        isTold(told);
        assertEquals(1, this.told.size());
        assertTrue(this.board.accepted(PLAYER).isEmpty());
        verify(this.gear, never()).supply(any(), any());
    }

    @Test
    void theBreakIsCheckedWhenAccepting() {
        acceptIsRefused(Offer.State.BREAK, List.of(), 61_000, "macht noch 1:01 Minuten Pause");
    }

    @Test
    void theLockIsCheckedWhenAccepting() {
        acceptIsRefused(
                Offer.State.LOCKED,
                List.of(new Requirement.Missing.Level(MissionType.MINING, 2, 1)),
                0,
                "Dir fehlt Abbau Level 2 (du hast 1).");
    }

    @Test
    void whatTheMissionNeedsComesWithItAndAgainIfItIsLost() {
        saved(MissionProgress.NONE);
        Assignment accepted = Assignment.of(PLAYER, this.mission, active(0));
        when(this.database.accept(PLAYER, this.mission, Leader.LUNA, Tracking.NOW, BASE))
                .thenReturn(CompletableFuture.completedFuture(new MissionDatabase.Acceptance(
                        Map.of("crystals", active(0)),
                        new Offer(
                                Assignment.of(PLAYER, this.mission, MissionProgress.NONE),
                                Offer.State.OPEN,
                                List.of(),
                                0))));
        this.desk.accept(this.player, this.mission, this.talk, Tracking.NOW);
        verify(this.gear).supply(this.player, accepted);
    }

    @Test
    void nothingIsFetchedWithoutRoomForIt() {
        saved(active(0));
        when(this.crystal.create(1)).thenReturn(mock());
        Assignment shown = Assignment.of(PLAYER, this.mission, active(0));
        this.desk.fetch(this.player, shown, this.talk);
        verify(this.gear).hand(any(), any());
        assertTrue(this.told.isEmpty(), "only the keeper says why: " + this.told);
        verify(this.player, never()).give(any(ItemStack.class));
    }

    @Test
    void acceptingTwiceChangesNothing() {
        acceptIsRefused(Offer.State.ACTIVE, List.of(), 0, "hast du schon angenommen");
    }

    @Test
    void theLimitIsCheckedWhenAccepting() {
        acceptIsRefused(Offer.State.FULL, List.of(), 0, "Du hast schon 5 Missionen angenommen");
    }

    @Test
    void aMissionThatIsClosedOrOfAnotherLeaderIsNotAccepted() {
        saved(MissionProgress.NONE);
        this.desk.accept(this.player, this.mission, new Talk(Leader.ARES, () -> true), Tracking.NOW);
        when(this.task.isOpen()).thenReturn(false);
        this.desk.accept(this.player, this.mission, this.talk, Tracking.NOW);
        verify(this.database, never()).accept(any(), any(), any(), any(), any());
        assertEquals(2, this.told.size());
    }

    @Test
    void anOldMenuTakesNoItems() {
        saved(active(4));
        Assignment old = Assignment.of(PLAYER, this.mission, active(0));
        this.desk.deliver(this.player, old, this.talk);
        this.desk.fetch(this.player, old, this.talk);
        nothingHappened();
        isTold("Das ist nicht mehr aktuell.");

        saved(new MissionProgress(1, false, 0, 0));
        this.desk.deliver(this.player, Assignment.of(PLAYER, this.mission, active(4)), this.talk);
        nothingHappened();
    }

    @Test
    void inCreativeModeAClickIsEnough() {
        saved(active(4));
        when(this.player.getGameMode()).thenReturn(GameMode.CREATIVE);
        when(this.player.hasPermission("cyberente.creative.free")).thenReturn(true);
        PersistentDataContainer data = PlayerData.container(new HashMap<>());
        when(this.player.getPersistentDataContainer()).thenReturn(data);
        ItemStack cursor = mock();
        when(cursor.isEmpty()).thenReturn(true);
        when(this.player.getItemOnCursor()).thenReturn(cursor);
        Assignment shown = Assignment.of(PLAYER, this.mission, active(4));
        when(this.database.deliver(any(), any(), anyInt(), any(), any())).thenReturn(new CompletableFuture<>());
        try (MockedStatic<ItemStack> items = mockStatic(ItemStack.class)) {
            items.when(() -> ItemStack.serializeItemsAsBytes(anyCollection())).thenReturn(new byte[0]);
            items.when(() -> ItemStack.deserializeItemsFromBytes(any())).thenReturn(new ItemStack[0]);
            this.desk.deliver(this.player, shown, this.talk);
            items.verify(() -> ItemStack.serializeItemsAsBytes(List.of()));
        }
        verify(this.crystal, never()).take(any(), anyInt());
        verify(this.database).deliver(eq(PLAYER), eq(shown), eq(shown.missing()), any(), eq(BASE));
    }

    /** What happens to the items then is in {@link HandInsTest}. */
    @Test
    void handingInCountsOnce() {
        saved(active(4));
        PersistentDataContainer data = PlayerData.container(new HashMap<>());
        when(this.player.getPersistentDataContainer()).thenReturn(data);
        ItemStack cursor = mock();
        when(cursor.isEmpty()).thenReturn(true);
        when(this.player.getItemOnCursor()).thenReturn(cursor);
        Assignment shown = Assignment.of(PLAYER, this.mission, active(4));
        CompletableFuture<MissionProgress> answer = new CompletableFuture<>();
        when(this.database.deliver(any(), any(), anyInt(), any(), any())).thenReturn(answer);
        when(this.database.countedHandIns(any(), any())).thenReturn(new CompletableFuture<>());

        try (MockedStatic<ItemStack> items = mockStatic(ItemStack.class)) {
            items.when(() -> ItemStack.serializeItemsAsBytes(anyCollection())).thenReturn(new byte[0]);
            items.when(() -> ItemStack.deserializeItemsFromBytes(any())).thenReturn(new ItemStack[0]);
            this.desk.deliver(this.player, shown, this.talk);
            this.desk.deliver(this.player, shown, this.talk);

            verify(this.crystal).take(any(), anyInt());
            verify(this.database).deliver(eq(PLAYER), eq(shown), eq(2), any(), eq(BASE));

            answer.completeExceptionally(new IllegalStateException("no database"));
        }

        verify(this.database).countedHandIns(eq(PLAYER), any());
        assertEquals(4, this.board.accepted(PLAYER).getFirst().progress().delivered());
    }

    /** Otherwise the reward of the next stage could take its place. */
    @Test
    void aDueRewardComesBeforeTheNextStage() {
        saved(new MissionProgress(1, false, 0, 1));
        CompletableFuture<MissionDatabase.Claim> answer = new CompletableFuture<>();
        when(this.database.claimReward(PLAYER, this.mission, 1)).thenReturn(answer);
        this.desk.accept(this.player, this.mission, this.talk, Tracking.NOW);
        this.desk.accept(this.player, this.mission, this.talk, Tracking.NOW);
        verify(this.database).claimReward(PLAYER, this.mission, 1);
        verify(this.database, never()).accept(any(), any(), any(), any(), any());

        // It was handed out by another click already
        answer.completeExceptionally(new IllegalStateException("not due"));
        verify(this.wallet, never()).payOut(any());
        verify(this.player, never()).giveExp(anyInt());
        assertFalse(this.told.isEmpty());
    }

    @Test
    void levelsAreToldWithoutALeader() {
        this.near.set(false);
        when(this.database.load(PLAYER)).thenReturn(CompletableFuture.completedFuture(Map.of()));
        this.desk.overview().show(this.player);
        isTold("Du hast gerade keine Mission.");
        verify(this.database, never()).visit(any(), any());
        verify(this.player, never()).sendMessage(anyString());
    }

    private void changesTo(CompletableFuture<MissionDatabase.Change> answer, MissionProgress after, boolean isDone) {
        answer.complete(new MissionDatabase.Change(Map.of("crystals", after), isDone));
    }

    @Test
    void cancellingWorksAnywhereAndCostsNothing() {
        this.near.set(false);
        MissionProgress before = new MissionProgress(3, true, 4, 0);
        saved(before);
        CompletableFuture<MissionDatabase.Change> answer = new CompletableFuture<>();
        Assignment shown = Assignment.of(PLAYER, this.mission, before);
        when(this.database.cancel(PLAYER, shown)).thenReturn(answer);
        this.desk.overview().cancel(this.player, shown);
        // The second click of an impatient player
        this.desk.overview().cancel(this.player, shown);
        verify(this.database).cancel(PLAYER, shown);

        changesTo(answer, before.cancel(), true);
        isTold("Kristalle ist abgebrochen.");
        assertEquals(1, this.told.size());
        assertEquals(3, this.board.progress(PLAYER).get("crystals").completed());
        assertTrue(this.board.accepted(PLAYER).isEmpty());
        verify(this.wallet, never()).payOut(any());
    }

    @Test
    void anOldStageIsNeitherCancelledNorTracked() {
        saved(active(4));
        Assignment old = Assignment.of(PLAYER, this.mission, active(0));
        CompletableFuture<MissionDatabase.Change> answer = new CompletableFuture<>();
        when(this.database.track(PLAYER, old)).thenReturn(answer);
        this.desk.overview().track(this.player, old, null);
        changesTo(answer, active(4), false);
        isTold("Das ist nicht mehr aktuell.");
        verify(this.gear, never()).supply(any(), any());
    }

    @Test
    void whatIsTrackedGetsWhatItNeeds() {
        saved(active(4));
        Assignment shown = Assignment.of(PLAYER, this.mission, active(4));
        CompletableFuture<MissionDatabase.Change> answer = new CompletableFuture<>();
        when(this.database.track(PLAYER, shown)).thenReturn(answer);
        this.desk.overview().track(this.player, shown, null);
        MissionProgress tracked = active(4).withTracked(true);
        changesTo(answer, tracked, true);
        isTold("Du verfolgst jetzt Kristalle.");
        verify(this.gear).supply(this.player, Assignment.of(PLAYER, this.mission, tracked));
    }

    @Test
    void onlyAcceptedMissionsCanBeChosenByCommand() {
        saved(active(0));
        when(this.database.load(PLAYER)).thenReturn(CompletableFuture.completedFuture(Map.of()));
        this.desk.overview().track(this.player, "crystals");
        this.desk.overview().askCancel(this.player, "nothing");
        verify(this.database, never()).track(any(), any());
        assertEquals(2, this.told.size());
        isTold("Die Mission nothing hast du nicht angenommen.");
    }
}
