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
package de.datenente.cyberente.space.town.workshop;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import de.datenente.cyberente.money.MoneyService;
import de.datenente.cyberente.space.TestMessages;
import de.datenente.cyberente.space.shop.ShopTill;
import de.datenente.cyberente.space.town.workshop.PaintShop.Vehicle;
import de.datenente.cyberente.space.vehicles.VehiclePaint;
import io.papermc.paper.persistence.PersistentDataContainerView;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

/** At every moment there is exactly one of the vehicle: with the player, in the order at the till, or painted. */
class PaintShopTest {

    private static final int SLOT = 2;

    private final VehiclePaint paint = mock();
    private final ShopTill till = mock();
    private final MoneyService money = mock();
    private final Player player = mock();
    private final PlayerInventory inventory = mock();
    private final ItemStack[] slots = new ItemStack[4];
    private final ItemStack red = item(1);
    private final ItemStack blue = item(1);
    private final PaintShop shop =
            new PaintShop(TestMessages.bundled(), this.paint, () -> Optional.of(this.money), this.till);

    private static ItemStack item(int amount) {
        ItemStack item = mock();
        when(item.getAmount()).thenReturn(amount);
        when(item.clone()).thenReturn(item);
        when(item.getPersistentDataContainer()).thenReturn(mock(PersistentDataContainerView.class));
        return item;
    }

    @BeforeEach
    void prepare() {
        this.slots[SLOT] = this.red;
        when(this.player.getInventory()).thenReturn(this.inventory);
        when(this.player.getGameMode()).thenReturn(GameMode.SURVIVAL);
        when(this.inventory.getStorageContents()).thenReturn(this.slots);
        when(this.inventory.getItem(anyInt())).thenAnswer(call -> this.slots[call.<Integer>getArgument(0)]);
        doAnswer(call -> this.slots[call.<Integer>getArgument(0)] = call.getArgument(1))
                .when(this.inventory)
                .setItem(anyInt(), any());
        when(this.paint.takes(this.red)).thenReturn(true);
        when(this.paint.painted(this.red, "blue")).thenReturn(this.blue);
    }

    private Vehicle vehicle() {
        List<Vehicle> vehicles = this.shop.vehicles(this.player);
        assertEquals(1, vehicles.size());
        return vehicles.getFirst();
    }

    private record Order(Supplier<Optional<List<ItemStack>>> handIn, ShopTill.Destination destination) {}

    @SuppressWarnings("unchecked")
    private Order order(long price) {
        ArgumentCaptor<Supplier<Optional<List<ItemStack>>>> handIn = ArgumentCaptor.forClass(Supplier.class);
        ArgumentCaptor<ShopTill.Destination> destination = ArgumentCaptor.forClass(ShopTill.Destination.class);
        int amount = this.blue.getAmount();
        verify(this.till)
                .buy(
                        eq(this.player),
                        eq(this.blue),
                        eq(amount),
                        eq(price),
                        handIn.capture(),
                        destination.capture(),
                        any());
        return new Order(handIn.getValue(), destination.getValue());
    }

    @Test
    void theVehicleGoesIntoTheOrderAndComesBackPainted() {
        this.shop.paint(this.player, vehicle(), "blue", (text, isPainted) -> {});
        Order order = order(PaintShop.PRICE);
        assertEquals(this.red, this.slots[SLOT], "it stays until the till takes it");
        assertEquals(Optional.of(List.of(this.red)), order.handIn().get());
        assertEquals(null, this.slots[SLOT]);
        assertTrue(order.destination().takes(this.player));
        assertEquals(this.blue, this.slots[SLOT]);
    }

    /** Then the till looks for another place, and keeps it as long as there is none. */
    @Test
    void itNeverReplacesAnotherItem() {
        this.shop.paint(this.player, vehicle(), "blue", (text, isPainted) -> {});
        Order order = order(PaintShop.PRICE);
        order.handIn().get();
        ItemStack other = item(1);
        this.slots[SLOT] = other;
        assertFalse(order.destination().takes(this.player));
        assertEquals(other, this.slots[SLOT]);
    }

    @Test
    void everyOneOfAStackCosts() {
        when(this.red.getAmount()).thenReturn(3);
        when(this.blue.getAmount()).thenReturn(3);
        this.shop.paint(this.player, vehicle(), "blue", (text, isPainted) -> {});
        order(3 * PaintShop.PRICE);
    }

    @Test
    void whatIsNoLongerThereIsNotPaid() {
        Vehicle old = vehicle();
        this.slots[SLOT] = item(1);
        this.shop.paint(this.player, old, "blue", (text, isPainted) -> assertFalse(isPainted));
        verify(this.till, never()).buy(any(), any(), anyInt(), anyLong(), any(), any(), any());
    }

    @Test
    void inCreativeModeItIsFree() {
        when(this.player.getGameMode()).thenReturn(GameMode.CREATIVE);
        when(this.blue.effectiveName()).thenReturn(net.kyori.adventure.text.Component.text("Auto"));
        this.shop.paint(this.player, vehicle(), "blue", (text, isPainted) -> assertTrue(isPainted));
        assertEquals(this.blue, this.slots[SLOT]);
        verify(this.till, never()).buy(any(), any(), anyInt(), anyLong(), any(), any(), any());
    }
}
