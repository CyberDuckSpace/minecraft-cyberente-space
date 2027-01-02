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
import de.datenente.cyberente.space.menus.Windows;
import de.datenente.cyberente.space.storage.StationBase;
import de.datenente.cyberente.space.storage.StationBases;
import java.time.Clock;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/** The windows for sellers: the price, the question before it is put up, and what they have on offer. */
final class SellerMenu {

    private final Messages messages;
    private final Windows windows;
    private final ItemFacts facts;
    private final AuctionDatabase database;
    private final ConsignmentDesk desk;
    private final StationBases bases;
    private final AuctionConfig.Offers limits;
    private final AuctionAccess access;
    private final Clock clock;

    SellerMenu(
            Messages messages,
            Windows windows,
            AuctionDatabase database,
            ConsignmentDesk desk,
            StationBases bases,
            AuctionConfig.Offers limits,
            AuctionAccess access,
            Clock clock) {
        this.messages = messages;
        this.windows = windows;
        this.facts = new ItemFacts(messages);
        this.database = database;
        this.desk = desk;
        this.bases = bases;
        this.limits = limits;
        this.access = access;
        this.clock = clock;
    }

    // region Selling
    /** Asks for the price of what the player has in the hand. */
    void sell(Player player, Consumer<Player> back) {
        this.access.visit(player, visit -> {
            ItemStack item = player.getInventory().getItemInMainHand();
            if (!canSell(player, item)) return;
            List<Component> text = new ArrayList<>(this.facts.describe(item));
            text.add(range(visit.service()));
            this.windows.askForMoney(
                    player,
                    this.messages.text("auction.sell.title"),
                    text,
                    this.messages.text("auction.sell.price"),
                    price -> offer(player, price, back),
                    back);
        });
    }

    /** Asks before the item in the hand is put up. */
    void offer(Player player, long price, Consumer<Player> back) {
        this.access.visit(player, visit -> {
            ItemStack item = player.getInventory().getItemInMainHand().clone();
            if (!canSell(player, item)) return;
            if (!this.limits.isPrice(price)) {
                player.sendMessage(this.messages.shownTo(player, range(visit.service())));
                return;
            }
            this.windows.load(player, this.database.of(player.getUniqueId()), own -> {
                if (own.size() < this.limits.maxPerPlayer()) confirm(player, item, price, visit.service(), back);
                else this.messages.send(player, "auction.sell.too-many", this.limits.maxPerPlayer());
            });
        });
    }

    private boolean canSell(Player player, ItemStack item) {
        Optional<String> problem = this.desk.basesFor(player).isEmpty()
                ? Optional.of("auction.sell.not-here")
                : this.desk.problem(player, item);
        problem.ifPresent(key -> this.messages.send(player, key));
        return problem.isEmpty();
    }

    private Component range(MoneyService service) {
        return this.messages.text(
                "auction.sell.range", service.text(this.limits.minPrice()), service.text(this.limits.maxPrice()));
    }

    private void confirm(Player player, ItemStack item, long price, MoneyService service, Consumer<Player> back) {
        List<Component> text = new ArrayList<>(this.facts.describe(item));
        text.add(this.messages.text("auction.confirm.price", service.text(price)));
        long fee = this.limits.fee(price);
        if (fee > 0) {
            text.add(this.messages.text("auction.sell.fee", service.text(fee), service.text(price - fee)));
        }
        text.add(this.messages.text(
                "auction.sell.duration", this.limits.duration().toHours()));
        List<MenuEntry> buttons = this.desk.basesFor(player).stream()
                .map(base -> this.windows.button(
                        this.messages.text("auction.sell.confirm", base.name()),
                        Material.EMERALD,
                        clicker -> put(clicker, item, price, base)))
                .toList();
        this.windows.show(player, this.messages.text("auction.sell.title"), text, buttons, back);
    }

    private void put(Player player, ItemStack item, long price, StationBase base) {
        if (this.access.isAllowed(player)) this.desk.sell(player, item, price, base);
    }
    // endregion

    // region Own offers
    void own(Player player, Consumer<Player> back) {
        this.access.visit(
                player,
                visit -> this.windows.load(player, this.database.of(player.getUniqueId()), offers -> {
                    List<MenuEntry> buttons = offers.stream()
                            .map(offer -> this.windows.button(
                                    this.messages.text(
                                            "auction.own.entry",
                                            this.facts.label(offer.item()),
                                            visit.service().text(offer.price()),
                                            hoursLeft(offer)),
                                    MenuIcon.of(offer.item()),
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
        List<MenuEntry> buttons = List.of(this.windows.button(
                this.messages.text("auction.offer.take-back"),
                Material.CHEST,
                clicker -> takeBack(clicker, offer, next -> own(next, back))));
        this.windows.show(
                player,
                this.facts.name(offer.item()),
                this.facts.describe(offer.item()),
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

    /** By an admin. The seller gets the item. */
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
                        this.facts.label(offer.item()),
                        this.bases.find(offer.base()).name());
            } else {
                this.messages.send(player, "auction.gone");
            }
            then.accept(player);
        });
    }
    // endregion
}
