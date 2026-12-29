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
package de.datenente.cyberente.space.shop;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.nullable;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import de.datenente.cyberente.messages.Messages;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

/** The server stops while a player holds something of the window with the mouse: it comes back once. */
class SaleWindowTest {

    private MockedStatic<Bukkit> bukkit;
    private MockedStatic<ItemStack> items;
    private final Messages messages = mock();
    private final Player player = mock();
    private final PlayerSeller seller = mock();
    private final ItemStack held = mock(RETURNS_DEEP_STUBS);
    private final ItemStack nothing = mock();

    /** What the data of the player has for the open window, and what waits for him. */
    private List<ItemStack> tray = List.of();

    private final List<ItemStack> kept = new ArrayList<>();
    private ItemStack cursor = this.held;
    private SaleWindow window;

    @BeforeEach
    void open() {
        this.bukkit = mockStatic(Bukkit.class);
        this.items = mockStatic(ItemStack.class);
        ItemStack filler = mock();
        this.items.when(() -> ItemStack.of(any(Material.class))).thenReturn(filler);
        Inventory inventory = mock();
        this.bukkit
                .when(() -> Bukkit.createInventory(any(), anyInt(), nullable(Component.class)))
                .thenReturn(inventory);
        when(this.messages.text(any(), any(Object[].class))).thenReturn(Component.empty());
        when(this.held.clone()).thenReturn(this.held);
        when(this.held.isEmpty()).thenReturn(false);
        when(this.held.getPersistentDataContainer().get(any(), any())).thenReturn(null);
        when(this.nothing.isEmpty()).thenReturn(true);
        when(this.player.getItemOnCursor()).thenAnswer(call -> this.cursor);
        doAnswer(call -> {
                    this.cursor = this.nothing;
                    return null;
                })
                .when(this.player)
                .setItemOnCursor(null);
        doAnswer(call -> {
                    this.tray = call.getArgument(1);
                    return null;
                })
                .when(this.seller)
                .setTray(any(), any());
        doAnswer(call -> {
                    this.kept.addAll(this.tray);
                    this.tray = List.of();
                    return null;
                })
                .when(this.seller)
                .keepTray();
        this.window = new SaleWindow(this.messages, mock(), "", List.of(), 100, LocalDate.EPOCH, 0);
    }

    @AfterEach
    void close() {
        this.bukkit.close();
        this.items.close();
    }

    /** As Minecraft does at the end: what is at the mouse goes into the inventory. */
    private int copies() {
        int atMouse = this.cursor == this.held ? 1 : 0;
        return atMouse + this.tray.size() + this.kept.size();
    }

    @Test
    void whatIsAtTheMouseComesBackOnce() {
        this.window.save(this.player, this.seller);
        this.window.handOver(this.player, this.seller);
        assertEquals(List.of(this.held), this.kept);
        assertEquals(1, copies());
    }

    /** The window is closed or the player dies: the items are in his inventory, on the ground or in the drops. */
    @Test
    void whoIsHereGetsEverythingAtOnce() {
        this.window.save(this.player, this.seller);
        assertEquals(List.of(this.held), this.window.takeAll(this.player, this.seller));
        assertEquals(0, copies());
    }

    @Test
    void alsoIfItCannotBeMovedAnyMore() {
        doThrow(new IllegalStateException()).when(this.seller).keepTray();
        assertThrows(IllegalStateException.class, () -> this.window.handOver(this.player, this.seller));
        assertEquals(List.of(this.held), this.tray);
        assertEquals(1, copies());
    }
}
