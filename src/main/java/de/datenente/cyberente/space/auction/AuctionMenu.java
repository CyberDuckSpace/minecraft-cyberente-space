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

import de.datenente.cyberente.menu.MenuEntry;
import de.datenente.cyberente.menu.MenuIcon;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.money.MoneyService;
import de.datenente.cyberente.space.auction.AuctionDatabase.Page;
import de.datenente.cyberente.space.menus.Windows;
import de.datenente.cyberente.space.payments.Cashier.Outcome;
import de.datenente.cyberente.space.payments.Cashier.Receipt;
import de.datenente.cyberente.space.storage.StationBase;
import de.datenente.cyberente.space.storage.StationBases;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.entity.Player;

/**
 * The windows for buyers: everything on offer, by kind or by name, one offer, and the question before it is paid. The
 * database decides whether an offer is still there; what a window shows can be old.
 */
final class AuctionMenu {

    private static final int SEARCH_LENGTH = 40;

    private final Messages messages;
    private final Windows windows;
    private final ItemFacts facts;
    private final AuctionDatabase database;
    private final AuctionHouse house;
    private final StationBases bases;
    private final SellCounter counter;
    private final SellerMenu seller;
    private final AuctionAccess access;
    private final BooleanSupplier hasOrders;
    private final Consumer<Player> orders;

    /**
     * @param hasOrders whether there are pickup orders at the moment
     * @param orders opens them
     */
    AuctionMenu(
            Messages messages,
            Windows windows,
            AuctionDatabase database,
            AuctionHouse house,
            StationBases bases,
            SellCounter counter,
            SellerMenu seller,
            AuctionAccess access,
            BooleanSupplier hasOrders,
            Consumer<Player> orders) {
        this.messages = messages;
        this.windows = windows;
        this.facts = new ItemFacts(messages);
        this.database = database;
        this.house = house;
        this.bases = bases;
        this.counter = counter;
        this.seller = seller;
        this.access = access;
        this.hasOrders = hasOrders;
        this.orders = orders;
    }

    // region Start
    /** The auction house and the pickup orders, or that of both which is switched on. */
    void open(Player player) {
        if (!this.access.isOpen()) {
            this.orders.accept(player);
            return;
        }
        this.access.visit(player, visit -> {
            List<MenuEntry> buttons = new ArrayList<>();
            add(buttons, "auction.menu.all", Material.CHEST, clicker -> browse(clicker, OfferQuery.ALL));
            add(buttons, "auction.menu.kinds", Material.BOOKSHELF, this::showKinds);
            add(buttons, "auction.menu.search", Material.SPYGLASS, this::askForText);
            add(buttons, "auction.menu.sell", Material.EMERALD, clicker -> this.counter.open(clicker, this::open));
            add(buttons, "auction.menu.own", Material.NAME_TAG, clicker -> this.seller.own(clicker, this::open));
            if (this.hasOrders.getAsBoolean()) {
                add(buttons, "auction.menu.orders", Material.BARREL, this.orders);
            }
            this.windows.show(
                    player,
                    this.messages.text("auction.menu.title"),
                    List.of(this.messages.text("auction.menu.balance", visit.money())),
                    buttons);
        });
    }

    private void add(List<MenuEntry> buttons, String label, Material icon, Consumer<Player> onClick) {
        buttons.add(this.windows.button(this.messages.text(label), icon, onClick));
    }

    private void askForText(Player player) {
        this.windows.ask(
                player,
                this.messages.text("auction.menu.search"),
                List.of(this.messages.text("auction.search.hint")),
                this.messages.text("auction.search.label"),
                SEARCH_LENGTH,
                text -> browse(player, OfferQuery.search(text)),
                this::open);
    }

    private void showKinds(Player player) {
        this.access.visit(
                player,
                visit -> this.windows.load(player, this.database.kinds(), kinds -> {
                    List<MenuEntry> buttons = kinds.stream()
                            .map(kind -> kindButton(visit.service(), kind))
                            .toList();
                    this.windows.show(
                            player,
                            this.messages.text("auction.menu.kinds"),
                            List.of(this.messages.text(kinds.isEmpty() ? "auction.list.empty" : "auction.kinds.hint")),
                            buttons,
                            this::open);
                }));
    }

    private MenuEntry kindButton(MoneyService service, OfferKind kind) {
        Material type = Objects.requireNonNullElse(Material.matchMaterial(kind.id()), Material.PAPER);
        return this.windows.button(
                this.messages.text(
                        "auction.kinds.entry",
                        Component.translatable(type.getItemTranslationKey()),
                        kind.offers(),
                        service.text(kind.price())),
                type,
                clicker -> browse(clicker, OfferQuery.ofKind(kind.id())));
    }
    // endregion

    // region List
    void browse(Player player, OfferQuery query) {
        this.access.visit(
                player,
                visit -> this.windows.load(player, this.database.page(query), page -> {
                    // Others have bought the rest in the meantime
                    if (page.offers().isEmpty() && query.page() > 0) browse(player, query.at(query.page() - 1));
                    else showPage(player, query, page, visit);
                }));
    }

