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
import de.datenente.cyberente.quickmenu.MenuHandout;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.modes.SpaceMode;
import de.datenente.cyberente.space.npc.PackPictures;
import de.datenente.cyberente.space.suit.SuitMaterial;
import de.datenente.cyberente.space.suit.SuitRules;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.stream.Stream;
import net.kyori.adventure.text.Component;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * The windows of the shop: groups, the things of a group, how many of one. All on the player's thread. A window can stay
 * open for long, as lines in the chat even after a click, so every click asks again what is allowed, there and paid for.
 * If every station has its own goods, somebody who is at none only sees what there is and where.
 */
final class ShopMenu {

    private static final int PERCENT = 100;

    /**
     * What decides about the windows, asked again on each click.
     *
     * @param enabled whether the shop is open
     * @param ownGoods whether every station sells something else, and only there
     * @param isAtShop whether the player is with the shopkeeper of a station
     * @param stations tells where he is
     * @param hasPack whether he sees our own pictures
     * @param pictures of the groups
     * @param suits what the materials of the suits are worth
     */
    record Rules(
            BooleanSupplier enabled,
            BooleanSupplier ownGoods,
            Predicate<Player> isAtShop,
            ShopStations stations,
            Predicate<Player> hasPack,
            PackPictures pictures,
            SuitRules suits) {}

    private final TaskScheduler scheduler;
    private final Messages messages;
    private final Menus menus;
    private final SpaceMode mode;
    private final Supplier<List<ShopGroup>> groups;
    private final ShopItems items;
    private final ShopTill till;
    private final Rules rules;
    /** Every station gives the menu item away, to everybody and without money. */
    private final MenuHandout gift;

    ShopMenu(
            TaskScheduler scheduler,
            Messages messages,
            Menus menus,
            SpaceMode mode,
            Supplier<List<ShopGroup>> groups,
            ShopItems items,
            ShopTill till,
            Rules rules,
            MenuHandout gift) {
        this.scheduler = scheduler;
        this.messages = messages;
        this.menus = menus;
        this.mode = mode;
        this.groups = groups;
        this.items = items;
        this.till = till;
        this.rules = rules;
        this.gift = gift;
    }

    /** What the windows show at the top, and where the player is. */
    private record Visit(MoneyService service, long balance, Counter counter) {

        Component money() {
            return this.service.textBoth(this.balance);
        }
    }

    // region Opening
    /** From anywhere. */
    void open(Player player) {
        if (!this.rules.ownGoods().getAsBoolean()) open(player, Counter.ANYWHERE);
        else if (this.rules.isAtShop().test(player))
            openAt(player, this.rules.stations().at(player.getLocation()));
        else open(player, Counter.NOWHERE);
    }

    /** At a shopkeeper with the goods of this station. */
    void openAt(Player player, ShopStation station) {
        boolean ownGoods = this.rules.ownGoods().getAsBoolean();
        open(player, ownGoods ? Counter.at(player, station) : Counter.ANYWHERE);
    }

    /** What there is at a station, from anywhere. If all have the same, it is the shop as usual. */
    void lookAt(Player player, ShopStation station) {
        boolean ownGoods = this.rules.ownGoods().getAsBoolean();
        open(player, ownGoods ? Counter.lookAt(station) : Counter.ANYWHERE);
    }

    private void open(Player player, Counter counter) {
        if (!isAllowed(player)) return;
        this.till.deliver(player);
        visit(player, counter, visit -> showGroups(player, visit));
    }

    /** Only while the player may shop, with the balance of this moment. */
    private void visit(Player player, Counter counter, Consumer<Visit> next) {
        if (!isAllowed(player)) return;
        Optional<MoneyService> service = this.mode.money();
        if (service.isEmpty()) {
            this.messages.send(player, "shop.no-money");
            return;
        }
        service.get().balance(player.getUniqueId()).whenComplete((balance, error) -> {
            if (error != null) this.messages.send(player, "common.database-unavailable");
            else this.scheduler.runOn(player, () -> next.accept(new Visit(service.get(), balance, counter)), null);
        });
    }

