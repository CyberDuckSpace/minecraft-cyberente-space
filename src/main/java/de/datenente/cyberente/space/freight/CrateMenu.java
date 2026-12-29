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
import de.datenente.cyberente.money.MoneyService;
import de.datenente.cyberente.space.auction.AuctionAccess;
import de.datenente.cyberente.space.auction.AuctionConfig;
import de.datenente.cyberente.space.freight.FreightDatabase.Contents;
import de.datenente.cyberente.space.freight.FreightDatabase.PostResult;
import de.datenente.cyberente.space.freight.FreightDesk.Posted;
import de.datenente.cyberente.space.menus.Windows;
import de.datenente.cyberente.space.storage.StationBase;
import de.datenente.cyberente.space.storage.StationBases;
import de.datenente.cyberente.space.storage.StorageModule;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;

/**
 * What a click on a loading crate shows: its owner opens it or posts an order, the carrier loads the goods, all others see
 * the order. While the orders are switched off the owner can still open it and take back an order.
 */
final class CrateMenu {

    /** Whoever is further away cannot reach the crate (blocks). */
    private static final double REACH = 8;

    private final Messages messages;
    private final Windows windows;
    private final AuctionAccess access;
    private final FreightDatabase database;
    private final FreightTrips trips;
    private final FreightDesk desk;
    private final CrateYard yard;
    private final StationBases bases;
    private final OrderTexts texts;
    private final OrderMenu orders;
    private final StorageModule storage;
    private final AuctionConfig.Orders limits;
    private final BooleanSupplier hasStorage;

    /** @param hasStorage whether the storage is switched on: without it crates cannot be opened */
    CrateMenu(
            OrderMenu.Parts parts,
            OrderMenu orders,
            StorageModule storage,
            AuctionConfig.Orders limits,
            BooleanSupplier hasStorage) {
        this.messages = parts.messages();
        this.windows = parts.windows();
        this.access = parts.access();
        this.database = parts.crates();
        this.trips = parts.trips();
        this.desk = parts.desk();
        this.yard = parts.yard();
        this.bases = parts.bases();
        this.texts = parts.texts();
        this.orders = orders;
        this.storage = storage;
        this.limits = limits;
        this.hasStorage = hasStorage;
    }

    /** On the player's thread. */
    void open(Player player, Crate crate) {
        boolean isOwner = crate.owner().equals(player.getUniqueId());
        this.yard.register(
                player,
                crate,
                () -> this.windows.load(
                        player,
                        this.database.look(crate.id()),
                        found -> found.ifPresent(contents -> {
                            Order order = contents.order();
                            if (isOwner) showOwner(player, contents);
                            else if (order == null) this.messages.send(player, "crate.foreign", crate.ownerName());
                            else if (order.isCarriedBy(player.getUniqueId())) showCarrier(player, order);
                            else this.orders.order(player, order);
                        })));
    }

    // region Owner
    private void showOwner(Player player, Contents contents) {
        Order order = contents.order();
        List<Component> text = new ArrayList<>();
        text.add(this.messages.text("crate.menu.stacks", contents.stacks()));
        List<MenuEntry> buttons = new ArrayList<>();
        if (order == null) {
            buttons.add(this.windows.button(
                    this.messages.text("crate.menu.open"),
                    Material.BARREL,
                    clicker -> openStorage(clicker, contents.crate())));
            if (this.access.isOpen() && contents.stacks() > 0) {
                buttons.add(this.windows.button(
                        this.messages.text("crate.menu.post"),
                        Material.EMERALD,
                        clicker -> askForWage(clicker, contents)));
            }
        } else {
            text.add(this.texts.state(order).orElseGet(() -> this.messages.text("freight.state.open")));
            if (order.isOpen()) {
                buttons.add(this.windows.button(
                        this.messages.text("freight.order.cancel"),
                        Material.BARRIER,
                        clicker -> this.orders.cancel(clicker, order)));
            }
        }
        this.windows.show(player, this.messages.text("crate.item.name"), text, buttons);
    }

    private void openStorage(Player player, Crate crate) {
        if (!this.hasStorage.getAsBoolean()) {
            this.messages.send(player, "auction.disabled");
            return;
        }
        if (!isReached(player, crate)) {
            this.messages.send(player, "crate.too-far");
            return;
        }
        Location place = place(player, crate);
        if (CrateItem.read(place.getBlock()).filter(crate::isSame).isEmpty()) {
            this.messages.send(player, "crate.gone");
            return;
        }
        this.storage.openCrate(player, crate.id(), this.messages.text("crate.item.name"), place);
    }