    private void showPage(Player player, OfferQuery query, Page page, AuctionAccess.Visit visit) {
        List<MenuEntry> buttons = new ArrayList<>();
        for (Offer offer : page.offers()) {
            buttons.add(this.windows.button(
                    this.messages.text(
                            "auction.list.entry",
                            this.facts.label(offer.items()),
                            visit.service().text(offer.price())),
                    MenuIcon.of(offer.items().getFirst()),
                    clicker -> show(clicker, offer, query)));
        }
        if (!page.offers().isEmpty()) {
            Component sorting = this.messages.text(
                    "auction.list.sort", this.messages.text(query.sort().messageKey()));
            buttons.add(this.windows.button(
                    sorting,
                    Material.HOPPER,
                    clicker -> browse(clicker, query.by(query.sort().next()))));
        }
        if (query.page() > 0) {
            add(
                    buttons,
                    "auction.list.previous",
                    Material.ARROW,
                    clicker -> browse(clicker, query.at(query.page() - 1)));
        }
        if (page.hasMore()) {
            add(buttons, "auction.list.next", Material.ARROW, clicker -> browse(clicker, query.at(query.page() + 1)));
        }
        this.windows.list(
                player,
                this.messages.text("auction.menu.title"),
                List.of(
                        page.offers().isEmpty()
                                ? this.messages.text("auction.list.empty")
                                : this.messages.text("auction.list.page", query.page() + 1),
                        this.messages.text("auction.menu.balance", visit.money())),
                buttons,
                query.text() == null ? this::open : this::askForText);
    }
    // endregion

    // region One offer
    private void show(Player player, Offer offer, OfferQuery query) {
        this.access.visit(player, visit -> {
            List<Component> text = new ArrayList<>(this.facts.describe(offer.items()));
            text.add(
                    this.messages.text("auction.offer.price", visit.service().text(offer.price()), offer.sellerName()));
            List<MenuEntry> buttons = new ArrayList<>();
            if (offer.seller().equals(player.getUniqueId())) {
                add(
                        buttons,
                        "auction.offer.change",
                        Material.WRITABLE_BOOK,
                        clicker -> this.counter.change(clicker, offer, next -> browse(next, query)));
                add(
                        buttons,
                        "auction.offer.take-back",
                        Material.CHEST,
                        clicker -> this.seller.takeBack(clicker, offer, next -> browse(next, query)));
            } else {
                add(buttons, "auction.offer.buy", Material.EMERALD, clicker -> confirm(clicker, offer, query));
                if (player.hasPermission(AuctionAccess.ADMIN)) {
                    add(
                            buttons,
                            "auction.offer.remove",
                            Material.LAVA_BUCKET,
                            clicker -> this.seller.remove(clicker, offer, next -> browse(next, query)));
                }
            }
            this.windows.show(player, this.facts.name(offer.items()), text, buttons, clicker -> browse(clicker, query));
        });
    }

    /** One button for each station the item can go to, the one of this world first. */
    private void confirm(Player player, Offer offer, OfferQuery query) {
        this.access.visit(player, visit -> {
            String world = player.getWorld().getKey().asString();
            List<MenuEntry> buttons = this.bases.all().stream()
                    .sorted(Comparator.comparing(
                            (StationBase base) -> !base.id().equals(world)))
                    .map(base -> this.windows.button(
                            this.messages.text("auction.confirm.buy", base.name()),
                            Material.EMERALD,
                            clicker -> buy(clicker, offer, base, query)))
                    .toList();
            List<Component> text = new ArrayList<>(this.facts.lines(offer.items()));
            text.add(this.messages.text("auction.confirm.price", visit.service().text(offer.price())));
            text.add(this.messages.text("auction.menu.balance", visit.money()));
            text.add(this.messages.text(buttons.isEmpty() ? "auction.confirm.no-station" : "auction.confirm.where"));
            this.windows.show(
                    player,
                    this.messages.text("auction.confirm.title"),
                    text,
                    buttons,
                    clicker -> show(clicker, offer, query));
        });
    }

    private void buy(Player player, Offer offer, StationBase base, OfferQuery query) {
        this.access.visit(player, visit -> {
            Purchase purchase = new Purchase(
                    UUID.randomUUID(),
                    offer.id(),
                    offer.version(),
                    player.getUniqueId(),
                    player.getName(),
                    base.id(),
                    offer.price());
            this.windows.load(player, this.house.buy(purchase, offer), receipt -> {
                if (receipt.outcome() == Outcome.GONE) {
                    gone(player, offer, query);
                    return;
                }
                player.sendMessage(this.messages.shownTo(player, result(visit.service(), offer, base, receipt)));
                browse(player, query);
            });
        });
    }

    /** Somebody has it, or the seller has changed it: then the buyer sees what it is now. */
    private void gone(Player player, Offer offer, OfferQuery query) {
        this.windows.load(player, this.database.find(offer.id()), found -> {
            Offer now = found.orElse(offer);
            if (now.version() == offer.version()) {
                this.messages.send(player, "auction.gone");
                browse(player, query);
            } else {
                this.messages.send(player, "auction.changed");
                show(player, now, query);
            }
        });
    }

    private Component result(MoneyService service, Offer offer, StationBase base, Receipt receipt) {
        return switch (receipt.outcome()) {
            case PAID ->
                this.messages.text(
                        "auction.bought",
                        this.facts.label(offer.items()),
                        service.text(offer.price()),
                        base.name(),
                        service.textShort(receipt.balance()));
            case NOT_ENOUGH ->
                this.messages.text(
                        "auction.not-enough", service.text(offer.price()), service.textBoth(receipt.balance()));
            case GONE -> this.messages.text("auction.gone");
            case LATER -> this.messages.text("auction.later");
        };
    }
    // endregion
}
