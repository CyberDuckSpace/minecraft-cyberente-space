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
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anySet;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.TestMessages;
import de.datenente.cyberente.space.waiting.PlayerData;
import de.datenente.cyberente.space.waiting.WaitingRoom;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Logger;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

/** Whenever the server crashes, items for a mission are counted or with the player: never both and never neither. */
class HandInsTest {

    private static final UUID PLAYER = new UUID(5, 6);

    private final TaskScheduler scheduler = mock();
    private final MissionDatabase database = mock();
    private final Player player = mock();
    private final ItemStack crystals = mock();
    private final MockedStatic<ItemStack> items = mockStatic(ItemStack.class);
    private final MissionSteps steps = new MissionSteps(this.scheduler, TestMessages.bundled());
    private final HandIns handIns = new HandIns(
            Logger.getAnonymousLogger(),
            this.scheduler,
            this.steps,
            TestMessages.bundled(),
            this.database,
            new WaitingRoom(this.scheduler));

    /** Items in the file, by their only byte. */
    private final List<ItemStack> bytes = new ArrayList<>();

    /** What the player has, and what his file says. */
    private final List<ItemStack> inventory = new ArrayList<>();

    private final Map<NamespacedKey, Object> data = new HashMap<>();
    private List<ItemStack> savedInventory = List.of();
    private Map<NamespacedKey, Object> savedData = Map.of();

    /** The rows of the counted ones. */
    private final Set<String> rows = new HashSet<>();

    private boolean isDatabaseThere = true;
    private Runnable later = () -> {};

    @BeforeEach
    void prepare() {
        this.items.when(() -> ItemStack.serializeItemsAsBytes(anyCollection())).thenAnswer(call -> {
            this.bytes.addAll(call.<Collection<ItemStack>>getArgument(0));
            return new byte[] {(byte) (this.bytes.size() - 1)};
        });
        this.items.when(() -> ItemStack.deserializeItemsFromBytes(any())).thenAnswer(call ->
                new ItemStack[] {this.bytes.get(call.<byte[]>getArgument(0)[0])});
        when(this.crystals.clone()).thenReturn(this.crystals);
        when(this.player.getUniqueId()).thenReturn(PLAYER);
        when(this.player.getHealth()).thenReturn(20.0);
        var container = PlayerData.container(this.data);
        when(this.player.getPersistentDataContainer()).thenReturn(container);
        ItemStack cursor = mock();
        when(cursor.isEmpty()).thenReturn(true);
        when(this.player.getItemOnCursor()).thenReturn(cursor);
        PlayerInventory slots = mock();
        when(slots.addItem(any(ItemStack[].class))).thenAnswer(call -> {
            for (Object item : call.getArguments()) this.inventory.add((ItemStack) item);
            return new HashMap<>();
        });
        when(this.player.getInventory()).thenReturn(slots);
        doAnswer(call -> {
                    save();
                    return null;
                })
                .when(this.player)
                .saveData();
        when(this.scheduler.runOn(any(), any(Runnable.class), any())).thenAnswer(call -> {
            call.getArgument(1, Runnable.class).run();
            return mock(ScheduledTask.class);
        });
        when(this.scheduler.runOnLater(any(), any(Runnable.class), any(), anyLong()))
                .thenAnswer(call -> {
                    this.later = call.getArgument(1);
                    return mock(ScheduledTask.class);
                });
        doAnswer(call -> {
                    this.later = call.getArgument(0);
                    return null;
                })
                .when(this.scheduler)
                .runGlobalLater(any(Runnable.class), anyLong());
        when(this.database.countedHandIns(any(), anySet())).thenAnswer(call -> answer(call.getArgument(1)));
        when(this.database.forgetHandIns(any(), anySet())).thenAnswer(call -> {
            if (this.isDatabaseThere) this.rows.retainAll(call.<Set<String>>getArgument(1));
            return answer(call.getArgument(1));
        });
        this.inventory.add(this.crystals);
        save();
    }

    @AfterEach
    void close() {
        this.items.close();
    }

    private CompletableFuture<Set<String>> answer(Set<String> asked) {
        if (!this.isDatabaseThere) return CompletableFuture.failedFuture(new IllegalStateException("no database"));
        Set<String> counted = new HashSet<>(asked);
        counted.retainAll(this.rows);
        return CompletableFuture.completedFuture(counted);
    }

    private void save() {
        this.savedInventory = List.copyOf(this.inventory);
        this.savedData = Map.copyOf(this.data);
    }

    private String handIn() {
        this.inventory.remove(this.crystals);
        return this.handIns.hold(this.player, List.of(this.crystals));
    }

    /** The server starts again with the last file, and the player joins. */
    private void crash() {
        this.inventory.clear();
        this.inventory.addAll(this.savedInventory);
        this.data.clear();
        this.data.putAll(this.savedData);
        this.handIns.arrive(this.player);
    }

    private void isWithThePlayer() {
        assertEquals(List.of(this.crystals), this.inventory);
        assertTrue(this.data.isEmpty(), "asked again: " + this.data);
    }

    private void isGone() {
        assertTrue(this.inventory.isEmpty(), "counted and still there");
        assertTrue(this.data.isEmpty(), "asked again: " + this.data);
    }

    // region Crashes
    @Test
    void beforeTheDatabaseHearsOfItTheyComeBack() {
        handIn();

        crash();
        isWithThePlayer();

        crash();
        isWithThePlayer();
    }

    /** The weakness up to 2.6.2: counted, but the file was from before. */
    @Test
    void rightAfterCountingTheyAreGone() {
        this.rows.add(handIn());

        crash();
        isGone();
    }

    @Test
    void afterTheAnswerTheyAreGoneToo() {
        String id = handIn();
        this.rows.add(id);
        this.handIns.counted(this.player, id);
        isGone();

        // Nothing was saved since then
        crash();
        isGone();
        assertEquals(Set.of(id), this.rows, "the file can still ask for it");

        save();
        crash();
        isGone();
        assertTrue(this.rows.isEmpty(), "a row nobody asks for");
    }

    // endregion

    @Test
    void refusedTheyComeBackAtOnce() {
        String id = handIn();

        this.handIns.giveBack(this.player, id);
        this.handIns.giveBack(this.player, id);

        isWithThePlayer();
    }

    /** The connection broke after the database had saved it. */
    @Test
    void afterAnErrorTheDatabaseKnowsWhetherItCounts() {
        this.rows.add(handIn());
        this.handIns.settle(this.player);
        isGone();

        this.inventory.add(this.crystals);
        handIn();
        this.handIns.settle(this.player);
        isWithThePlayer();
    }

    @Test
    void withoutTheDatabaseTheyWaitForIt() {
        handIn();
        this.isDatabaseThere = false;

        this.handIns.settle(this.player);
        assertTrue(this.inventory.isEmpty());
        assertFalse(this.data.isEmpty(), "lost");

        crash();
        assertFalse(this.data.isEmpty(), "lost");

        this.isDatabaseThere = true;
        this.later.run();
        isWithThePlayer();
    }

    /** The player leaves and comes back while the database still works on it. */
    @Test
    void aStepThatIsStillGoingOnIsWaitedFor() {
        assertTrue(this.steps.begin(PLAYER));
        String id = handIn();

        this.handIns.arrive(this.player);
        verify(this.database, never()).forgetHandIns(any(), anySet());
        assertTrue(this.inventory.isEmpty(), "given back although it can still count");

        this.rows.add(id);
        this.steps.end(PLAYER);
        this.later.run();
        isGone();
        assertEquals(Set.of(id), this.rows);
    }
}
