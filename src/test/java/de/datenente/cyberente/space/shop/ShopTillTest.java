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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockConstruction;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.money.Balance;
import de.datenente.cyberente.money.Booking;
import de.datenente.cyberente.money.MoneyService;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.TestModes;
import de.datenente.cyberente.space.features.TestFree;
import de.datenente.cyberente.space.waiting.PlayerData;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.logging.Logger;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.persistence.PersistentDataContainer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedConstruction;
import org.mockito.MockedStatic;

class ShopTillTest {

    private static final ItemStack BREAD = stack(1, 64);

    private static ItemStack stack(int amount, int size) {
        ItemStack stack = mock();
        when(stack.getAmount()).thenReturn(amount);
        when(stack.getMaxStackSize()).thenReturn(size);
        return stack;
    }

    private static ItemStack bread(int amount) {
        ItemStack stack = stack(amount, 64);
        when(stack.isSimilar(BREAD)).thenReturn(true);
        return stack;
    }

    @Test
    void emptySlotsHoldAWholeStack() {
        ItemStack[] slots = {null, stack(1, 1)};
        assertTrue(ShopTill.hasRoom(slots, BREAD, 64));
        assertFalse(ShopTill.hasRoom(slots, BREAD, 65));
    }

    @Test
    void startedStacksAreFilledUp() {
        ItemStack[] slots = {bread(60), bread(64), stack(1, 64)};
        assertTrue(ShopTill.hasRoom(slots, BREAD, 4));
        assertFalse(ShopTill.hasRoom(slots, BREAD, 5));
    }

    /** Admins can have stacks that are larger than allowed. */
    @Test
    void stacksThatAreTooLargeTakeNoRoomFromOthers() {
        assertTrue(ShopTill.hasRoom(new ItemStack[] {bread(99), null}, BREAD, 64));
        assertFalse(ShopTill.hasRoom(new ItemStack[] {bread(99)}, BREAD, 1));
    }

    // region Full inventory
    private static final UUID BUYER = UUID.randomUUID();

    private final TaskScheduler scheduler = mock();
    private final MoneyService money = mock();
    private final Player player = mock();
    private final PlayerInventory inventory = mock();
    private final ShopTill.Answer answer = mock();
    private final ShopTill till = new ShopTill(
            new ShopTill.Counter("shop", new ShopTill.Texts("off", "open", "full", "kept", "poor", "paid", "bought")),
            mock(Logger.class),
            this.scheduler,
            mock(Messages.class),
            TestModes.space(() -> Optional.of(this.money)),
            TestFree.ALL);

    /** Every slot is taken by something else. */
    private void fill() {
        ItemStack[] slots = {stack(1, 64), stack(1, 1)};
        when(this.inventory.getStorageContents()).thenReturn(slots);
    }

    @BeforeEach
    void prepare() {
        PersistentDataContainer data = PlayerData.container(Map.of());
        when(this.player.getPersistentDataContainer()).thenReturn(data);
        when(this.player.getInventory()).thenReturn(this.inventory);
        when(this.player.getUniqueId()).thenReturn(BUYER);
        when(this.money.isAvailable()).thenReturn(true);
        when(this.scheduler.runGlobal(any())).thenAnswer(call -> {
            call.<Runnable>getArgument(0).run();
            return null;
        });
        when(this.scheduler.runOn(any(), any(), any())).thenAnswer(call -> {
            call.<Runnable>getArgument(1).run();
            return null;
        });
    }

    @Test
    void withoutRoomNothingIsPaid() {
        fill();
        try (MockedStatic<ShopOrder> orders = mockStatic(ShopOrder.class)) {
            this.till.buy(this.player, BREAD, 1, 10, this.answer);
        }
        verify(this.answer).accept(eq(this.player), any(), eq(false));
        verify(this.money, never()).withdraw(any(), anyLong(), any(), any());
        nothingIsReplaced();
    }

