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
package de.datenente.cyberente.space.waiting;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import de.datenente.cyberente.space.SpaceKeys;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataAdapterContext;
import org.bukkit.persistence.PersistentDataContainer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

class WaitingItemsTest {

    private static final NamespacedKey KEPT = SpaceKeys.of("sell_kept");
    private static final NamespacedKey CHANGE = SpaceKeys.of("storage_change");

    private final Player player = mock();
    private final ItemStack held = mock();
    private final MockedStatic<ItemStack> items = mockStatic(ItemStack.class);

    /** Items as they are in the file, by their only byte. */
    private final List<ItemStack> saved = new ArrayList<>();

    private final Map<NamespacedKey, Object> data = new HashMap<>();
    private Map<NamespacedKey, Object> file = Map.of();

    @BeforeEach
    void prepare() {
        this.items.when(() -> ItemStack.serializeItemsAsBytes(anyCollection())).thenAnswer(call -> {
            this.saved.addAll(call.<Collection<ItemStack>>getArgument(0));
            return new byte[] {(byte) (this.saved.size() - 1)};
        });
        this.items.when(() -> ItemStack.deserializeItemsFromBytes(any())).thenAnswer(call ->
                new ItemStack[] {this.saved.get(call.<byte[]>getArgument(0)[0])});
        when(this.held.clone()).thenReturn(this.held);
        PersistentDataContainer container = container(this.data);
        when(this.player.getPersistentDataContainer()).thenReturn(container);
        when(this.player.getItemOnCursor()).thenReturn(this.held);
        doAnswer(call -> this.file = Map.copyOf(this.data)).when(this.player).saveData();
    }

    @AfterEach
    void close() {
        this.items.close();
    }

    private static PersistentDataContainer container(Map<NamespacedKey, Object> data) {
        PersistentDataContainer container = mock();
        PersistentDataAdapterContext context = mock();
        when(container.getAdapterContext()).thenReturn(context);
        when(context.newPersistentDataContainer()).thenAnswer(call -> container(new HashMap<>()));
        when(container.has(any())).thenAnswer(call -> data.containsKey(call.<NamespacedKey>getArgument(0)));
        when(container.get(any(), any())).thenAnswer(call -> data.get(call.<NamespacedKey>getArgument(0)));
        when(container.getOrDefault(any(), any(), any()))
                .thenAnswer(call -> data.getOrDefault(call.<NamespacedKey>getArgument(0), call.getArgument(2)));
        doAnswer(call -> data.put(call.getArgument(0), call.getArgument(2)))
                .when(container)
                .set(any(), any(), any());
        doAnswer(call -> data.remove(call.<NamespacedKey>getArgument(0)))
                .when(container)
                .remove(any());
        return container;
    }

    private static int waiting(Map<NamespacedKey, Object> data) {
        return data.get(KEPT) instanceof List<?> kept ? kept.size() : 0;
    }

    /** The game does not save it, so after a crash it would be gone. */
    @Test
    void whatThePlayerHoldsIsInTheFile() {
        WaitingItems.save(this.player);
        assertEquals(1, waiting(this.file));
        assertEquals(List.of(this.held), this.saved);
        assertEquals(0, waiting(this.data), "he still has it, so it does not wait for him");
    }

    @Test
    void whatWaitsAlreadyGoesOnWaiting() {
        new WaitingItems(this.player, () -> {}).keep("space", List.of(this.held));
        WaitingItems.save(this.player);
        assertEquals(2, waiting(this.file));
        assertEquals(1, waiting(this.data));
    }

    @Test
    void theStorageHasSavedItItself() {
        this.data.put(CHANGE, true);
        WaitingItems.save(this.player);
        assertEquals(Map.of(CHANGE, true), this.file);
    }

    @Test
    void anEmptyHandIsNothing() {
        when(this.held.isEmpty()).thenReturn(true);
        WaitingItems.save(this.player);
        assertEquals(Map.of(), this.file);
    }
}
