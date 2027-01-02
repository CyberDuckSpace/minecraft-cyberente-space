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
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import de.datenente.cyberente.space.TestMessages;
import de.datenente.cyberente.space.features.TestFree;
import de.datenente.cyberente.space.missions.MissionItem;
import de.datenente.cyberente.space.town.goods.TownGood;
import de.datenente.cyberente.space.town.goods.TownGoods;
import de.datenente.cyberente.space.town.inventions.Invention;
import de.datenente.cyberente.space.town.inventions.InventionItems;
import de.datenente.cyberente.space.waiting.WaitingItems;
import java.util.EnumMap;
import java.util.Map;
import net.kyori.adventure.text.Component;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

/** All ingredients for one invention, or nothing at all. */
class InventionBenchTest {

    private final TownGoods goods = mock();
    private final InventionItems items = mock();
    private final Player player = mock();
    private final PlayerInventory inventory = mock();
    private final ItemStack duckling = mock();
    private final Map<TownGood, MissionItem> present = new EnumMap<>(TownGood.class);
    private final MissionItem wool = item(64);
    private final MockedStatic<MissionItem> plain = mockStatic(MissionItem.class);
    private final MockedStatic<WaitingItems> saved = mockStatic(WaitingItems.class);
    private final InventionBench bench =
            new InventionBench(TestMessages.bundled(), this.goods, this.items, TestFree.ALL);

    private static MissionItem item(int amount) {
        MissionItem item = mock();
        when(item.name()).thenReturn(Component.text("Teil"));
        when(item.isAvailable()).thenReturn(true);
        when(item.count(any())).thenReturn(amount);
        return item;
    }

    @BeforeEach
    void prepare() {
        for (TownGood good : TownGood.values()) this.present.put(good, item(64));
        when(this.goods.get(any())).thenAnswer(call -> this.present.get(call.<TownGood>getArgument(0)));
        this.plain.when(() -> MissionItem.plain(any())).thenReturn(this.wool);
        when(this.items.create(Invention.WIND_UP_DUCKLING)).thenReturn(this.duckling);
        when(this.player.getInventory()).thenReturn(this.inventory);
        when(this.player.getGameMode()).thenReturn(GameMode.SURVIVAL);
    }

    @AfterEach
    void close() {
        this.plain.close();
        this.saved.close();
    }

    private void nothingChanges() {
        assertFalse(this.bench.build(this.player, Invention.WIND_UP_DUCKLING).isBuilt());
        this.present.values().forEach(item -> verify(item, never()).take(any(), anyInt()));
        verify(this.wool, never()).take(any(), anyInt());
        verify(this.inventory, never()).addItem(any(ItemStack[].class));
    }

    @Test
    void allPartsBecomeTheInvention() {
        assertTrue(this.bench.build(this.player, Invention.WIND_UP_DUCKLING).isBuilt());
        verify(this.present.get(TownGood.CLOCKWORK)).take(this.inventory, 3);
        verify(this.present.get(TownGood.BRASS_GEAR)).take(this.inventory, 4);
        verify(this.present.get(TownGood.COPPER_SPRING)).take(this.inventory, 2);
        verify(this.present.get(TownGood.PILLOW)).take(this.inventory, 1);
        verify(this.wool).take(this.inventory, 2);
        verify(this.inventory, times(1)).addItem(this.duckling);
    }

    @Test
    void oneMissingPartIsEnoughForNothing() {
        this.present.put(TownGood.CLOCKWORK, item(2));
        nothingChanges();
    }

    @Test
    void withoutRoomNothingIsTaken() {
        when(this.inventory.firstEmpty()).thenReturn(-1);
        nothingChanges();
    }

    @Test
    void inCreativeModeNothingIsTaken() {
        when(this.player.getGameMode()).thenReturn(GameMode.CREATIVE);
        when(this.player.hasPermission("cyberente.creative.free")).thenReturn(true);
        this.present.put(TownGood.CLOCKWORK, item(0));
        assertTrue(this.bench.build(this.player, Invention.WIND_UP_DUCKLING).isBuilt());
        verify(this.present.get(TownGood.BRASS_GEAR), never()).take(any(), anyInt());
    }

    /** Nobody could get the parts then. */
    @Test
    void whileTheMarketIsClosedNothingIsBuilt() {
        assertTrue(this.bench.isOpen());
        when(this.present.get(TownGood.PILLOW).isAvailable()).thenReturn(false);
        assertFalse(this.bench.isOpen());
        assertEquals(
                5, this.bench.needs(this.player, Invention.WIND_UP_DUCKLING).size());
    }
}
