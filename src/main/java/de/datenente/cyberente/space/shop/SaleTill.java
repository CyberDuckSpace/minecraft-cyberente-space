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

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.money.MoneyService;
import java.time.LocalDate;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.function.LongSupplier;
import java.util.function.Supplier;
import java.util.logging.Logger;

/**
 * Pays for what players sell, all or nothing. The counterpart of {@link ShopTill}:
 *
 * <ol>
 *   <li>The items move from the window into an order, which is saved on the player ({@link SaleOrder}).
 *   <li>The sale is written down in the database, unless it is over the limit of the day.
 *   <li>The money is booked, at most once for each order.
 *   <li>The order is over and the items are gone. If it was refused, the player gets them back.
 * </ol>
 *
 * Whatever comes in between (the player leaves, the database or the server fails), the order is still there with all items
 * and steps 2 to 4 are done again: at the next join or respawn, at the next click on the buyer, and every {@link
 * #TRY_AGAIN_TICKS} while the database is down.
 */
final class SaleTill {

    static final long TRY_AGAIN_TICKS = 30 * 20;

    private static final String REASON = "space sell";

    /** The players on this server. */
    interface Sellers {

        /** On the player's thread, if he is here; later at the earliest after so many ticks. */
        void visit(UUID player, long ticks, Consumer<Seller> work);
    }

    /** Hears what a player has earned on a day, on the player's thread. */
    @FunctionalInterface
    interface News {
        void earned(UUID player, LocalDate day, long earned);
    }

    private enum Result {
        PAID,
        OVER_LIMIT,
        ACCOUNT_FULL,
        /** Nobody knows. */
        LATER
    }

    /** @param balance of the player, only if it was paid */
    private record Outcome(Result result, long balance, long earned) {
        static final Outcome LATER = new Outcome(Result.LATER, 0, 0);
    }

    private final Logger logger;
    private final Messages messages;
    private final Supplier<Optional<MoneyService>> money;
    private final SalesBook book;
    private final Sellers sellers;
    private final LongSupplier limit;
    private final News news;

    /** Orders that are being paid. */
    private final Set<UUID> paying = ConcurrentHashMap.newKeySet();

    /**
     * @param money empty while the money is switched off
     * @param limit of a player for each day
     */
    SaleTill(
            Logger logger,
            Messages messages,
            Supplier<Optional<MoneyService>> money,
            SalesBook book,
            Sellers sellers,
            LongSupplier limit,
            News news) {
        this.logger = logger;
        this.messages = messages;
        this.money = money;
        this.book = book;
        this.sellers = sellers;
        this.limit = limit;
        this.news = news;
    }

    /** Whether something can be sold at the moment. */
    boolean isOpen() {
        return this.money.get().filter(MoneyService::isAvailable).isPresent() && this.book.isAvailable();
    }

    /** The items are nowhere else any more. The player has no other order. On the player's thread. */
    void sell(Seller seller, SaleOrder order) {
        if (seller.order() != null) throw new IllegalStateException("There is an order already");
        seller.setOrder(order);
        // Must be on the disk before the money comes
        seller.save();
        pay(seller, order, true);
    }

    /** Goes on with an order that is still open; false if there is none. On the player's thread. */
    boolean goOn(Seller seller) {
        SaleOrder order = seller.order();
        if (order == null) return false;
        pay(seller, order, false);
        return true;
    }

    /** @param isNew whether the player has just clicked */
    private void pay(Seller seller, SaleOrder order, boolean isNew) {
        MoneyService service = this.money.get().orElse(null);
        // One try at a time: a refused one must not give back what another one pays for
        if (service == null || !this.paying.add(order.id())) return;
        UUID player = seller.id();
        String key = order.key(player);
        this.book
                .reserve(player, order.day(), order.price(), key, this.limit.getAsLong())
                .thenCompose(entry -> entry.isAccepted()
                        ? book(service, player, order, key, entry.earned())
                        : CompletableFuture.completedFuture(new Outcome(Result.OVER_LIMIT, 0, entry.earned())))
                .exceptionally(error -> Outcome.LATER)
                .whenComplete((outcome, error) -> {
                    this.paying.remove(order.id());
                    this.sellers.visit(player, 0, here -> settle(here, service, order.id(), outcome, isNew));
                });
    }

    private CompletableFuture<Outcome> book(
            MoneyService service, UUID player, SaleOrder order, String key, long earned) {
        return service.deposit(player, order.price(), REASON, key)
                .thenCompose(booking -> booking.isDone()
                        ? CompletableFuture.completedFuture(new Outcome(Result.PAID, booking.balance(), earned))
                        : this.book.takeBack(key).thenApply(rest -> new Outcome(Result.ACCOUNT_FULL, 0, rest)));
    }

    private void settle(Seller seller, MoneyService service, UUID id, Outcome outcome, boolean isNew) {
        SaleOrder order = seller.order();
        if (order == null || !order.id().equals(id) || this.paying.contains(id)) return;
        switch (outcome.result()) {
            case LATER -> {
                if (isNew) seller.tell(this.messages.text("sell.kept"));
                this.sellers.visit(seller.id(), TRY_AGAIN_TICKS, this::goOn);
                return;
            }
            case PAID -> {
                seller.setOrder(null);
                // Now, or a crash would bring the order back; that would only cost time, the booking is there
                seller.save();
                this.logger.info(seller.id() + " sold items for " + order.price());
                seller.tell(this.messages.text(
                        "sell.sold",
                        order.items().stream()
                                .mapToInt(item -> item.getAmount())
                                .sum(),
                        service.format(order.price()),
                        service.formatShort(outcome.balance())));
            }
            case OVER_LIMIT -> giveBack(seller, order, "sell.over-limit");
            case ACCOUNT_FULL -> giveBack(seller, order, "sell.account-full");
        }
        this.news.earned(seller.id(), order.day(), outcome.earned());
    }

    private void giveBack(Seller seller, SaleOrder order, String why) {
        seller.setOrder(null);
        seller.keep(order.group(), order.items());
        int waiting = seller.handBack();
        seller.save();
        seller.tell(this.messages.text(why));
        if (waiting > 0) seller.tell(this.messages.text("sell.waiting", waiting));
    }
}
