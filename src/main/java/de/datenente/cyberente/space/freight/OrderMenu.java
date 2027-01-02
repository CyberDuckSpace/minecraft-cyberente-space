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
package de.datenente.cyberente.space.freight;

import de.datenente.cyberente.menu.MenuEntry;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.auction.AuctionAccess;
import de.datenente.cyberente.space.freight.TripDatabase.Page;
import de.datenente.cyberente.space.menus.Windows;
import de.datenente.cyberente.space.storage.StationBases;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.jspecify.annotations.Nullable;

/** The windows for carriers and the overview of the own crates. What a window shows can be old, the database decides. */
final class OrderMenu {

    private final Messages messages;
    private final Windows windows;
    private final AuctionAccess access;
    private final FreightDatabase crates;
    private final TripDatabase orders;
    private final FreightTrips trips;
    private final FreightDesk desk;
    private final CrateYard yard;
    private final StationBases bases;
    private final OrderTexts texts;
    private final BoxWorld boxes;

    /** What the windows about orders and crates work with. */
    record Parts(
            Messages messages,
            Windows windows,
            AuctionAccess access,
            FreightDatabase crates,
            TripDatabase orders,
            FreightTrips trips,
            FreightDesk desk,
            CrateYard yard,
            StationBases bases,
            OrderTexts texts,
            BoxWorld boxes) {}

    OrderMenu(Parts parts) {
        this.messages = parts.messages();
        this.windows = parts.windows();
        this.access = parts.access();
        this.crates = parts.crates();
        this.orders = parts.orders();
        this.trips = parts.trips();
        this.desk = parts.desk();
        this.yard = parts.yard();
        this.bases = parts.bases();
        this.texts = parts.texts();
        this.boxes = parts.boxes();
    }

    // region List
    void open(Player player) {
        open(player, 0);
    }

    private void open(Player player, int page) {
        this.access.visit(
                player,
                visit -> this.windows.load(
                        player,
                        this.trips
                                .refresh(player.getUniqueId())
                                .thenCombine(
                                        this.orders.page(page), (own, found) -> new Listing(own.orElse(null), found)),
                        listing -> {
                            if (listing.page().orders().isEmpty() && page > 0) open(player, page - 1);
                            else show(player, listing, page, visit);
                        }));
    }

    /** @param own the order this player has accepted */
    private record Listing(@Nullable Order own, Page page) {}

    private void show(Player player, Listing listing, int page, AuctionAccess.Visit visit) {
        List<MenuEntry> buttons = new ArrayList<>();
        if (listing.own() != null) {
            add(
                    buttons,
                    this.messages.text("freight.list.own"),
                    Material.COMPASS,
                    clicker -> order(clicker, listing.own()));
        }
        add(
                buttons,
                this.messages.text(this.boxes.isOn() ? "cargo.list.own" : "freight.list.crates"),
                Material.BARREL,
                this::crates);
        for (Order order : listing.page().orders()) {
            Component label = this.messages.text(
                    "freight.list.entry-left",
                    visit.service().text(order.wage()),
                    order.stacks(),
                    this.texts.timeLeft(order),
                    this.texts.place(order.crate()));
            add(buttons, label, Material.PAPER, clicker -> order(clicker, order));
        }
        if (page > 0) {
            add(
                    buttons,
                    this.messages.text("auction.list.previous"),
                    Material.ARROW,
                    clicker -> open(clicker, page - 1));
        }
        if (listing.page().hasMore()) {
            add(buttons, this.messages.text("auction.list.next"), Material.ARROW, clicker -> open(clicker, page + 1));
        }
        boolean isEmpty = listing.page().orders().isEmpty();
        this.windows.list(
                player,
                this.messages.text("freight.list.title"),
                List.of(this.messages.text(isEmpty ? "freight.list.empty" : "freight.list.hint")),
                buttons);
    }

    private void add(List<MenuEntry> buttons, Component label, Material icon, Consumer<Player> onClick) {
        buttons.add(this.windows.button(label, icon, onClick));
    }
    // endregion