    private boolean isAllowed(Player player) {
        if (!player.hasPermission(ShopCommand.PERMISSION)) {
            this.messages.send(player, "common.no-permission");
            return false;
        }
        if (!this.mode.hasTrade(player)) {
            this.messages.send(player, this.mode.noTradeKey(player));
            return false;
        }
        if (this.rules.enabled().getAsBoolean()) return true;
        this.messages.send(player, "shop.disabled");
        return false;
    }
    // endregion

    // region Groups
    private void showGroups(Player player, Visit visit) {
        Counter counter = visit.counter();
        Menu.Builder menu = Menu.list(this.messages.text("shop.menu.title"))
                .text(this.messages.text("shop.menu.balance", visit.money()));
        if (!counter.sells()) {
            if (counter.station() != null) {
                Component station = this.rules.stations().name(counter.station());
                menu.text(this.messages.text("shop.menu.goods-of", station));
            }
            menu.text(this.messages.text("shop.menu.only-at-nova"));
        }
        for (ShopGroup group : counter.of(this.groups.get())) {
            if (this.items.goods(group).isEmpty()) continue;
            MenuEntry button = MenuEntry.of(
                    Component.text(group.name()),
                    icon(player, group),
                    clicker -> visit(clicker, counter, now -> showGroup(clicker, Shelf.of(group), now)));
            menu.button(counter.sells() ? button : button.withHint(places(group.stations())));
        }
        if (counter.sells() && this.gift.isFor(player)) {
            ItemStack picture = this.gift.picture();
            Component label = this.messages.text("shop.menu.free", picture.effectiveName());
            menu.button(MenuEntry.of(label, icon(player, picture), clicker -> give(clicker, counter)));
        }
        this.menus.show(player, menu.build());
    }

    private void give(Player player, Counter counter) {
        if (!isAllowed(player)) return;
        if (!counter.isNear(player)) this.messages.send(player, "shop.too-far");
        else if (this.gift.isFor(player)) this.gift.give(player);
    }

    /** Its symbol or item; the first thing for sale if there is no such item or its feature is off. */
    private MenuIcon icon(Player player, ShopGroup group) {
        Optional<GroupSymbol> symbol = GroupSymbol.of(group.icon());
        if (symbol.isPresent())
            return this.rules.pictures().icon(player, symbol.get().picture());
        return Stream.concat(Stream.of(group.icon()), group.offers().stream().map(ShopOffer::item))
                .flatMap(id -> this.items.create(id).stream())
                .findFirst()
                .map(item -> icon(player, item))
                .orElseGet(() -> MenuIcon.of(Material.PAPER));
    }

    private MenuIcon icon(Player player, ItemStack item) {
        return ShopItems.icon(item, this.rules.hasPack().test(player));
    }

    private Component places(Set<ShopStation> stations) {
        return this.rules.stations().names(stations);
    }
    // endregion

    // region Group
    private void showGroup(Player player, Shelf shelf, Visit visit) {
        Counter counter = visit.counter();
        ShopGroup group = shelf.group();
        SuitMaterial material = shelf.material();
        Component title = material == null
                ? Component.text(group.name())
                : this.messages.text("shop.suit.title", group.name(), this.messages.text(material.nameKey()));
        Menu.Builder menu = Menu.list(title)
                .text(this.messages.text("shop.menu.balance", visit.money()))
                .text(this.messages.text(
                        "shop.menu.prices", visit.service().getSettings().currency()))
                .back(clicker -> visit(clicker, counter, now -> {
                    if (material == null) showGroups(clicker, now);
                    else showGroup(clicker, Shelf.of(group), now);
                }));
        if (!counter.sells()) menu.text(this.messages.text("shop.menu.where", places(group.stations())));
        if (material != null) menu.text(worth(material));
        List<Goods> all = this.items.goods(group);
        for (SuitMaterial one : shelf.materials(all)) menu.button(suits(player, shelf.of(one), one, all, counter));
        for (Goods goods : shelf.goods(all)) {
            menu.button(MenuEntry.of(
                    label(goods),
                    icon(player, goods.item()),
                    clicker -> visit(clicker, counter, now -> choose(clicker, shelf, goods.offer(), now))));
        }
        this.menus.show(player, menu.build());
    }

