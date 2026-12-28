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

import de.datenente.cyberente.menu.MenuDialogs;
import de.datenente.cyberente.menu.MenuIcon;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.money.MoneyService;
import de.datenente.cyberente.scheduler.TaskScheduler;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.stream.Stream;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * The windows of the shop: groups, the things of a group, how many of one. All on the player's thread. A window can stay
 * open for long, as lines in the chat even after a click, so every click asks again what is allowed, there and paid for.
 */
final class ShopMenu {

    private final TaskScheduler scheduler;
    private final Messages messages;
    private final MenuDialogs dialogs;
    private final Supplier<Optional<MoneyService>> money;
    private final List<ShopGroup> groups;
    private final ShopItems items;
    private final ShopTill till;
    private final BooleanSupplier enabled;
    private final Predicate<Player> hasPack;

    ShopMenu(
            TaskScheduler scheduler,
            Messages messages,
            Supplier<Optional<MoneyService>> money,
            List<ShopGroup> groups,
            ShopItems items,
            ShopTill till,
            BooleanSupplier enabled,
            Predicate<Player> hasPack) {
        this.scheduler = scheduler;
        this.messages = messages;
        this.dialogs = new MenuDialogs(scheduler, messages);
        this.money = money;
        this.groups = groups;
        this.items = items;
        this.till = till;
        this.enabled = enabled;
        this.hasPack = hasPack;
    }

    /** Something that can be bought now. */
    private record Goods(ShopOffer offer, ItemStack item) {}

    /** What the windows show at the top. */
    private record Visit(MoneyService service, long balance) {

        String money() {
            return this.service.formatBoth(this.balance);
        }
    }

    // region Groups
    void open(Player player) {
        if (isAllowed(player)) this.till.deliver(player);
        visit(player, visit -> showGroups(player, visit));
    }

    /** Only while the player may shop, with the balance of this moment. */
    private void visit(Player player, Consumer<Visit> next) {
        if (!isAllowed(player)) return;
        Optional<MoneyService> service = this.money.get();
        if (service.isEmpty()) {
            this.messages.send(player, "shop.no-money");
            return;
        }
        service.get().balance(player.getUniqueId()).whenComplete((balance, error) -> {
            if (error != null) this.messages.send(player, "common.database-unavailable");
            else this.scheduler.runOn(player, () -> next.accept(new Visit(service.get(), balance)), null);
        });
    }

    private void showGroups(Player player, Visit visit) {
        List<ActionButton> buttons = new ArrayList<>();
        for (ShopGroup group : this.groups) {
            if (goods(group).isEmpty()) continue;
            buttons.add(this.dialogs.button(
                    Component.text(group.name()),
                    icon(player, group),
                    (clicker, view) -> visit(clicker, now -> showGroup(clicker, group, now))));
        }
        ActionButton close =
                this.dialogs.button(this.messages.text("menu.close"), Material.BARRIER, (clicker, view) -> {});
        List<DialogBody> body = List.of(text(this.messages.text("shop.menu.balance", visit.money())));
        show(player, this.messages.text("shop.menu.title"), body, buttons, close);
    }

    /** The first thing for sale if there is no such item or its feature is off. */
    private MenuIcon icon(Player player, ShopGroup group) {
        return Stream.concat(Stream.of(group.icon()), group.offers().stream().map(ShopOffer::item))
                .flatMap(id -> this.items.create(id).stream())
                .findFirst()
                .map(item -> ShopItems.icon(item, this.hasPack.test(player)))
                .orElseGet(() -> MenuIcon.of(Material.PAPER));
    }

    /** Things whose feature is off or that this version does not have are left out. */
    private List<Goods> goods(ShopGroup group) {
        return group.offers().stream()
                .flatMap(offer -> this.items.create(offer.item()).map(item -> new Goods(offer, item)).stream())
                .toList();
    }
    // endregion