    @Test
    void inCreativeModeItIsFree() {
        when(this.player.getGameMode()).thenReturn(GameMode.CREATIVE);
        when(this.player.hasPermission("cyberente.creative.free")).thenReturn(true);
        fill();
        ItemStack nothing = mock();
        when(nothing.isEmpty()).thenReturn(true);
        when(this.player.getItemOnCursor()).thenReturn(nothing);
        try (MockedStatic<ShopOrder> orders = mockStatic(ShopOrder.class)) {
            this.till.buy(this.player, BREAD, 1, 10, this.answer);
            verify(this.answer).accept(eq(this.player), any(), eq(false));
            this.till.buy(this.player, BREAD, 1, 10, () -> Optional.of(List.of()), player -> true, this.answer);
            verify(this.answer).accept(eq(this.player), any(), eq(true));
        }
        verify(this.money, never()).withdraw(any(), anyLong(), any(), any());
    }

    /** Something was picked up while the database worked: the item waits until there is room, and comes once. */
    @Test
    void whatIsPaidWaitsForRoom() {
        ItemStack bought = stack(1, 64);
        when(bought.getType()).thenReturn(Material.BREAD);
        when(bought.asQuantity(anyInt())).thenReturn(bought);
        ShopOrder order = new ShopOrder(UUID.randomUUID(), bought, 1, 10, List.of());
        when(this.money.withdraw(any(), anyLong(), any(), any()))
                .thenReturn(
                        CompletableFuture.completedFuture(new Booking(Booking.Status.BOOKED, new Balance(5, 1), null)));
        fill();
        try (MockedStatic<ShopOrder> orders = mockStatic(ShopOrder.class);
                MockedStatic<Bukkit> server = mockStatic(Bukkit.class)) {
            orders.when(() -> ShopOrder.of(any(), any())).thenReturn(order);
            server.when(() -> Bukkit.getPlayer(BUYER)).thenReturn(this.player);

            this.till.deliver(this.player);
            nothingIsReplaced();
            orders.verify(() -> ShopOrder.clear(any(), any()), never());

            when(this.inventory.getStorageContents()).thenReturn(new ItemStack[] {null});
            this.till.deliver(this.player);
            verify(this.inventory, times(1)).addItem(bought);
            orders.verify(() -> ShopOrder.clear(any(), any()), times(1));
        }
    }

    /** It gets into something else, also with a full inventory; the inventory gets nothing then. */
    @Test
    void whatHasAnotherPlaceNeedsNoRoom() {
        AtomicReference<ShopOrder> order = new AtomicReference<>();
        ItemStack nothing = mock();
        when(nothing.isEmpty()).thenReturn(true);
        when(this.player.getItemOnCursor()).thenReturn(nothing);
        ItemStack bought = stack(1, 1);
        when(bought.asOne()).thenReturn(bought);
        when(bought.getType()).thenReturn(Material.ECHO_SHARD);
        when(this.money.withdraw(any(), anyLong(), any(), any()))
                .thenReturn(
                        CompletableFuture.completedFuture(new Booking(Booking.Status.BOOKED, new Balance(5, 1), null)));
        fill();
        AtomicInteger built = new AtomicInteger();
        ShopTill.Destination place = player -> built.incrementAndGet() == 1;
        try (MockedConstruction<ShopOrder> orders = mockConstruction(ShopOrder.class, (made, context) -> {
                    when(made.id()).thenReturn(BUYER);
                    when(made.item()).thenReturn(bought);
                    when(made.amount()).thenReturn(1);
                    order.set(made);
                });
                MockedStatic<ShopOrder> saved = mockStatic(ShopOrder.class);
                MockedStatic<Bukkit> server = mockStatic(Bukkit.class)) {
            saved.when(() -> ShopOrder.of(any(), any())).thenAnswer(call -> order.get());
            saved.when(() -> ShopOrder.clear(any(), any())).thenAnswer(call -> {
                order.set(null);
                return null;
            });
            server.when(() -> Bukkit.getPlayer(BUYER)).thenReturn(this.player);
            this.till.buy(this.player, bought, 1, 10, () -> Optional.of(List.of()), place, this.answer);
        }
        assertEquals(1, built.get());
        assertNull(order.get(), "the order is over");
        verify(this.answer).accept(eq(this.player), any(), eq(true));
        nothingIsReplaced();
    }

    private void nothingIsReplaced() {
        verify(this.inventory, never()).addItem(any(ItemStack[].class));
        verify(this.inventory, never()).setItem(anyInt(), any());
    }
    // endregion
}
