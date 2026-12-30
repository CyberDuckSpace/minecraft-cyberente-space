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
package de.datenente.cyberente.space.payments;

import de.datenente.cyberente.money.MoneyService;
import de.datenente.cyberente.space.payments.Payouts.Payout;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Supplier;

/**
 * Takes money for something that is written down in the database of this plugin, and pays what players have earned
 * ({@link Payouts}). What costs money is done in three steps, each of which can be repeated:
 *
 * <ol>
 *   <li>It is reserved in the database, with a key for the payment.
 *   <li>The money is taken, at most once for each key.
 *   <li>The reservation becomes final, or it is taken back because the player has too little.
 * </ol>
 *
 * If something fails in between, the reservation is still there and the server that made it goes on later. Money that is
 * taken belongs to nobody until it is paid out: it only exists as the price or wage in the reservation.
 */
public final class Cashier {

    /**
     * What a player pays.
     *
     * @param reason for the log of the money
     * @param key see {@link MoneyService#withdraw(UUID, long, String, String)}
     */
    public record Charge(UUID player, long amount, String reason, String key) {}

    /** What the three steps do with the database. */
    public interface Reservation {

        /** @return false if there is nothing to pay for (any more) */
        CompletableFuture<Boolean> reserve();

        CompletableFuture<?> finish();

        CompletableFuture<?> takeBack();
    }

    /** How it ended. */
    public enum Outcome {
        PAID,
        NOT_ENOUGH,
        /** It was not reserved, nothing is paid. */
        GONE,
        /** Nobody knows yet. It ends later, with one of the others. */
        LATER
    }

    /** @param balance of the player afterwards, 0 if nothing was asked */
    public record Receipt(Outcome outcome, long balance) {

        private static final Receipt LATER = new Receipt(Outcome.LATER, 0);
        private static final Receipt GONE = new Receipt(Outcome.GONE, 0);
    }

    private final Payouts payouts;
    private final Supplier<Optional<MoneyService>> money;

    /** Keys that are being paid. */
    private final Set<String> running = ConcurrentHashMap.newKeySet();

    private final AtomicBoolean isPayingOut = new AtomicBoolean();

    /** Something was earned while the last ones were being paid. */
    private final AtomicBoolean isMoreToPay = new AtomicBoolean();

    /** @param money empty while the money is switched off */
    public Cashier(Payouts payouts, Supplier<Optional<MoneyService>> money) {
        this.payouts = payouts;
        this.money = money;
    }

    /** Where money for players is written down, in the transaction that earns it. */
    public Payouts payouts() {
        return this.payouts;
    }

    /** Empty while the money is switched off. */
    public Optional<MoneyService> money() {
        return this.money.get();
    }

    /**
     * Does the three steps. Never fails, that is {@link Outcome#LATER}. One try at a time for each key: a refused one must not
     * take back what another one pays for.
     */
    public CompletableFuture<Receipt> charge(Charge charge, Reservation reservation) {
        MoneyService service = this.money.get().orElse(null);
        if (service == null || !this.running.add(charge.key())) return CompletableFuture.completedFuture(Receipt.LATER);
        return reservation
                .reserve()
                .thenCompose(isReserved -> isReserved
                        ? pay(service, charge, reservation)
                        : CompletableFuture.completedFuture(Receipt.GONE))
                .exceptionally(error -> Receipt.LATER)
                .whenComplete((receipt, error) -> this.running.remove(charge.key()));
    }

    private static CompletableFuture<Receipt> pay(MoneyService service, Charge charge, Reservation reservation) {
        return service.withdraw(charge.player(), charge.amount(), charge.reason(), charge.key())
                .thenCompose(booking -> {
                    Outcome outcome = booking.isDone() ? Outcome.PAID : Outcome.NOT_ENOUGH;
                    CompletableFuture<?> end = booking.isDone() ? reservation.finish() : reservation.takeBack();
                    return end.thenApply(ignored -> new Receipt(outcome, booking.balance()));
                });
    }

    /** Pays everything that is open on this server; what fails stays for the next time. From any thread. */
    public CompletableFuture<Void> payOut() {
        MoneyService service = this.money.get().orElse(null);
        this.isMoreToPay.set(true);
        if (service == null || !this.isPayingOut.compareAndSet(false, true)) {
            return CompletableFuture.completedFuture(null);
        }
        this.isMoreToPay.set(false);
        return this.payouts
                .open()
                .thenCompose(open -> payOut(service, open))
                .exceptionally(error -> null)
                .whenComplete((ignored, error) -> this.isPayingOut.set(false))
                .thenCompose(
                        ignored -> this.isMoreToPay.get() ? payOut() : CompletableFuture.<Void>completedFuture(null));
    }

    private CompletableFuture<Void> payOut(MoneyService service, List<Payout> open) {
        CompletableFuture<?>[] all = open.stream()
                .map(payout -> service.deposit(payout.player(), payout.amount(), payout.reason(), payout.key())
                        // Else the account is full
                        .thenCompose(booking -> booking.isDone()
                                ? this.payouts.paid(payout)
                                : CompletableFuture.<Void>completedFuture(null)))
                .toArray(CompletableFuture<?>[]::new);
        return CompletableFuture.allOf(all);
    }
}
