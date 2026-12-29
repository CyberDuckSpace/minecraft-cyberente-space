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
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.nullable;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.shop.ShopTill;
import de.datenente.cyberente.space.suit.SuitItems;
import de.datenente.cyberente.space.suit.SuitPiece;
import de.datenente.cyberente.space.suit.bench.SuitWorkshop.Part;
import de.datenente.cyberente.space.suit.modules.ModuleItems;
import de.datenente.cyberente.space.suit.modules.ModuleSet;
import de.datenente.cyberente.space.suit.modules.SuitModule;
import de.datenente.cyberente.space.upgrades.Price;
import de.datenente.cyberente.space.upgrades.Upgrade;
import de.datenente.cyberente.space.upgrades.UpgradeKits;
import java.util.Arrays;
import java.util.IdentityHashMap;
import java.util.Map;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;

/** A module that is built in gets better in the suit: paid once, only for the next level, and nothing in the inventory. */
class ModuleUpgradeTest {

    private static final int SLOT = 3;

    private final BenchFixture bench = new BenchFixture();
    private final BenchCounter counter = mock();
    private final Messages messages = mock();
    private final BenchSteps.Done done = mock();
    private final BenchSteps steps = new BenchSteps(
            this.messages,
            this.bench.workshop,
            this.counter,
            mock(ModuleItems.class),
            mock(UpgradeKits.class),
            player -> {});

    private final Map<ItemStack, ModuleSet> suits = new IdentityHashMap<>();
    private final MockedStatic<SuitItems> suitItems = mockStatic(SuitItems.class);
    private final Upgrade backpack = this.bench.workshop.upgrade(SuitModule.BACKPACK);
    private Part suit;

    @BeforeEach
    void prepare() {
        this.suitItems
                .when(() -> SuitItems.pieceOf(nullable(ItemStack.class)))
                .thenAnswer(
                        call -> this.suits.containsKey(call.<ItemStack>getArgument(0)) ? SuitPiece.CHESTPLATE : null);
        this.suitItems
                .when(() -> SuitItems.modulesOf(nullable(ItemStack.class)))
                .thenAnswer(call -> this.suits.getOrDefault(call.<ItemStack>getArgument(0), ModuleSet.NONE));
        when(this.bench.suits.withModules(any(), any())).thenAnswer(call -> suit(call.getArgument(1)));
        when(this.messages.text(any(), any(Object[].class))).thenReturn(Component.empty());
        when(this.bench.player.getLocation()).thenReturn(new Location(null, 0, 0, 0));
        this.bench.slots[SLOT] =
                suit(ModuleSet.NONE.with(SuitModule.BACKPACK, 1).with(SuitModule.SHIELD, 2));
        this.suit = this.bench.workshop.part(this.bench.player, SLOT).orElseThrow();
    }

    @AfterEach
    void close() {
        this.suitItems.close();
        this.bench.close();
    }

    private ItemStack suit(ModuleSet modules) {
        ItemStack item = BenchFixture.item();
        this.suits.put(item, modules);
        return item;
    }

    private ModuleSet present() {
        return this.suits.get(this.bench.slots[SLOT]);
    }

    private void click(int level) {
        this.steps.improve(this.bench.player, this.suit, this.backpack, level, this.done);
    }

    private ShopTill.Destination paid(long coins) {
        ArgumentCaptor<ShopTill.Destination> destination = ArgumentCaptor.captor();
        verify(this.counter)
                .buy(eq(this.bench.player), any(), eq(new Price(coins, 0, 0)), destination.capture(), any());
        return destination.getValue();
    }

    @Test
    void itStaysInTheSuitWithAFullInventory() {
        this.bench.fill();
        ItemStack[] before = this.bench.slots.clone();
        click(2);
        ShopTill.Destination destination = paid(20);
        assertEquals(1, present().level(SuitModule.BACKPACK), "nothing before it is paid");
        assertTrue(destination.takes(this.bench.player));
        assertEquals(2, present().level(SuitModule.BACKPACK));
        assertEquals(2, present().level(SuitModule.SHIELD), "the others stay");
        before[SLOT] = this.bench.slots[SLOT];
        assertTrue(Arrays.equals(before, this.bench.slots), "something else has changed");
        assertFalse(destination.takes(this.bench.player), "twice");
        assertEquals(2, present().level(SuitModule.BACKPACK));
    }

    @Test
    void aSecondClickCostsNothing() {
        click(2);
        assertTrue(paid(20).takes(this.bench.player));
        click(2);
        verify(this.counter, times(1)).buy(any(), any(), any(), any(), any());
    }

    @Test
    void switchedOffItStaysOff() {
        this.bench.slots[SLOT] = suit(present().switched(SuitModule.BACKPACK, false));
        click(2);
        assertTrue(paid(20).takes(this.bench.player));
        assertEquals(
                new ModuleSet.Installed(2, false),
                present().find(SuitModule.BACKPACK).orElseThrow());
    }

    /** What is paid waits as an item then, see {@link UpgradeKits}. */
    @Test
    void takenOutInBetweenItIsNotBuiltIn() {
        click(2);
        this.bench.slots[SLOT] = suit(present().without(SuitModule.BACKPACK));
        assertFalse(paid(20).takes(this.bench.player));
        assertEquals(0, present().level(SuitModule.BACKPACK));
        assertFalse(paid(20).takes(mock(Player.class)), "back with a new body");
    }

    @Test
    void onlyTheNextLevelOfWhatIsBuiltIn() {
        click(3);
        this.bench.slots[SLOT] = suit(present().with(SuitModule.BACKPACK, 3));
        click(4);
        this.bench.slots[SLOT] = suit(ModuleSet.NONE);
        click(1);
        verify(this.counter, never()).buy(any(), any(), any(), any(), any());
    }
}
