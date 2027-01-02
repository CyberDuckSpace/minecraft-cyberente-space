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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.SpaceKeys;
import de.datenente.cyberente.space.TestMessages;
import de.datenente.cyberente.space.TestModes;
import de.datenente.cyberente.space.storage.RewardStorage;
import io.papermc.paper.entity.PlayerGiveResult;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import java.util.ArrayList;
import java.util.Collection;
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
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** A reward reaches the player exactly once, whenever the server crashes or the player leaves. */
class MissionRewardsTest {

    private static final UUID PLAYER = new UUID(3, 4);
    private static final NamespacedKey MARKS = SpaceKeys.of("mission_grants");

    private final Messages messages = TestMessages.bundled();
    private final TaskScheduler scheduler = mock();
    private final MissionDatabase database = mock();
    private final Player player = mock();
    private final MissionItem crystal = mock();
    private final ItemStack stack = mock();
    private final MissionStage stage = new MissionStage(1, 8, 10, 5, List.of(new MissionStage.Reward(this.crystal, 3)));
    private static final String BASE = "minecraft:moon";

    private final Mission mission = new Mission(
            "crystals",
            "Kristalle",
            "",
            MissionType.MINING,
            Set.of(Leader.LUNA),
            Requirement.NONE,
            TestMissions.task(),
            true,
            List.of(this.stage),
            FieldWork.NONE,
            Failing.NEVER);
    private final MissionRules rules = new MissionRules(List.of(this.mission));
    private final MissionBoard board =
            new MissionBoard(this.database, this.rules, new PartyRuns(mock(), this.rules, Optional::empty), () -> true);
    private final RewardStorage storage = mock();
    private final MissionRewards rewards = new MissionRewards(
            Logger.getAnonymousLogger(),
            new MissionSteps(this.scheduler, this.messages),
            this.messages,
            this.database,
            this.rules,
            mock(),
            this.board,
            new MissionTexts(this.messages, mock(), mock(), mock()),
            TestModes.space(),
            this.storage);

    /** What the player holds, and what was in his file at the last save. */
    private final List<ItemStack> inventory = new ArrayList<>();

    private final Map<NamespacedKey, Object> data = new HashMap<>();
    private List<ItemStack> savedInventory = List.of();
    private Map<NamespacedKey, Object> savedData = Map.of();

    /** False while the player is gone or the server is down. */
    private final AtomicBoolean online = new AtomicBoolean(true);

    private final RewardGrant grant =
            new RewardGrant("grant-1", List.of(new PartyReward("crystals", 1, PartyShare.WHOLE, 10, true, null)));

    @BeforeEach
    void prepare() {
        when(this.player.getUniqueId()).thenReturn(PLAYER);
        when(this.player.getName()).thenReturn("Tester");
        PersistentDataContainer container = mock();
        when(container.get(any(), any())).thenAnswer(call -> this.data.get(call.<NamespacedKey>getArgument(0)));
        doAnswer(call -> this.data.put(call.getArgument(0), call.getArgument(2)))
                .when(container)
                .set(any(), any(), any());
        doAnswer(call -> this.data.remove(call.<NamespacedKey>getArgument(0)))
                .when(container)
                .remove(any());
        when(this.player.getPersistentDataContainer()).thenReturn(container);
        ItemStack cursor = mock();
        when(cursor.isEmpty()).thenReturn(true);
        when(this.player.getItemOnCursor()).thenReturn(cursor);
        doAnswer(call -> {
                    this.savedInventory = List.copyOf(this.inventory);
                    this.savedData = Map.copyOf(this.data);
                    return null;
                })
                .when(this.player)
                .saveData();
        doAnswer(call -> {
                    this.inventory.addAll(call.<Collection<ItemStack>>getArgument(0));
                    return mock(PlayerGiveResult.class);
                })
                .when(this.player)
                .give(any(Collection.class));
        when(this.crystal.stacks(anyInt())).thenReturn(List.of(this.stack));
        when(this.scheduler.runOn(any(), any(Runnable.class), any())).thenAnswer(call -> {
            if (!this.online.get()) return null;
            call.getArgument(1, Runnable.class).run();
            return mock(ScheduledTask.class);
        });
        when(this.database.finishGrant(any(), any())).thenReturn(CompletableFuture.completedFuture(null));
    }

    private void joins(List<RewardGrant> open) {
        when(this.database.openGrants(PLAYER)).thenReturn(CompletableFuture.completedFuture(open));
        this.rewards.handOutOpen(this.player, () -> {});
    }

    private List<?> marks() {
        Object marks = this.data.get(MARKS);
        return marks == null ? List.of() : (List<?>) marks;
    }

    @Test
    void itemsAndTheMarkAreInTheSameSave() {
        this.rewards.receive(this.player, this.grant);
        assertEquals(List.of(this.stack), this.savedInventory);
        assertEquals(List.of("grant-1"), this.savedData.get(MARKS));
        verify(this.database).finishGrant(PLAYER, "grant-1");
        // The database has forgotten it, the mark can go
        assertTrue(marks().isEmpty(), marks().toString());
    }

