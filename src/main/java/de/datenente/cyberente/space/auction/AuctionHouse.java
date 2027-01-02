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

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.payments.Cashier;
import de.datenente.cyberente.space.payments.Cashier.Outcome;
import de.datenente.cyberente.space.payments.Cashier.Receipt;
import de.datenente.cyberente.space.payments.Cashier.Reservation;
import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;
import java.util.logging.Logger;
import java.util.stream.Collectors;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

/**
 * Buying, and what goes on by itself: offers that are over go back, purchases that a crash or a lost database has
 * interrupted are finished. The latter also while the auction house is switched off, so nothing stays stuck.
 */
public final class AuctionHouse {

    private static final Duration PERIOD = Duration.ofSeconds(30);

    private final Logger logger;
    private final TaskScheduler scheduler;
    private final Messages messages;
    private final AuctionDatabase database;
    private final Cashier cashier;
    private final ItemFacts facts;

    public AuctionHouse(
            Logger logger, TaskScheduler scheduler, Messages messages, AuctionDatabase database, Cashier cashier) {
        this.logger = logger;
        this.scheduler = scheduler;
        this.messages = messages;
        this.database = database;
        this.cashier = cashier;
        this.facts = new ItemFacts(messages);
    }

    void start() {
        this.scheduler.runAsyncTimer(task -> this.goOn(), Duration.ofSeconds(1), PERIOD);
    }

    /** Once; nothing happens without a database. */
    public CompletableFuture<Void> goOn() {
        if (!this.database.isAvailable()) return CompletableFuture.completedFuture(null);
        return CompletableFuture.allOf(
                this.database.expire(),
                this.database
                        .unfinished()
                        .thenCompose(purchases -> CompletableFuture.allOf(
                                purchases.stream().map(this::resume).toArray(CompletableFuture<?>[]::new))));
    }

    /** Never fails, see {@link Cashier#charge}. */
    public CompletableFuture<Receipt> buy(Purchase purchase, Offer offer) {
        return pay(purchase, () -> this.database.reserve(purchase)).thenApply(receipt -> {
            if (receipt.outcome() == Outcome.PAID) sold(purchase, offer);
            return receipt;
        });
    }

    private CompletableFuture<Void> resume(Purchase purchase) {
        return pay(purchase, () -> this.database.isReserved(purchase)).thenAccept(receipt -> {
            if (receipt.outcome() == Outcome.PAID) tell(purchase.buyer(), "auction.bought-late");
        });
    }

    private CompletableFuture<Receipt> pay(Purchase purchase, Supplier<CompletableFuture<Boolean>> reserve) {
        return this.cashier
                .charge(purchase.charge(), new Reservation() {
                    @Override
                    public CompletableFuture<Boolean> reserve() {
                        return reserve.get();
                    }

                    @Override
                    public CompletableFuture<?> finish() {
                        return AuctionHouse.this.database.finish(purchase);
                    }

                    @Override
                    public CompletableFuture<?> takeBack() {
                        return AuctionHouse.this.database.release(purchase);
                    }
                })
                .thenApply(receipt -> {
                    if (receipt.outcome() == Outcome.PAID) this.cashier.payOut();
                    return receipt;
                });
    }

    private void sold(Purchase purchase, Offer offer) {
        String items = offer.items().stream()
                .map(item -> item.getAmount() + " " + item.getType().getKey().getKey())
                .collect(Collectors.joining(", "));
        this.logger.info(
                purchase.buyerName() + " bought " + items + " of " + offer.sellerName() + " for " + offer.price());
        this.cashier
                .money()
                .map(service -> service.text(offer.price() - offer.fee()))
                .ifPresent(income -> tell(
                        offer.seller(), "auction.sold", this.facts.label(offer.items()), purchase.buyerName(), income));
    }

    /** Only while the player is here. From any thread. */
    private void tell(UUID uuid, String key, Object... replacements) {
        this.scheduler.runGlobal(() -> {
            Player player = Bukkit.getPlayer(uuid);
            if (player != null) this.messages.send(player, key, replacements);
        });
    }
}
