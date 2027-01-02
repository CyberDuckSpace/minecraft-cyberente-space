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
import de.datenente.cyberente.space.freight.FreightDatabase.Contents;
import de.datenente.cyberente.space.menus.Windows;
import de.datenente.cyberente.space.npc.NpcMarker;
import de.datenente.cyberente.space.npc.PackPictures;
import de.datenente.cyberente.space.storage.StorageModule;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.Material;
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
    private final CrateYard yard;
    private final OrderTexts texts;
    private final OrderMenu orders;
    private final StorageModule storage;
    private final PostMenu posting;
    private final BooleanSupplier hasStorage;
    private final PackPictures pictures;

    /** @param hasStorage whether the storage is switched on: without it crates cannot be opened */
    CrateMenu(
            OrderMenu.Parts parts,
            OrderMenu orders,
            StorageModule storage,
            PostMenu posting,
            BooleanSupplier hasStorage,
            PackPictures pictures) {
        this.messages = parts.messages();
        this.windows = parts.windows();
        this.access = parts.access();
        this.database = parts.crates();
        this.trips = parts.trips();
        this.yard = parts.yard();
        this.texts = parts.texts();
        this.orders = orders;
        this.storage = storage;
        this.posting = posting;
        this.hasStorage = hasStorage;
        this.pictures = pictures;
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

    /** The one that floats over the crate. */
    private Component withSymbol(Player player, Component text) {
        return this.pictures.text(player, NpcMarker.CRATE.picture(Material.BARREL), text);
    }

    // region Owner
    private void showOwner(Player player, Contents contents) {
        Order order = contents.order();
        List<Component> text = new ArrayList<>();
        text.add(withSymbol(player, this.messages.text("crate.menu.meaning")));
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
                        clicker -> this.posting.open(clicker, contents)));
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
        this.storage.openCrate(player, crate.id(), withSymbol(player, this.messages.text("crate.item.name")), place);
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