    @Test
    void aPlayerWhoLeftAfterTheClaimGetsItAtTheNextJoin() {
        MissionProgress finished = new MissionProgress(1, false, 0, 1);
        when(this.database.claimReward(PLAYER, this.mission, 1))
                .thenReturn(CompletableFuture.completedFuture(
                        new MissionDatabase.Claim(new MissionProgress(1, false, 0, 0), this.grant)));
        this.online.set(false);
        this.rewards.handOut(this.player, this.mission, finished, () -> {});
        assertTrue(this.inventory.isEmpty());
        verify(this.database, never()).finishGrant(any(), any());

        this.online.set(true);
        joins(List.of(this.grant));
        assertEquals(List.of(this.stack), this.inventory);
        verify(this.player).giveExp(5);
        verify(this.database).finishGrant(PLAYER, "grant-1");
    }

    /** The server crashed after the save of the player, before the database forgot the grant. */
    @Test
    void aGrantInThePlayerFileIsNotGivenAgain() {
        this.data.put(MARKS, List.of("grant-1"));
        joins(List.of(this.grant));
        assertTrue(this.inventory.isEmpty());
        verify(this.player, never()).giveExp(anyInt());
        verify(this.player, never()).saveData();
        verify(this.database, times(1)).finishGrant(PLAYER, "grant-1");
        assertTrue(marks().isEmpty(), marks().toString());
    }

    /** The server crashed after the database forgot the grant, before the mark was gone. */
    @Test
    void marksOfForgottenGrantsGo() {
        this.data.put(MARKS, List.of("old"));
        joins(List.of());
        assertTrue(marks().isEmpty(), marks().toString());
        verify(this.player, never()).giveExp(anyInt());
    }

    @Test
    void aMissionThatIsNotInTheFileKeepsItsGrant() {
        joins(List.of(
                new RewardGrant("grant-2", List.of(new PartyReward("gone", 1, PartyShare.WHOLE, 10, true, null)))));
        assertTrue(this.inventory.isEmpty());
        verify(this.database, never()).finishGrant(any(), any());
    }

    // region Without a leader
    private final List<String> told = new ArrayList<>();

    /** What the database says to a mission that was finished outside; null if it is away. */
    private void finishes(MissionDatabase.Payment payment) {
        doAnswer(call -> this.told.add(
                        PlainTextComponentSerializer.plainText().serialize(call.getArgument(0, Component.class))))
                .when(this.player)
                .sendMessage(any(Component.class));
        when(this.storage.name(BASE)).thenReturn(Component.text("Mondstation"));
        when(this.database.payStored(PLAYER))
                .thenReturn(
                        payment == null
                                ? CompletableFuture.failedFuture(new IllegalStateException("no database"))
                                : CompletableFuture.completedFuture(payment));
        this.board.arrive(this.player);
        this.rewards.payFinished(this.player, this.mission, () -> this.told.add("next"));
    }

    private static MissionDatabase.Payment stored() {
        PartyReward reward = new PartyReward("crystals", 1, PartyShare.WHOLE, 10, true, BASE);
        return new MissionDatabase.Payment(
                new RewardGrant("grant-3", List.of(reward)),
                Map.of("crystals", new MissionProgress(1, false, 0, 0)),
                List.of(),
                Set.of());
    }

    private void isTold(String part) {
        assertTrue(this.told.toString().contains(part), this.told.toString());
    }

    @Test
    void whatIsInTheStorageIsNotGivenAgain() {
        when(this.storage.isFull(PLAYER, BASE)).thenReturn(CompletableFuture.completedFuture(false));
        finishes(stored());
        assertTrue(this.inventory.isEmpty(), "the items are in the storage");
        verify(this.player).giveExp(5);
        verify(this.database).finishGrant(PLAYER, "grant-3");
        isTold("Deine Items liegen im Lager: Mondstation");
        assertEquals("next", this.told.getLast());
        assertEquals(0, this.board.progress(PLAYER).get("crystals").rewardDue());
    }

    @Test
    void aFullStorageIsTold() {
        when(this.storage.isFull(PLAYER, BASE)).thenReturn(CompletableFuture.completedFuture(true));
        finishes(stored());
        isTold("Dein Lager ist voll: Mondstation");
    }

    @Test
    void withoutAStorageTheRewardWaitsAtTheLeader() {
        finishes(new MissionDatabase.Payment(
                new RewardGrant("grant-4", List.of()), Map.of(), List.of(), Set.of("crystals")));
        isTold("Hol dir deine Belohnung");
        assertTrue(this.inventory.isEmpty());
        verify(this.player, never()).giveExp(anyInt());
        assertEquals("next", this.told.getLast());
    }

    @Test
    void withoutTheDatabaseTheRewardStaysDue() {
        finishes(null);
        isTold("Hol dir deine Belohnung");
        verify(this.database, never()).finishGrant(any(), any());
        assertEquals("next", this.told.getLast());
    }
    // endregion
}
