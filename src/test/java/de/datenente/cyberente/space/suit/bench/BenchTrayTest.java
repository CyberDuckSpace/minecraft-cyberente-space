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
package de.datenente.cyberente.space.suit.bench;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import de.datenente.cyberente.space.waiting.WaitingRoom;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.persistence.PersistentDataAdapterContext;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

/** The part on the bench is in the data of the player, so it is in the same file as the inventory. */
class BenchTrayTest {

    private static final NamespacedKey GROUP = new NamespacedKey("cyberente", "inventory_group");

    private final Player player = mock();
    private final PlayerInventory inventory = mock();
    private final ItemStack helmet = mock();
    private final BenchTray tray = new BenchTray(new WaitingRoom(mock()));
    private final MockedStatic<ItemStack> items = mockStatic(ItemStack.class);

    /** Items as they are in the file, by their only byte. */
    private final List<ItemStack> saved = new ArrayList<>();

    private final List<ItemStack> given = new ArrayList<>();
    private PersistentDataContainer data;
    private boolean isFull;

    @BeforeEach
    void prepare() {
        this.items.when(() -> ItemStack.serializeItemsAsBytes(anyCollection())).thenAnswer(call -> {
            this.saved.addAll(call.<Collection<ItemStack>>getArgument(0));
            return new byte[] {(byte) (this.saved.size() - 1)};
        });
        this.items.when(() -> ItemStack.deserializeItemsFromBytes(any())).thenAnswer(call ->
                new ItemStack[] {this.saved.get(call.<byte[]>getArgument(0)[0])});
        when(this.helmet.clone()).thenReturn(this.helmet);
        when(this.helmet.getAmount()).thenReturn(1);
        this.data = container();
        when(this.player.getPersistentDataContainer()).thenReturn(this.data);
        when(this.player.getInventory()).thenReturn(this.inventory);
        when(this.player.getHealth()).thenReturn(20.0);
        when(this.player.getUniqueId()).thenReturn(new UUID(0, 1));
        when(this.inventory.addItem(any(ItemStack[].class))).thenAnswer(call -> {
            ItemStack item = call.getArgument(0);
            if (this.isFull) return new HashMap<>(Map.of(0, item));
            this.given.add(item);
            return new HashMap<>();
        });
        this.data.set(GROUP, PersistentDataType.STRING, "survival");
    }

    @AfterEach
    void close() {
        this.items.close();
    }

    private static PersistentDataContainer container() {
        Map<NamespacedKey, Object> values = new HashMap<>();
        PersistentDataContainer container = mock();
        PersistentDataAdapterContext context = mock();
        when(context.newPersistentDataContainer()).thenAnswer(call -> container());
        when(container.getAdapterContext()).thenReturn(context);
        when(container.get(any(), any())).thenAnswer(call -> values.get(call.<NamespacedKey>getArgument(0)));
        when(container.getOrDefault(any(), any(), any()))
                .thenAnswer(call -> values.getOrDefault(call.<NamespacedKey>getArgument(0), call.getArgument(2)));
        doAnswer(call -> values.put(call.getArgument(0), call.getArgument(2)))
                .when(container)
                .set(any(), any(), any());
        doAnswer(call -> values.remove(call.<NamespacedKey>getArgument(0)))
                .when(container)
                .remove(any());
        return container;
    }

    @Test
    void itIsSavedInTheSameStep() {
        this.tray.set(this.player, this.helmet);
        assertEquals(Optional.of(this.helmet), this.tray.item(this.player));
        assertEquals(List.of(this.helmet), this.tray.take(this.player));
        assertTrue(this.tray.item(this.player).isEmpty());
        assertEquals(List.of(), this.tray.take(this.player));
    }

    /** As after a crash: the next join finds it. */
    @Test
    void whatWasLeftThereComesBackOnce() {
        this.tray.set(this.player, this.helmet);
        this.tray.keep(this.player);
        this.tray.keep(this.player);
        assertEquals(List.of(this.helmet), this.given);
        assertTrue(this.tray.item(this.player).isEmpty());
    }

    @Test
    void itWaitsForRoomAndForItsWorlds() {
        this.tray.set(this.player, this.helmet);
        this.isFull = true;
        this.tray.keep(this.player);
        this.data.set(GROUP, PersistentDataType.STRING, "creative");
        this.isFull = false;
        this.tray.keep(this.player);
        assertEquals(List.of(), this.given);
        this.data.set(GROUP, PersistentDataType.STRING, "survival");
        this.tray.keep(this.player);
        this.tray.keep(this.player);
        assertEquals(List.of(this.helmet), this.given);
    }
}
