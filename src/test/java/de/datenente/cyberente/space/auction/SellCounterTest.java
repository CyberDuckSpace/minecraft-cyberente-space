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
package de.datenente.cyberente.space.auction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.nullable;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import de.datenente.cyberente.menu.SlotPictures;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.money.MoneyService;
import de.datenente.cyberente.space.menus.Windows;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;

/** The way from the item to the offer. The item stays in the inventory of the player all the time. */
class SellCounterTest {

    private static final int SLOT = 12;

    /** The first one of the armor. */
    private static final int BOOTS = 36;

    private static final AuctionConfig.Offers LIMITS = new AuctionConfig.Offers(10, Duration.ofHours(5), 1, 1_000, 10);

    private MockedStatic<Bukkit> bukkit;
    private MockedStatic<ItemStack> items;

    private final Messages messages = mock();
    private final Windows windows = mock();
    private final SlotPictures pictures = mock();
    private final AuctionDatabase database = mock();
    private final ConsignmentDesk desk = mock();
    private final AuctionAccess access = mock();
    private final MoneyService money = mock();
    private final Player player = mock(RETURNS_DEEP_STUBS);
    private final PlayerInventory own = mock();
    private final ItemStack item = item();
    private final Consumer<Player> back = mock();

    private final SellCounter counter = new SellCounter(
            new SellTexts(this.messages, LIMITS),
            mock(),
            this.windows,
            this.pictures,
            this.database,
            this.desk,
            this.access);

    /** The one the player sees; null after it was closed. */
    private InventoryHolder shown;

    private static ItemStack item() {
        ItemStack item = mock();
        when(item.clone()).thenReturn(item);
        return item;
    }

    @BeforeEach
    void plays() {
        this.bukkit = mockStatic(Bukkit.class);
        this.items = mockStatic(ItemStack.class);
        ItemStack nothing = item();
        when(nothing.isEmpty()).thenReturn(true);
        this.items.when(ItemStack::empty).thenReturn(nothing);
        this.items.when(() -> ItemStack.of(any(Material.class))).thenAnswer(call -> item());
        this.bukkit
                .when(() -> Bukkit.createInventory(any(), anyInt(), nullable(Component.class)))
                .thenAnswer(call -> {
                    Inventory inventory = mock();
                    when(inventory.getHolder(false)).thenReturn(call.getArgument(0));
                    return inventory;
                });
        when(this.messages.text(any(), any(Object[].class))).thenReturn(Component.empty());
        when(this.messages.shownTo(any(), any())).thenReturn(Component.empty());
        when(this.money.text(anyLong())).thenReturn(Component.empty());
        when(this.desk.problem(any())).thenReturn(Optional.empty());
        when(this.desk.problem(any(), any())).thenReturn(Optional.empty());
        when(this.player.getUniqueId()).thenReturn(new UUID(0, 1));
        when(this.player.getInventory()).thenReturn(this.own);
        when(this.player.getOpenInventory().getTopInventory().getHolder(false)).thenAnswer(call -> this.shown);
        when(this.own.getItem(SLOT)).thenReturn(this.item);
        doAnswer(call -> {
                    this.shown = call.<Inventory>getArgument(1).getHolder(false);
                    return null;
                })
                .when(this.pictures)
                .open(any(), any(), any());
        doAnswer(call -> this.shown = null).when(this.player).closeInventory();
        doAnswer(call -> {
                    call.<Consumer<AuctionAccess.Visit>>getArgument(1).accept(new AuctionAccess.Visit(this.money, 0));
                    return null;
                })
                .when(this.access)
                .visit(any(), any());
        this.counter.open(this.player, this.back);
    }

    @AfterEach
    void close() {
        this.bukkit.close();
        this.items.close();
    }

    private SellWindow window() {
        return (SellWindow) this.shown;
    }

    private void choose(int slot) {
        this.counter.choose(this.player, window(), slot);
    }

    /** What the question for the price leads to. */
    private record Question(Consumer<Long> typed, Consumer<Player> back) {}

    private Question askedForPrice() {
        ArgumentCaptor<Consumer<Long>> typed = ArgumentCaptor.captor();
        ArgumentCaptor<Consumer<Player>> back = ArgumentCaptor.captor();
        this.counter.click(this.player, window(), SellWindow.PRICE);
        verify(this.windows).askForMoney(eq(this.player), any(), any(), any(), typed.capture(), back.capture());
        return new Question(typed.getValue(), back.getValue());
    }

    @Test
    void aClickChoosesWithoutTakingAnything() {
        choose(SLOT);
        assertEquals(new Choice(SLOT, this.item), window().draft().choice());
        verify(this.own, never()).setItem(anyInt(), any());
    }

    @Test
    void nothingArmorAndWhatIsNotForSaleAreNotChosen() {
        choose(SLOT + 1);
        choose(BOOTS);
        when(this.desk.problem(this.player, this.item)).thenReturn(Optional.of("auction.sell.gear"));
        choose(SLOT);
        assertNull(window().draft().choice());
        verify(this.messages).send(this.player, "auction.sell.gear");
        assertThrows(IllegalArgumentException.class, () -> new Choice(BOOTS, this.item));
    }

    @Test
    void theChoiceStaysWhileThePriceIsTyped() {
        choose(SLOT);
        Question question = askedForPrice();
        assertNull(this.shown);
        question.typed().accept(100L);
        assertEquals(new Choice(SLOT, this.item), window().draft().choice());
        assertEquals(100, window().draft().price());
    }

    @Test
    void theWayBackAndAWrongPriceKeepTheChoice() {
        choose(SLOT);
        Question question = askedForPrice();
        question.back().accept(this.player);
        assertEquals(new Choice(SLOT, this.item), window().draft().choice());
        question.typed().accept(1_001L);
        assertEquals(new Choice(SLOT, this.item), window().draft().choice());
        assertFalse(window().draft().hasPrice());
    }

    @Test
    void whatIsNotThereAnyMoreIsNotOffered() {
        choose(SLOT);
        askedForPrice().typed().accept(100L);
        ItemStack other = item();
        when(this.own.getItem(SLOT)).thenReturn(other);
        this.counter.click(this.player, window(), SellWindow.OFFER);
        verify(this.messages).send(this.player, "auction.sell.item-changed");
        assertNull(window().draft().choice());
        assertTrue(window().draft().hasPrice());
        verify(this.windows, never()).load(any(), any(), any());
    }

    @Test
    void offersWhatWasChosen() {
        when(this.database.of(any())).thenReturn(CompletableFuture.completedFuture(List.of()));
        choose(SLOT);
        askedForPrice().typed().accept(100L);
        this.counter.click(this.player, window(), SellWindow.OFFER);
        verify(this.windows).load(eq(this.player), any(), any());
        verify(this.desk, never()).sell(any(), any(), anyLong(), any());
    }

    @Test
    void goesBackToWhereHeCameFrom() {
        this.counter.click(this.player, window(), SellWindow.BACK);
        assertNull(this.shown);
        verify(this.back).accept(this.player);
    }

    /** The plugin ends: nobody stops clicks on the copies any more. */
    @Test
    void leavesNothingInTheWindow() {
        choose(SLOT);
        Inventory inventory = window().getInventory();
        this.counter.close();
        verify(inventory).clear();
    }
}
