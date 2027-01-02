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
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import de.datenente.cyberente.money.MoneyService;
import de.datenente.cyberente.space.TestMessages;
import de.datenente.cyberente.space.features.CreativeFree;
import de.datenente.cyberente.space.features.TestFree;
import de.datenente.cyberente.space.missions.MissionItem;
import de.datenente.cyberente.space.ores.OreItem;
import de.datenente.cyberente.space.ores.PlanetOre;
import de.datenente.cyberente.space.shop.ShopTill;
import de.datenente.cyberente.space.upgrades.Price;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.kyori.adventure.text.Component;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class BenchCounterTest {

    private static final Price PRICE = new Price(100, 5, 5);

    private final Player player = mock();
    private final PlayerInventory inventory = mock();
    private final ItemStack item = mock();
    private final ShopTill till = mock();
    private final OreItem ore = mock();
    private final MissionItem scute = mock();
    private final List<Boolean> deliveries = new ArrayList<>();
    private Optional<MoneyService> money = Optional.of(mock(MoneyService.class));

    private CreativeFree free = TestFree.ALL;

    private BenchCounter counter() {
        Map<PlanetOre, OreItem> ores = new EnumMap<>(PlanetOre.class);
        for (PlanetOre each : PlanetOre.values()) ores.put(each, this.ore);
        return new BenchCounter(
                TestMessages.bundled(), mock(), ores, this.scute, () -> this.money, this.till, this.free);
    }

    @BeforeEach
    void emptyPockets() {
        when(this.player.getInventory()).thenReturn(this.inventory);
        when(this.item.effectiveName()).thenReturn(Component.text("kit"));
        when(this.ore.isAvailable()).thenReturn(true);
        when(this.ore.name()).thenReturn(Component.text("ore"));
    }

    private void buy() {
        counter()
                .buy(
                        this.player,
                        this.item,
                        PRICE,
                        buyer -> true,
                        (buyer, text, isDelivered) -> this.deliveries.add(isDelivered));
    }

    @Test
    void creativePlayersPayNothing() {
        when(this.player.getGameMode()).thenReturn(GameMode.CREATIVE);
        when(this.player.hasPermission("cyberente.creative.free")).thenReturn(true);
        buy();
        assertEquals(List.of(true), this.deliveries);
        verify(this.ore, never()).take(any(), anyInt());
        verify(this.till, never()).buy(any(), any(), anyInt(), anyLong(), any(), any(), any());
    }

    /** Creative mode alone is not enough. */
    @Test
    void creativePlayersWithoutThePermissionPay() {
        when(this.player.getGameMode()).thenReturn(GameMode.CREATIVE);
        buy();
        verify(this.till).buy(eq(this.player), eq(this.item), eq(1), eq(100L), any(), any(), any());
    }

    /** With only one of the switches the other part has to be paid. */
    @Test
    void coinsAndItemsAreFreeOnTheirOwn() {
        when(this.player.getGameMode()).thenReturn(GameMode.CREATIVE);
        when(this.player.hasPermission("cyberente.creative.free")).thenReturn(true);
        this.free = new CreativeFree(() -> false, () -> true, () -> false);
        buy();
        verify(this.till).buy(eq(this.player), eq(this.item), eq(1), eq(100L), any(), any(), any());
        this.free = new CreativeFree(() -> true, () -> false, () -> false);
        buy();
        assertEquals(List.of(false), this.deliveries, "the material is missing");
    }

    /** The animals that have them can be switched off. */
    @Test
    void scutesAreOnlyAskedForWhenThereAreAny() {
        Price price = new Price(0, 0, 0, 0, 4);
        assertFalse(counter().asksFor(price));
        when(this.scute.isAvailable()).thenReturn(true);
        when(this.scute.name()).thenReturn(Component.text("scute"));
        assertTrue(counter().asksFor(price));
    }

    @Test
    void everybodyElsePays() {
        when(this.player.getGameMode()).thenReturn(GameMode.SURVIVAL);
        buy();
        verify(this.till).buy(eq(this.player), eq(this.item), eq(1), eq(100L), any(), any(), any());
        this.money = Optional.empty();
        buy();
        assertEquals(List.of(false), this.deliveries, "nothing to hand in");
    }
}
