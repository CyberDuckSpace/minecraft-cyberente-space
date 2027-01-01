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

import de.datenente.cyberente.menu.Menu;
import de.datenente.cyberente.menu.MenuEntry;
import de.datenente.cyberente.menu.MenuIcon;
import de.datenente.cyberente.menu.Menus;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.money.MoneyService;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.flags.FlagDesign;
import de.datenente.cyberente.space.flags.FlagItem;
import de.datenente.cyberente.space.flags.FlagPrices;
import de.datenente.cyberente.space.modes.PlayMode;
import java.util.List;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.BooleanSupplier;
import java.util.function.Function;
import java.util.function.Supplier;
import net.kyori.adventure.text.Component;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * The windows of the flag shop: the flag, its size, buy. All on the player's thread. As in {@link ShopMenu} every click asks
 * again what is allowed, there and paid for.
 */
final class FlagShopMenu {

    /**
     * What is sold.
     *
     * @param designs all there are at the moment
     * @param design one by its id
     */
    record Goods(
            Supplier<List<FlagDesign>> designs,
            Function<String, Optional<FlagDesign>> design,
            FlagItem item,
            FlagPrices prices) {

        ItemStack create(FlagDesign design, FlagItem.Size size) {
            return this.item.create(design, size.scale(), size.scale(), 1);
        }
    }

    private final TaskScheduler scheduler;
    private final Messages messages;
    private final Menus menus;
    private final Supplier<Optional<MoneyService>> money;
    private final Goods goods;
    private final ShopTill till;
    private final BooleanSupplier enabled;

    /** @param money empty while the money is switched off */
    FlagShopMenu(
            TaskScheduler scheduler,
            Messages messages,
            Menus menus,
            Supplier<Optional<MoneyService>> money,
            Goods goods,
            ShopTill till,
            BooleanSupplier enabled) {
        this.scheduler = scheduler;
        this.messages = messages;
        this.menus = menus;
        this.money = money;
        this.goods = goods;
        this.till = till;
        this.enabled = enabled;
    }

    /** In front of Iris. */
    void open(Player player) {
        if (!isAllowed(player)) return;
        this.till.deliver(player);
        Counter counter = Counter.at(player, null);
        withMoney(player, (service, balance) -> showFlags(player, counter));
    }

    private boolean isAllowed(Player player) {
        if (!player.hasPermission(ShopCommand.PERMISSION)) {
            this.messages.send(player, "common.no-permission");
            return false;
        }
        if (!PlayMode.of(player).hasTrade()) {
            this.messages.send(player, "lucky.no-trade");
            return false;
        }
        if (this.enabled.getAsBoolean()) return true;
        this.messages.send(player, "flag-shop.disabled");
        return false;
    }

    /** With the balance of this moment. */
    private void withMoney(Player player, BiConsumer<MoneyService, Long> next) {
        Optional<MoneyService> service = this.money.get();
        if (service.isEmpty()) {
            this.messages.send(player, "shop.no-money");
            return;
        }
        service.get().balance(player.getUniqueId()).whenComplete((balance, error) -> {
            if (error != null) this.messages.send(player, "common.database-unavailable");
            else this.scheduler.runOn(player, () -> next.accept(service.get(), balance), null);
        });
    }

    // region Windows
    private void showFlags(Player player, Counter counter) {
        Menu.Builder menu = Menu.list(this.messages.text("flag-shop.title")).searchable();
        for (FlagDesign design : this.goods.designs().get()) {
            menu.button(MenuEntry.of(
                    Component.text(design.name()),
                    MenuIcon.of(this.goods.create(design, FlagItem.Size.DEFAULT)),
                    clicker -> showSizes(clicker, counter, design.id())));
        }
        this.menus.show(player, menu.build());
    }

    private void showSizes(Player player, Counter counter, String id) {
        if (!isAllowed(player)) return;
        FlagDesign design = find(player, id);
        if (design == null) return;
        withMoney(player, (service, balance) -> {
            Menu.Builder menu = Menu.list(Component.text(design.name()))
                    .text(this.messages.text("shop.menu.balance", service.formatBoth(balance)))
                    .back(clicker -> showFlags(clicker, counter));
            for (FlagItem.Size size : FlagItem.Size.values()) {
                Component label = this.messages.text(
                        "shop.menu.one",
                        name(size),
                        service.format(this.goods.prices().of(size)));
                menu.button(MenuEntry.of(
                                label,
                                MenuIcon.of(this.goods.create(design, size)),
                                clicker -> showFlag(clicker, counter, id, size, null))
                        .withHint(blocks(design, size)));
            }
            this.menus.show(player, menu.build());
        });
    }

    /** @param result of the last purchase, on top */
    private void showFlag(Player player, Counter counter, String id, FlagItem.Size size, @Nullable Component result) {
        if (!isAllowed(player)) return;
        FlagDesign design = find(player, id);
        if (design == null) return;
        withMoney(player, (service, balance) -> {
            Menu.Builder menu = Menu.list(Component.text(design.name()));
            if (result != null) menu.text(result);
            menu.text(this.messages.text("flag-shop.size", name(size), blocks(design, size)))
                    .text(this.messages.text("shop.menu.balance", service.formatBoth(balance)))
                    .button(MenuEntry.of(
                            this.messages.text(
                                    "shop.menu.buy-one",
                                    service.format(this.goods.prices().of(size))),
                            MenuIcon.of(this.goods.create(design, size)),
                            clicker -> buy(clicker, counter, id, size)))
                    .back(clicker -> showSizes(clicker, counter, id));
            this.menus.show(player, menu.build());
        });
    }

    private Component name(FlagItem.Size size) {
        return this.messages.text(
                switch (size) {
                    case KLEIN -> "flag-shop.size.klein";
                    case MITTEL -> "flag-shop.size.mittel";
                    case GROSS -> "flag-shop.size.gross";
                });
    }

    private Component blocks(FlagDesign design, FlagItem.Size size) {
        return Component.text(
                FlagItem.sizeText(this.messages, design.width() * size.scale(), design.height() * size.scale()));
    }

    /** Null, and the player knows, if an admin has removed it in the meantime. */
    private @Nullable FlagDesign find(Player player, String id) {
        Optional<FlagDesign> design = this.goods.design().apply(id);
        if (design.isEmpty()) this.messages.send(player, "shop.gone");
        return design.orElse(null);
    }
    // endregion

    /** The money is counted by the till. Clicked twice it is bought and paid twice. */
    private void buy(Player player, Counter counter, String id, FlagItem.Size size) {
        if (!isAllowed(player)) return;
        // Money is worth nothing to somebody who has everything
        if (player.getGameMode() == GameMode.CREATIVE) {
            this.messages.send(player, "shop.creative");
            return;
        }
        if (!counter.isNear(player)) {
            this.messages.send(player, "flag-shop.too-far");
            return;
        }
        FlagDesign design = find(player, id);
        if (design == null) return;
        ItemStack item = this.goods.create(design, size);
        this.till.buy(player, item, 1, this.goods.prices().of(size), (buyer, result, isDelivered) -> {
            // Also in the chat, where it stays
            buyer.sendMessage(result);
            // Not for somebody who has left and come back
            if (buyer == player) showFlag(player, counter, id, size, result);
        });
    }
}