    // region One order
    /** With what this player can do about it. */
    void order(Player player, Order order) {
        this.access.visit(
                player,
                visit -> this.windows.load(player, this.crates.goods(order.crate()), goods -> {
                    List<MenuEntry> buttons = new ArrayList<>();
                    boolean isOwner = order.crate().owner().equals(player.getUniqueId());
                    if (order.isCarriedBy(player.getUniqueId())) {
                        add(
                                buttons,
                                this.messages.text("freight.order.give-up"),
                                Material.BARRIER,
                                clicker -> giveUp(clicker, order));
                    } else if (isOwner && order.isOpen()) {
                        add(
                                buttons,
                                this.messages.text("freight.order.cancel"),
                                Material.BARRIER,
                                clicker -> cancel(clicker, order));
                    } else if (order.isOpen()) {
                        add(
                                buttons,
                                this.messages.text("freight.order.accept"),
                                Material.EMERALD,
                                clicker -> accept(clicker, order));
                    }
                    if (!isOwner && player.hasPermission(AuctionAccess.ADMIN)) {
                        add(
                                buttons,
                                this.messages.text("freight.order.remove"),
                                Material.LAVA_BUCKET,
                                clicker -> remove(clicker, order));
                    }
                    this.windows.show(
                            player,
                            this.messages.text("freight.order.title"),
                            this.texts.describe(order, goods, visit.service()),
                            buttons,
                            this::open);
                }));
    }

    private void accept(Player player, Order order) {
        if (!this.access.isAllowed(player)) return;
        this.windows.load(
                player,
                this.trips.accept(order, player),
                result -> this.messages.send(
                        player,
                        switch (result) {
                            case ACCEPTED -> this.boxes.isOn() ? "cargo.order.accepted" : "freight.accepted";
                            case BUSY -> "freight.busy";
                            case GONE -> "freight.gone";
                        }));
    }

    private void giveUp(Player player, Order order) {
        tell(
                player,
                this.trips.giveUp(order, player.getUniqueId()),
                this.boxes.isOn() ? "cargo.order.handed-back" : "freight.handed-back");
    }

    /** Also from the window of the crate, while the orders are switched off. */
    void cancel(Player player, Order order) {
        if (order.crate().owner().equals(player.getUniqueId()))
            tell(player, this.desk.cancel(order), "freight.cancelled");
    }

    private void remove(Player player, Order order) {
        if (player.hasPermission(AuctionAccess.ADMIN)) tell(player, this.desk.remove(order), "freight.removed");
        else this.messages.send(player, "common.no-permission");
    }

    private void tell(Player player, CompletableFuture<Boolean> work, String success) {
        this.windows.load(player, work, isDone -> this.messages.send(player, isDone ? success : "freight.gone"));
    }
    // endregion

    // region Own crates
    private void crates(Player player) {
        if (!this.access.isAllowed(player)) return;
        if (this.boxes.isOn()) {
            this.boxes.showOwn(player);
            return;
        }
        this.windows.load(player, this.crates.of(player.getUniqueId()), crates -> {
            List<MenuEntry> buttons = new ArrayList<>();
            for (FreightDatabase.Contents contents : crates) {
                Component label = this.messages.text(
                        contents.order() == null ? "crate.list.entry" : "crate.list.entry-order",
                        this.texts.place(contents.crate()),
                        contents.stacks());
                add(buttons, label, Material.BARREL, clicker -> {
                    if (contents.order() == null) offerRescue(clicker, contents.crate());
                    else order(clicker, contents.order());
                });
            }
            this.windows.list(
                    player,
                    this.messages.text("freight.list.crates"),
                    List.of(this.messages.text(crates.isEmpty() ? "crate.list.empty" : "crate.list.hint")),
                    buttons,
                    this::open);
        });
    }

    /** For a crate that is gone, e.g. because its world was made anew. */
    private void offerRescue(Player player, Crate crate) {
        List<MenuEntry> buttons = this.bases.all().stream()
                .map(base -> this.windows.button(
                        this.messages.text("crate.rescue.button", base.name()),
                        Material.CHEST,
                        clicker -> this.yard.rescue(clicker, crate, base, this::crates)))
                .toList();
        this.windows.show(
                player,
                this.texts.place(crate),
                List.of(this.messages.text("crate.rescue.hint")),
                buttons,
                this::crates);
    }
    // endregion
}