    /** Leads to the parts of one material. */
    private MenuEntry suits(Player player, Shelf shelf, SuitMaterial material, List<Goods> all, Counter counter) {
        List<Goods> parts = Shelf.only(all, material);
        int price = parts.stream().mapToInt(part -> part.offer().price()).sum();
        return MenuEntry.of(
                        this.messages.text("shop.menu.one", this.messages.text(material.nameKey()), price),
                        icon(player, parts.getFirst().item()),
                        clicker -> visit(clicker, counter, now -> showGroup(clicker, shelf, now)))
                .withHint(worth(material));
    }

    /** What the material is good for. Without combat suits only the room for modules is different. */
    private Component worth(SuitMaterial material) {
        SuitRules suits = this.rules.suits();
        return suits.isCombat()
                ? this.messages.text(
                        "shop.suit.combat",
                        suits.slots(material),
                        Math.round(suits.effect(material) * PERCENT),
                        suits.maxLevel(material))
                : this.messages.text("shop.suit.slots", suits.slots(material));
    }

    /** Who cannot buy here sees where it is instead. */
    private void choose(Player player, Shelf shelf, ShopOffer offer, Visit visit) {
        if (visit.counter().sells()) showGoods(player, shelf, offer, visit, null);
        else showGroup(player, shelf, visit);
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
    private void showGoods(Player player, Shelf shelf, ShopOffer offer, Visit visit, @Nullable Component result) {
        Optional<ItemStack> item = this.items.create(offer.item());
        if (item.isEmpty()) {
            this.messages.send(player, "shop.gone");
            return;
        }
        Counter counter = visit.counter();
        Menu.Builder menu = Menu.list(item.get().effectiveName())
                .back(clicker -> visit(clicker, counter, now -> showGroup(clicker, shelf, now)));
        if (result != null) menu.text(result);
        menu.text(this.messages.text("shop.menu.balance", visit.money()));
        for (int packs : offer.packs(item.get().getMaxStackSize())) {
            Component price = visit.service().text(offer.price(packs));
            int amount = offer.amount(packs);
            Component label = amount == 1
                    ? this.messages.text("shop.menu.buy-one", price)
                    : this.messages.text("shop.menu.buy", amount, price);
            menu.button(MenuEntry.of(
                    label, icon(player, item.get()), clicker -> buy(clicker, shelf, offer, packs, counter)));
        }
        this.menus.show(player, menu.build());
    }

    /** The money is counted by the till. Clicked twice it is bought and paid twice. */
    private void buy(Player player, Shelf shelf, ShopOffer offer, int packs, Counter counter) {
        if (!isAllowed(player)) return;
        // Money is worth nothing to somebody who has everything
        if (player.getGameMode() == GameMode.CREATIVE && !this.till.isFree(player)) {
            this.messages.send(player, "shop.creative");
            return;
        }
        if (!canBuy(player, shelf.group(), counter)) {
            this.messages.send(player, "shop.too-far");
            return;
        }
        // The window can be from before the prices were changed
        boolean isOffered = this.groups.get().contains(shelf.group());
        Optional<ItemStack> item = isOffered ? this.items.create(offer.item()) : Optional.empty();
        if (item.isEmpty()) {
            this.messages.send(player, "shop.gone");
            return;
        }
        this.till.buy(player, item.get(), offer.amount(packs), offer.price(packs), (buyer, result, isDelivered) -> {
            // Also in the chat, where it stays
            buyer.sendMessage(result);
            // Not for somebody who has left and come back
            if (buyer == player) visit(player, counter, now -> showGoods(player, shelf, offer, now, result));
        });
    }

    /** What is not in the shop at all any more is not in the wrong place. */
    private boolean isHere(ShopGroup group, Counter counter) {
        List<ShopGroup> all = this.groups.get();
        return !all.contains(group) || counter.of(all).contains(group);
    }

    /** The window can be from before the stations had their own goods. */
    private boolean canBuy(Player player, ShopGroup group, Counter counter) {
        boolean isKnown = counter.station() != null || !this.rules.ownGoods().getAsBoolean();
        return counter.sells() && isKnown && isHere(group, counter) && counter.isNear(player);
    }
    // endregion
}
