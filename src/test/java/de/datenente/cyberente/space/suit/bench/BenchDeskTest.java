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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.nullable;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import de.datenente.cyberente.menu.MenuArea;
import de.datenente.cyberente.menu.MenuStyle;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.waiting.WaitingItems;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.logging.Logger;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryCloseEvent.Reason;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryView;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;

/** However the window ends, the part on the bench is there once. */
class BenchDeskTest {

    private final BenchFixture bench = new BenchFixture();
    private final Player player = this.bench.player;
    private final World world = mock();
    private final Location place = new Location(this.world, 0, 64, 0);
    private final BenchAccess access = mock();
    private final MenuArea area = mock();
    private final Messages messages = mock();
    private final BenchDesk desk = new BenchDesk(
            new BenchDesk.Services(
                    mock(Logger.class),
                    mock(),
                    this.messages,
                    mock(),
                    this.area,
                    player -> this.isBedrock,
                    item -> false),
            this.bench.tray,
            this.bench.workshop,
            mock(),
            mock(),
            mock(),
            this.access,
            () -> true);
    private final ItemStack gun = this.bench.guns.create(2);
    private final List<ItemStack> given = new ArrayList<>();
    private final MockedStatic<Bukkit> bukkit = mockStatic(Bukkit.class);
    private final MockedStatic<WaitingItems> inventory = mockStatic(WaitingItems.class);
    private boolean isBedrock;
    private BenchWindow window;

    @BeforeEach
    void open() {
        when(this.messages.text(any(), any(Object[].class))).thenReturn(Component.empty());
        UUID uuid = UUID.randomUUID();
        when(this.player.getUniqueId()).thenReturn(uuid);
        when(this.player.getHealth()).thenReturn(20.0);
        when(this.player.getWorld()).thenReturn(this.world);
        when(this.player.getLocation()).thenReturn(this.place);
        when(this.player.getGameMode()).thenReturn(GameMode.SURVIVAL);
        when(this.access.allows(any(), any())).thenReturn(true);
        this.bukkit.when(() -> Bukkit.getPlayer(uuid)).thenReturn(this.player);
        this.bukkit.when(() -> Bukkit.isOwnedByCurrentRegion(this.player)).thenReturn(true);
        ArgumentCaptor<BenchWindow> holder = ArgumentCaptor.captor();
        this.bukkit
                .when(() -> Bukkit.createInventory(holder.capture(), anyInt(), nullable(Component.class)))
                .thenReturn(mock(Inventory.class));
        this.inventory.when(() -> WaitingItems.addTo(any(), any())).thenAnswer(call -> {
            this.given.addAll(call.getArgument(1));
            return List.of();
        });
        var view = mock(InventoryView.class, RETURNS_DEEP_STUBS);
        when(this.player.getOpenInventory()).thenReturn(view);
        when(view.getTopInventory().getHolder(false)).thenAnswer(call -> holder.getValue());
        this.desk.open(this.player, this.place);
        this.window = holder.getValue();
        this.bench.tray.set(this.player, this.gun);
        when(this.gun.clone()).thenReturn(this.gun);
    }

    @AfterEach
    void close() {
        this.bukkit.close();
        this.inventory.close();
        this.bench.close();
    }

    private boolean isOnTray() {
        return this.bench.tray.item(this.player).isPresent();
    }

    @Test
    void closingGivesItBackOnce() {
        this.desk.closed(this.player, this.window, Reason.PLAYER);
        this.desk.closed(this.player, this.window, Reason.PLAYER);
        assertEquals(List.of(this.gun), this.given);
        assertFalse(isOnTray());
    }

    @Test
    void whoLeavesFindsItLater() {
        this.desk.closed(this.player, this.window, Reason.DISCONNECT);
        assertEquals(List.of(), this.given);
        assertTrue(isOnTray());
        verify(this.bench.tray, atLeastOnce()).keep(this.player);
    }

    @Test
    void itDoesNotGetIntoTheInventoryOfOtherWorlds() {
        when(this.bench.tray.group(this.player)).thenReturn("creative");
        this.desk.closed(this.player, this.window, Reason.PLAYER);
        assertEquals(List.of(), this.given);
        assertTrue(isOnTray());
    }

    @Test
    void theDeadLoseItOnce() {
        List<ItemStack> drops = new ArrayList<>();
        this.desk.died(this.player, false, drops);
        this.desk.survived(this.player, false);
        this.desk.closed(this.player, this.window, Reason.DEATH);
        assertEquals(List.of(this.gun), drops);
        assertEquals(List.of(), this.given);
        assertFalse(isOnTray());
    }

    @Test
    void whoKeepsTheInventoryKeepsItToo() {
        List<ItemStack> drops = new ArrayList<>();
        this.desk.died(this.player, true, drops);
        this.desk.survived(this.player, false);
        assertEquals(List.of(), drops);
        assertEquals(List.of(this.gun), this.given);
    }

    @Test
    void itComesBackIfSomebodySavesThePlayer() {
        this.desk.died(this.player, false, new ArrayList<>());
        this.desk.survived(this.player, true);
        assertEquals(List.of(this.gun), this.given);
        assertFalse(isOnTray());
    }

    @Test
    void theServerStops() {
        this.desk.shutdown();
        this.desk.closed(this.player, this.window, Reason.UNKNOWN);
        assertEquals(List.of(), this.given);
        assertTrue(isOnTray());
    }

    /** Only the setting counts: all but chests get the lists. */
    @Test
    void theWindowIsForThoseWhoLikeChests() {
        when(this.area.styleOf(this.player)).thenReturn(MenuStyle.CHEST);
        assertTrue(this.desk.isFor(this.player));
        this.isBedrock = true;
        assertFalse(this.desk.isFor(this.player));
        this.isBedrock = false;
        when(this.area.styleOf(this.player)).thenReturn(MenuStyle.CHAT);
        assertFalse(this.desk.isFor(this.player));
        when(this.area.styleOf(this.player)).thenReturn(MenuStyle.CHEST);
        when(this.player.getGameMode()).thenReturn(GameMode.CREATIVE);
        assertTrue(this.desk.isFor(this.player), "the game mode makes no difference");
        when(this.area.styleOf(this.player)).thenReturn(MenuStyle.DIALOG);
        assertFalse(this.desk.isFor(this.player));
    }
}
