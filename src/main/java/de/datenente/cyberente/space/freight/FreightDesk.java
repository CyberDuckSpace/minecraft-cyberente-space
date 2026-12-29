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

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.freight.FreightDatabase.PostResult;
import de.datenente.cyberente.space.payments.Cashier;
import de.datenente.cyberente.space.payments.Cashier.Outcome;
import de.datenente.cyberente.space.payments.Cashier.Receipt;
import de.datenente.cyberente.space.payments.Cashier.Reservation;
import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import java.util.function.Supplier;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

/**
 * Takes the wage of new orders and gives it back, and does what goes on by itself: orders whose payment was interrupted are
 * finished, those of late carriers are free again. Also while the orders are switched off, so nothing stays stuck.
 */
public final class FreightDesk {

    private static final Duration PERIOD = Duration.ofSeconds(30);

    private final TaskScheduler scheduler;
    private final Messages messages;
    private final FreightDatabase database;
    private final TripDatabase trips;
    private final Consumer<UUID> forget;
    private final Consumer<UUID> news;
    private final Cashier cashier;

    /**
     * @param forget what is kept about the order of a carrier who has none any more
     * @param news hears of every crate whose order has changed
     */
    public FreightDesk(
            TaskScheduler scheduler,
            Messages messages,
            FreightDatabase database,
            TripDatabase trips,
            Consumer<UUID> forget,
            Consumer<UUID> news,
            Cashier cashier) {
        this.scheduler = scheduler;
        this.messages = messages;
        this.database = database;
        this.trips = trips;
        this.forget = forget;
        this.news = news;
        this.cashier = cashier;
    }

    /** @param receipt of the payment, if it was {@link PostResult#POSTED} */
    public record Posted(PostResult result, Receipt receipt) {}

    void start() {
        this.scheduler.runAsyncTimer(task -> this.goOn(), Duration.ofSeconds(1), PERIOD);
    }

    /** Once; nothing happens without a database. */
    public CompletableFuture<Void> goOn() {
        if (!this.database.getHibernateConnection().isConnected()) return CompletableFuture.completedFuture(null);
        CompletableFuture<Void> postings = this.database
                .unfinished()
                .thenCompose(open ->
                        CompletableFuture.allOf(open.stream().map(this::resume).toArray(CompletableFuture<?>[]::new)));
        CompletableFuture<Void> late = this.trips
                .freeLate()
                .thenAccept(carriers -> carriers.forEach(lost -> {
                    this.forget.accept(lost.carrier());
                    tell(lost.carrier(), lost.box() == null ? "freight.too-late" : "freight.box-too-late");
                    if (lost.box() != null) this.news.accept(lost.box());
                }));
        return CompletableFuture.allOf(postings, late, this.cashier.payOut());
    }

    // region Posting
    /** Never fails: then it is decided later. */
    public CompletableFuture<Posted> post(Posting posting) {
        AtomicReference<PostResult> result = new AtomicReference<>(PostResult.POSTED);
        return pay(
                        posting,
                        () -> this.database.post(posting).thenApply(posted -> {
                            result.set(posted);
                            return posted == PostResult.POSTED;
                        }))
                .thenApply(receipt -> {
                    this.news.accept(posting.crate());
                    return new Posted(result.get(), receipt);
                });
    }

    private CompletableFuture<Void> resume(Posting posting) {
        return pay(posting, () -> this.database.isPosting(posting)).thenAccept(receipt -> {
            this.news.accept(posting.crate());
            if (receipt.outcome() == Outcome.PAID) tell(posting.owner(), "freight.posted-late");
        });
    }

    private CompletableFuture<Receipt> pay(Posting posting, Supplier<CompletableFuture<Boolean>> reserve) {
        return this.cashier.charge(posting.charge(), new Reservation() {
            @Override
            public CompletableFuture<Boolean> reserve() {
                return reserve.get();
            }

            @Override
            public CompletableFuture<?> finish() {
                return FreightDesk.this.database.finish(posting);
            }

            @Override
            public CompletableFuture<?> takeBack() {
                return FreightDesk.this.database.takeBack(posting);
            }
        });
    }
    // endregion

    // region Ending
    /** The wage goes back at once. */
    public CompletableFuture<Boolean> cancel(Order order) {
        return this.database.cancel(order.id(), order.crate().owner()).thenApply(isDone -> payIf(order, isDone));
    }

    /** By an admin. */
    public CompletableFuture<Boolean> remove(Order order) {
        return this.database.remove(order).thenApply(isDone -> {
            if (isDone && order.trip() != null) this.forget.accept(order.trip().carrier());
            return payIf(order, isDone);
        });
    }

    private boolean payIf(Order order, boolean isDone) {
        this.news.accept(order.crate().id());
        if (isDone) this.cashier.payOut();
        return isDone;
    }
    // endregion

    /** Only while the player is here. From any thread. */
    private void tell(UUID uuid, String key) {
        this.scheduler.runGlobal(() -> {
            Player player = Bukkit.getPlayer(uuid);
            if (player != null) this.messages.send(player, key);
        });
    }
}