    // region Group
    private void showGroup(Player player, ShopGroup group, Visit visit) {
        List<ActionButton> buttons = new ArrayList<>();
        for (Goods goods : goods(group)) {
            buttons.add(this.dialogs.button(
                    label(goods),
                    ShopItems.icon(goods.item(), this.hasPack.test(player)),
                    (clicker, view) -> visit(clicker, now -> showGoods(clicker, group, goods.offer(), now, null))));
        }
        List<DialogBody> body = List.of(
                text(this.messages.text("shop.menu.balance", visit.money())),
                text(this.messages.text(
                        "shop.menu.prices", visit.service().getSettings().currency())));
        show(
                player,
                Component.text(group.name()),
                body,
                buttons,
                back(clicker -> visit(clicker, now -> showGroups(clicker, now))));
    }

    private Component label(Goods goods) {
        ShopOffer offer = goods.offer();
        Component name = goods.item().effectiveName();
        return offer.amount() == 1
                ? this.messages.text("shop.menu.one", name, offer.price())
                : this.messages.text("shop.menu.pack", offer.amount(), name, offer.price());
    }
    // endregion

    // region One thing
    /** @param result of the last purchase, on top */
    private void showGoods(Player player, ShopGroup group, ShopOffer offer, Visit visit, @Nullable Component result) {
        Optional<ItemStack> item = this.items.create(offer.item());
        if (item.isEmpty()) {
            this.messages.send(player, "shop.gone");
            return;
        }
        List<ActionButton> buttons = new ArrayList<>();
        for (int packs : offer.packs(item.get().getMaxStackSize())) {
            String price = visit.service().format(offer.price(packs));
            int amount = offer.amount(packs);
            Component label = amount == 1
                    ? this.messages.text("shop.menu.buy-one", price)
                    : this.messages.text("shop.menu.buy", amount, price);
            buttons.add(this.dialogs.button(
                    label,
                    ShopItems.icon(item.get(), this.hasPack.test(player)),
                    (clicker, view) -> buy(clicker, group, offer, packs)));
        }
        List<DialogBody> body = new ArrayList<>();
        if (result != null) body.add(text(result));
        body.add(text(this.messages.text("shop.menu.balance", visit.money())));
        show(
                player,
                item.get().effectiveName(),
                body,
                buttons,
                back(clicker -> visit(clicker, now -> showGroup(clicker, group, now))));
    }

    /** The money is counted by the till. Clicked twice it is bought and paid twice. */
    private void buy(Player player, ShopGroup group, ShopOffer offer, int packs) {
        if (!isAllowed(player)) return;
        Optional<ItemStack> item = this.items.create(offer.item());
        if (item.isEmpty()) {
            this.messages.send(player, "shop.gone");
            return;
        }
        this.till.buy(player, item.get(), offer.amount(packs), offer.price(packs), (buyer, result, isDelivered) -> {
            // Also in the chat, where it stays
            buyer.sendMessage(result);
            // Not for somebody who has left and come back
            if (buyer == player) visit(player, now -> showGoods(player, group, offer, now, result));
        });
    }
    // endregion

    private boolean isAllowed(Player player) {
        if (!player.hasPermission(ShopCommand.PERMISSION)) {
            this.messages.send(player, "common.no-permission");
            return false;
        }
        if (this.enabled.getAsBoolean()) return true;
        this.messages.send(player, "shop.disabled");
        return false;
    }

    private void show(
            Player player, Component title, List<DialogBody> body, List<ActionButton> buttons, ActionButton exit) {
        this.dialogs.show(player, title, body, List.of(), buttons, MenuDialogs.COLUMNS, exit);
    }

    private ActionButton back(Consumer<Player> to) {
        return this.dialogs.button(
                this.messages.text("menu.back"), Material.ARROW, (clicker, view) -> to.accept(clicker));
    }

    private static DialogBody text(Component text) {
        return DialogBody.plainMessage(text);
    }
}
