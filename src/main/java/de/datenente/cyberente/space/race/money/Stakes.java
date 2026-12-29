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
package de.datenente.cyberente.space.race.money;

import de.datenente.cyberente.space.payments.Cashier;
import de.datenente.cyberente.space.payments.Cashier.Outcome;
import de.datenente.cyberente.space.payments.Cashier.Receipt;
import de.datenente.cyberente.space.payments.Cashier.Reservation;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Takes the stakes before a race and pays them out after it. Whatever fails, every stake goes to exactly one place: into the
 * pot, or back to its player. A stake belongs to a race that this server runs, or it is given back; so after a crash,
 * when no race runs, all of them are ({@link #goOn}). From any thread.
 */
public final class Stakes {

    /** @param onPaid gets what everybody has won, once */
    private record Pending(Settlement settlement, Consumer<Map<UUID, Long>> onPaid) {}

    private final StakeBook book;
    private final Cashier cashier;

    /** Stakes of races that are not over; all others are given back. */
    private final Set<UUID> inUse = ConcurrentHashMap.newKeySet();

    /** What is in the pots, by race and player. */
    private final Map<UUID, Map<UUID, Stake>> pots = new ConcurrentHashMap<>();

    /** Races that are over but not paid out. */
    private final Map<UUID, Pending> pending = new ConcurrentHashMap<>();

    public Stakes(StakeBook book, Cashier cashier) {
        this.book = book;
        this.cashier = cashier;
    }

    // region Pay
    /**
     * Everybody pays. Never fails: whoever could not pay for any reason has another outcome than {@link Outcome#PAID} and
     * gets back what was taken after all.
     */
    public CompletableFuture<Map<UUID, Outcome>> collect(UUID race, Collection<UUID> players, long amount) {
        Map<UUID, Stake> pot = new ConcurrentHashMap<>();
        this.pots.put(race, pot);
        Map<UUID, CompletableFuture<Outcome>> payments = new HashMap<>();
        for (UUID player : players) payments.put(player, pay(Stake.of(race, player, amount), pot));
        return CompletableFuture.allOf(payments.values().toArray(CompletableFuture<?>[]::new))
                .thenApply(ignored -> {
                    Map<UUID, Outcome> outcomes = new HashMap<>();
                    payments.forEach((player, outcome) -> outcomes.put(player, outcome.join()));
                    return outcomes;
                });
    }

    private CompletableFuture<Outcome> pay(Stake stake, Map<UUID, Stake> pot) {
        // Before anybody can find it in the book
        this.inUse.add(stake.id());
        return charge(stake, () -> this.book.reserve(stake)).thenApply(receipt -> {
            if (receipt.outcome() == Outcome.PAID) {
                pot.put(stake.player(), stake);
                // Cancelled while they paid
                boolean isOver = this.pots.get(stake.race()) != pot;
                if (isOver && pot.remove(stake.player(), stake)) giveBack(stake);
            } else {
                this.inUse.remove(stake.id());
            }
            return receipt.outcome();
        });
    }

    private CompletableFuture<Receipt> charge(Stake stake, Supplier<CompletableFuture<Boolean>> reserve) {
        return this.cashier.charge(stake.charge(), new Reservation() {
            @Override
            public CompletableFuture<Boolean> reserve() {
                return reserve.get();
            }

            @Override
            public CompletableFuture<?> finish() {
                return Stakes.this.book.paid(stake);
            }

            @Override
            public CompletableFuture<?> takeBack() {
                return Stakes.this.book.refused(stake);
            }
        });
    }
    // endregion

    // region End
    /** Before the start somebody does not drive after all. */
    public CompletableFuture<Void> giveBack(UUID race, UUID player) {
        return Optional.ofNullable(this.pots.get(race))
                .map(pot -> pot.remove(player))
                .map(this::giveBack)
                .orElseGet(() -> CompletableFuture.completedFuture(null));
    }

    /** The race does not take place, or nobody has arrived. */
    public CompletableFuture<Void> giveBackAll(UUID race) {
        Map<UUID, Stake> pot = this.pots.remove(race);
        if (pot == null) return CompletableFuture.completedFuture(null);
        return CompletableFuture.allOf(pot.values().stream().map(this::giveBack).toArray(CompletableFuture<?>[]::new));
    }

    /** If it fails now, {@link #goOn} finds it. */
    private CompletableFuture<Void> giveBack(Stake stake) {
        this.inUse.remove(stake.id());
        return this.book
                .giveBack(stake)
                .thenCompose(ignored -> this.cashier.payOut())
                .exceptionally(error -> null);
    }

    /**
     * The race is over.
     *
     * @param ranking who arrived, the first one first
     * @param drivers how many started
     * @param prize what the server adds
     * @param onPaid gets what everybody has won, once; later if the database is away
     */
    public CompletableFuture<Void> settle(
            UUID race, List<UUID> ranking, int drivers, long prize, Consumer<Map<UUID, Long>> onPaid) {
        if (ranking.isEmpty()) return giveBackAll(race);
        Map<UUID, Stake> pot = this.pots.remove(race);
        List<UUID> stakes =
                pot == null ? List.of() : pot.values().stream().map(Stake::id).toList();
        if (stakes.isEmpty() && prize <= 0) return CompletableFuture.completedFuture(null);
        Pending end = new Pending(new Settlement(race, stakes, ranking, drivers, prize), onPaid);
        this.pending.put(race, end);
        return settle(end);
    }

    private CompletableFuture<Void> settle(Pending end) {
        return this.book
                .settle(end.settlement())
                .thenCompose(gains -> {
                    if (!this.pending.remove(end.settlement().race(), end)) {
                        return CompletableFuture.<Void>completedFuture(null);
                    }
                    end.settlement().stakes().forEach(this.inUse::remove);
                    end.onPaid().accept(gains);
                    return this.cashier.payOut();
                })
                .exceptionally(error -> null);
    }
    // endregion

    /** From time to time: finishes what a crash or a lost database has interrupted. */
    public CompletableFuture<Void> goOn() {
        CompletableFuture<?>[] ends =
                this.pending.values().stream().map(this::settle).toArray(CompletableFuture<?>[]::new);
        return CompletableFuture.allOf(ends)
                .thenCompose(ignored -> this.book.open())
                .thenCompose(open -> CompletableFuture.allOf(open.stream()
                        .filter(entry -> !this.inUse.contains(entry.stake().id()))
                        .map(this::resolve)
                        .toArray(CompletableFuture<?>[]::new)))
                .thenCompose(ignored -> this.cashier.payOut())
                .exceptionally(error -> null);
    }

    /** Only when the money is taken for sure it can be given back. */
    private CompletableFuture<Void> resolve(StakeBook.Open entry) {
        Stake stake = entry.stake();
        if (!entry.isPaying()) return this.book.giveBack(stake);
        return charge(stake, () -> this.book.isPaying(stake))
                .thenCompose(receipt -> receipt.outcome() == Outcome.PAID
                        ? this.book.giveBack(stake)
                        : CompletableFuture.<Void>completedFuture(null));
    }
}