    /** Also for a cargo box. */
    void askForWage(Player player, Contents contents) {
        this.access.visit(
                player,
                visit -> this.windows.askForMoney(
                        player,
                        this.messages.text("crate.menu.post"),
                        List.of(this.messages.text("freight.post.hint"), range(visit.service())),
                        this.messages.text("freight.post.wage"),
                        wage -> confirm(player, contents, wage)));
    }

    private Component range(MoneyService service) {
        return this.messages.text(
                "auction.sell.range", service.format(this.limits.minWage()), service.format(this.limits.maxWage()));
    }

    /** One button for each station the goods can go to. */
    private void confirm(Player player, Contents contents, long wage) {
        this.access.visit(player, visit -> {
            if (!this.limits.isWage(wage)) {
                player.sendMessage(range(visit.service()));
                return;
            }
            List<MenuEntry> buttons = this.bases.all().stream()
                    .filter(base -> !stands(contents.crate(), base))
                    .map(base -> this.windows.button(
                            this.messages.text("freight.post.confirm", base.name()),
                            Material.EMERALD,
                            clicker -> post(clicker, contents.crate(), wage, base)))
                    .toList();
            this.windows.show(
                    player,
                    this.messages.text("crate.menu.post"),
                    List.of(
                            this.messages.text("freight.post.stacks", contents.stacks()),
                            this.messages.text(
                                    "freight.order.wage", visit.service().format(wage)),
                            this.messages.text("auction.menu.balance", visit.money()),
                            this.messages.text("freight.post.where")),
                    buttons);
        });
    }

    /** Goods that are there already need nobody who brings them. */
    private boolean stands(Crate crate, StationBase base) {
        World world = crate.findWorld();
        if (world == null) return false;
        Block block = world.getBlockAt(crate.x(), crate.y(), crate.z());
        return this.bases.isInStation(block)
                && this.bases.at(block).filter(base::equals).isPresent();
    }

    private void post(Player player, Crate crate, long wage, StationBase base) {
        this.access.visit(player, visit -> {
            Posting posting = new Posting(UUID.randomUUID(), crate.id(), player.getUniqueId(), base.id(), wage);
            this.windows.load(
                    player,
                    this.desk.post(posting),
                    posted -> player.sendMessage(result(visit.service(), wage, posted)));
        });
    }

    private Component result(MoneyService service, long wage, Posted posted) {
        if (posted.result() == PostResult.EMPTY) return this.messages.text("freight.post.nothing");
        if (posted.result() == PostResult.IN_USE) return this.messages.text("freight.post.in-use");
        return switch (posted.receipt().outcome()) {
            case PAID ->
                this.messages.text(
                        "freight.posted",
                        service.format(wage),
                        service.formatShort(posted.receipt().balance()));
            case NOT_ENOUGH ->
                this.messages.text(
                        "auction.not-enough",
                        service.format(wage),
                        service.formatBoth(posted.receipt().balance()));
            case GONE -> this.messages.text("freight.gone");
            case LATER -> this.messages.text("auction.later");
        };
    }
    // endregion

    // region Carrier
    private void showCarrier(Player player, Order order) {
        this.access.visit(
                player,
                visit -> this.windows.load(player, this.database.goods(order.crate()), goods -> {
                    List<MenuEntry> buttons = List.of(
                            this.windows.button(
                                    this.messages.text("freight.order.load"),
                                    Material.CHEST_MINECART,
                                    clicker -> load(clicker, order)),
                            this.windows.button(
                                    this.messages.text("freight.order.give-up"),
                                    Material.BARRIER,
                                    clicker -> this.orders.order(clicker, order)));
                    this.windows.show(
                            player,
                            this.messages.text("freight.order.title"),
                            this.texts.describe(order, goods, visit.service()),
                            buttons);
                }));
    }

    /** Only at the crate. */
    private void load(Player player, Order order) {
        if (!this.access.isAllowed(player)) return;
        Crate crate = order.crate();
        if (isReached(player, crate)) this.trips.load(player, order, place(player, crate));
        else this.messages.send(player, "crate.too-far");
    }
    // endregion

    /** Also from an old window. On the player's thread. */
    private static boolean isReached(Player player, Crate crate) {
        return player.getWorld().getKey().asString().equals(crate.world())
                && player.getLocation().distanceSquared(place(player, crate)) <= REACH * REACH;
    }

    private static Location place(Player player, Crate crate) {
        return new Location(player.getWorld(), crate.x(), crate.y(), crate.z()).toCenterLocation();
    }
}
