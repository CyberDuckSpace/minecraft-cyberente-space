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
import de.datenente.cyberente.space.menus.Windows;
import de.datenente.cyberente.space.storage.StationBases;
import java.time.Clock;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import org.bukkit.Material;
import org.bukkit.entity.Player;

/** What a player has on offer, and taking it back. Putting something up and changing it is in {@link SellCounter}. */
final class SellerMenu {

    private final Messages messages;
    private final Windows windows;
    private final ItemFacts facts;
    private final AuctionDatabase database;
    private final StationBases bases;
    private final SellCounter counter;
    private final AuctionConfig.Offers limits;
    private final AuctionAccess access;
    private final Clock clock;

    SellerMenu(
            Messages messages,
            Windows windows,
            AuctionDatabase database,
            StationBases bases,
            SellCounter counter,
            AuctionConfig.Offers limits,
            AuctionAccess access,
            Clock clock) {
        this.messages = messages;
        this.windows = windows;
        this.facts = new ItemFacts(messages);
        this.database = database;
        this.bases = bases;
        this.counter = counter;
        this.limits = limits;
        this.access = access;
        this.clock = clock;
    }

    // region Own offers
    void own(Player player, Consumer<Player> back) {
        this.access.visit(
                player,
                visit -> this.windows.load(player, this.database.of(player.getUniqueId()), offers -> {
                    List<MenuEntry> buttons = offers.stream()
                            .map(offer -> this.windows.button(
                                    this.messages.text(
                                            "auction.own.entry",
                                            this.facts.label(offer.items()),
                                            visit.service().text(offer.price()),
                                            hoursLeft(offer)),
                                    MenuIcon.of(offer.items().getFirst()),
                                    clicker -> showOwn(clicker, offer, back)))
                            .toList();
                    this.windows.list(
                            player,
                            this.messages.text("auction.menu.own"),
                            List.of(this.messages.text("auction.own.count", offers.size(), this.limits.maxPerPlayer())),
                            buttons,
                            back);
                }));
    }

    private void showOwn(Player player, Offer offer, Consumer<Player> back) {
        List<MenuEntry> buttons = new ArrayList<>();
        // Somebody is paying for it: then it is gone or free again in a moment
        if (!offer.isReserved()) {
            buttons.add(this.windows.button(
                    this.messages.text("auction.offer.change"),
                    Material.WRITABLE_BOOK,
                    clicker -> this.counter.change(clicker, offer, next -> own(next, back))));
        }
        buttons.add(this.windows.button(
                this.messages.text("auction.offer.take-back"),
                Material.CHEST,
                clicker -> takeBack(clicker, offer, next -> own(next, back))));
        this.windows.show(
                player,
                this.facts.name(offer.items()),
                this.facts.describe(offer.items()),
                buttons,
                clicker -> own(clicker, back));
    }

    /** At least 1. */
    private long hoursLeft(Offer offer) {
        Duration left = Duration.between(this.clock.instant(), offer.expires());
        return Math.max(1, left.toHours());
    }

    void takeBack(Player player, Offer offer, Consumer<Player> then) {
        if (!this.access.isAllowed(player)) return;
        end(player, offer, this.database.withdraw(offer.id(), player.getUniqueId()), "auction.taken-back", then);
    }

    /** By an admin. The seller gets the items. */
    void remove(Player player, Offer offer, Consumer<Player> then) {
        if (!player.hasPermission(AuctionAccess.ADMIN)) {
            this.messages.send(player, "common.no-permission");
            return;
        }
        end(player, offer, this.database.remove(offer.id()), "auction.removed", then);
    }

    private void end(
            Player player, Offer offer, CompletableFuture<Boolean> work, String success, Consumer<Player> then) {
        this.windows.load(player, work, isDone -> {
            if (isDone) {
                this.messages.send(
                        player,
                        success,
                        this.facts.label(offer.items()),
                        this.bases.find(offer.base()).name());
            } else {
                this.messages.send(player, "auction.gone");
            }
            then.accept(player);
        });
    }
    // endregion
}
