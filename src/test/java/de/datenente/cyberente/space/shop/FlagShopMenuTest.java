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
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import de.datenente.cyberente.menu.Menu;
import de.datenente.cyberente.menu.MenuAnswers;
import de.datenente.cyberente.menu.Menus;
import de.datenente.cyberente.money.MoneyService;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.TestMessages;
import de.datenente.cyberente.space.flags.FlagDesign;
import de.datenente.cyberente.space.flags.FlagItem;
import de.datenente.cyberente.space.flags.FlagPrices;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import org.bukkit.DyeColor;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class FlagShopMenuTest {

    private static final int LARGE = 2;

    private final List<FlagDesign> designs = new ArrayList<>(List.of(design("de"), design("fr")));
    private final List<Menu> shown = new ArrayList<>();
    private final World world = mock();
    private final Player player = mock();
    private final ShopTill till = mock();
    private final FlagItem item = mock();
    private final ItemStack flag = mock();
    private boolean on = true;
    private Optional<MoneyService> money = Optional.of(mock(MoneyService.class));
    private FlagShopMenu menu;

    private static FlagDesign design(String id) {
        return new FlagDesign(id, "Flagge " + id, 15, 9, List.of(), DyeColor.WHITE, List.of());
    }

    @BeforeEach
    void shop() {
        MoneyService service = this.money.orElseThrow();
        when(service.balance(any())).thenReturn(CompletableFuture.completedFuture(1000L));
        when(service.format(anyLong())).thenAnswer(call -> call.getArgument(0) + " Coins");
        when(service.formatBoth(anyLong())).thenReturn("1000 Coins");
        TaskScheduler scheduler = mock();
        when(scheduler.runOn(any(), any(), any())).thenAnswer(call -> {
            call.<Runnable>getArgument(1).run();
            return null;
        });
        Menus menus = mock();
        doAnswer(call -> this.shown.add(call.getArgument(1))).when(menus).show(any(), any());
        when(this.flag.getType()).thenReturn(Material.WHITE_BANNER);
        when(this.flag.clone()).thenReturn(this.flag);
        when(this.item.create(any(), anyDouble(), anyDouble(), anyInt())).thenReturn(this.flag);
        when(this.player.getUniqueId()).thenReturn(UUID.randomUUID());
        when(this.player.hasPermission(ShopCommand.PERMISSION)).thenReturn(true);
        when(this.player.getGameMode()).thenReturn(GameMode.SURVIVAL);
        when(this.player.getWorld()).thenReturn(this.world);
        standAt(0);
        this.menu = new FlagShopMenu(
                scheduler,
                TestMessages.bundled(),
                menus,
                () -> this.money,
                new FlagShopMenu.Goods(
                        () -> this.designs,
                        id -> this.designs.stream()
                                .filter(design -> design.id().equals(id))
                                .findFirst(),
                        this.item,
                        new FlagPrices(150, 300, 600)),
                this.till,
                () -> this.on);
    }

    private void standAt(double x) {
        when(this.player.getLocation()).thenReturn(new Location(this.world, x, 64, 0));
    }

    private void click(int button) {
        this.shown.getLast().buttons().get(button).onClick().accept(this.player, mock(MenuAnswers.class));
    }

    /** The first flag in the largest size; only the button to buy is left. */
    private void chooseLarge() {
        this.menu.open(this.player);
        click(0);
        click(LARGE);
    }

    private void nothingIsBought() {
        verify(this.till, never()).buy(any(), any(), anyInt(), anyLong(), any());
    }

    @Test
    void theChosenSizeIsPaid() {
        chooseLarge();
        nothingIsBought();
        click(0);
        verify(this.item, atLeastOnce())
                .create(this.designs.getFirst(), FlagItem.Size.GROSS.scale(), FlagItem.Size.GROSS.scale(), 1);
        verify(this.till).buy(eq(this.player), eq(this.flag), eq(1), eq(600L), any());
    }

    @Test
    void ownFlagsAreThereAtOnceAndCanBeSearched() {
        this.menu.open(this.player);
        assertTrue(this.shown.getLast().searchable());
        this.designs.add(design("own"));
        this.menu.open(this.player);
        assertEquals(3, this.shown.getLast().buttons().size());
    }

    @Test
    void anOpenOrderGoesOnFirst() {
        this.menu.open(this.player);
        verify(this.till).deliver(this.player);
    }

    @Test
    void notInCreativeMode() {
        chooseLarge();
        when(this.player.getGameMode()).thenReturn(GameMode.CREATIVE);
        click(0);
        nothingIsBought();
    }

    @Test
    void notFromFarAway() {
        chooseLarge();
        standAt(20);
        click(0);
        nothingIsBought();
    }

    @Test
    void notWhileItIsOffOrTheFlagIsGone() {
        chooseLarge();
        this.on = false;
        click(0);
        this.on = true;
        this.designs.clear();
        click(0);
        nothingIsBought();
    }

    @Test
    void withoutMoneyThereIsNoWindow() {
        this.money = Optional.empty();
        this.menu.open(this.player);
        assertTrue(this.shown.isEmpty());
    }

    @Test
    void irisDoesNotStandInWhatPlayersHaveBuilt() {
        assertTrue(FlagKeeper.isFree(feet(true, true, true)));
        assertTrue(!FlagKeeper.isFree(feet(false, true, true)));
        assertTrue(!FlagKeeper.isFree(feet(true, false, true)));
        assertTrue(!FlagKeeper.isFree(feet(true, true, false)));
    }

    private static Block feet(boolean feetEmpty, boolean headEmpty, boolean floor) {
        Block feet = mock();
        Block head = mock();
        Block below = mock();
        when(feet.isEmpty()).thenReturn(feetEmpty);
        when(head.isEmpty()).thenReturn(headEmpty);
        when(below.isSolid()).thenReturn(floor);
        when(feet.getRelative(BlockFace.UP)).thenReturn(head);
        when(feet.getRelative(BlockFace.DOWN)).thenReturn(below);
        return feet;
    }
}
