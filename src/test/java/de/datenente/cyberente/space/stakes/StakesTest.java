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
package de.datenente.cyberente.space.stakes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import de.datenente.cyberente.money.Booking;
import de.datenente.cyberente.money.MoneyService;
import de.datenente.cyberente.space.payments.Cashier;
import de.datenente.cyberente.space.payments.Cashier.Outcome;
import de.datenente.cyberente.space.payments.Payouts;
import de.datenente.cyberente.space.race.money.PotShares;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

/** Whatever fails: every stake is taken once, and either given back once or paid out once. */
class StakesTest {

    private static final long STAKE = 25;
    private static final long PRIZE = 16;
    private static final List<UUID> PLAYERS =
            IntStream.range(0, 4).mapToObj(id -> new UUID(0, id)).toList();

    /** What becomes of the next question to a database. */
    private enum Fate {
        OK,
        /** Nothing has happened. */
        DOWN,
        /** It has happened, but nobody hears of it. */
        LOST
    }

    private static final class Row {
        private final Stake stake;
        private StakeState state = StakeState.PAYING;

        private Row(Stake stake) {
            this.stake = stake;
        }
    }

    /** Like {@link StakeDatabase}, with the payouts. */
    private final class Book implements StakeBook {

        private final Map<UUID, Row> rows = new HashMap<>();

        /** By their key: a second one with the same key is no second payout. */
        private final Map<String, Long> payouts = new HashMap<>();

        private final Map<GameId, Long> prizes = new HashMap<>();

        private void change(Stake stake, StakeState from, StakeState to) {
            Row row = this.rows.get(stake.id());
            if (row != null && row.state == from) row.state = to;
        }

        @Override
        public CompletableFuture<Boolean> reserve(Stake stake) {
            return ask(() -> this.rows.put(stake.id(), new Row(stake)) == null);
        }

        @Override
        public CompletableFuture<Boolean> isPaying(Stake stake) {
            return ask(() -> this.rows.get(stake.id()).state == StakeState.PAYING);
        }

        @Override
        public CompletableFuture<Void> paid(Stake stake) {
            return run(() -> change(stake, StakeState.PAYING, StakeState.PAID));
        }

        @Override
        public CompletableFuture<Void> refused(Stake stake) {
            return run(() -> change(stake, StakeState.PAYING, StakeState.REFUSED));
        }

        @Override
        public CompletableFuture<Void> giveBack(Stake stake) {
            return run(() -> {
                if (this.rows.get(stake.id()).state != StakeState.PAID) return;
                change(stake, StakeState.PAID, StakeState.RETURNED);
                this.payouts.putIfAbsent(stake.backKey(), stake.amount());
            });
        }

        @Override
        public CompletableFuture<Map<UUID, Long>> settle(Settlement settlement) {
            return ask(() -> {
                long pot = 0;
                for (UUID id : settlement.stakes()) {
                    Row row = this.rows.get(id);
                    if (row.state != StakeState.PAID && row.state != StakeState.SPENT) continue;
                    row.state = StakeState.SPENT;
                    pot += row.stake.amount();
                }
                Map<UUID, Long> gains = settlement.gains(pot);
                gains.forEach((player, gain) -> this.payouts.putIfAbsent(settlement.key(player), gain));
                this.prizes.put(settlement.game(), settlement.result().prize());
                return gains;
            });
        }

        @Override
        public CompletableFuture<List<Open>> open() {
            return ask(() -> this.rows.values().stream()
                    .filter(row -> row.state == StakeState.PAYING || row.state == StakeState.PAID)
                    .map(row -> new Open(row.stake, row.state == StakeState.PAYING))
                    .toList());
        }

        private long sum(StakeState state) {
            return this.rows.values().stream()
                    .filter(row -> row.state == state)
                    .mapToLong(row -> row.stake.amount())
                    .sum();
        }
    }

    private final Book book = new Book();

    /** What was taken, by key. */
    private final Map<String, Long> taken = new HashMap<>();

    private final Map<UUID, Long> balances = new HashMap<>();
    private final List<Map<UUID, Long>> told = new ArrayList<>();
    private Supplier<Fate> fate = () -> Fate.OK;
    private Stakes stakes = server();

    private <T> CompletableFuture<T> ask(Supplier<T> work) {
        return switch (this.fate.get()) {
            case OK -> CompletableFuture.completedFuture(work.get());
            case DOWN -> CompletableFuture.failedFuture(new IllegalStateException("down"));
            case LOST -> {
                work.get();
                yield CompletableFuture.failedFuture(new IllegalStateException("lost"));
            }
        };
    }

    private CompletableFuture<Void> run(Runnable work) {
        return ask(() -> {
            work.run();
            return null;
        });
    }

    /** One that has just started: it knows nothing of the races before. */
    private Stakes server() {
        MoneyService money = mock(MoneyService.class);
        when(money.withdraw(any(), anyLong(), anyString(), anyString()))
                .thenAnswer(call -> withdraw(call.getArgument(0), call.getArgument(1), call.getArgument(3)));
        Payouts none = mock(Payouts.class, call -> CompletableFuture.completedFuture(List.of()));
        return new Stakes(this.book, new Cashier(none, () -> Optional.of(money)));
    }

    /** A second time with the same key takes nothing more. */
    private CompletableFuture<Booking> withdraw(UUID player, long amount, String key) {
        return ask(() -> {
            long balance = this.balances.getOrDefault(player, 1000L);
            boolean isDone = this.taken.containsKey(key) || balance >= amount;
            if (isDone && this.taken.putIfAbsent(key, amount) == null) this.balances.put(player, balance - amount);
            Booking booking = mock(Booking.class);
            when(booking.isDone()).thenReturn(isDone);
            return booking;
        });
    }

    /** As a race ends. */
    private static GameResult race(List<UUID> arrived, int drivers, long prize) {
        return new GameResult(arrived, PotShares.among(drivers), prize);
    }

    private long payouts() {
        return this.book.payouts.values().stream().mapToLong(Long::longValue).sum();
    }

    private long all() {
        return this.taken.values().stream().mapToLong(Long::longValue).sum();
    }

    @Test
    void theFirstThreeShareThePot() {
        GameId race = GameId.next(StakeKind.RACE);
        Map<UUID, Outcome> paid = this.stakes.collect(race, PLAYERS, STAKE).join();
        assertEquals(4, paid.values().stream().filter(Outcome.PAID::equals).count());
        this.stakes.settle(race, race(PLAYERS, 4, 10), this.told::add);
        assertEquals(List.of(Map.of(PLAYERS.get(0), 66L, PLAYERS.get(1), 33L, PLAYERS.get(2), 11L)), this.told);
        assertEquals(110, payouts());
    }

    @Test
    void whoHasTooLittleDoesNotDrive() {
        this.balances.put(PLAYERS.getFirst(), STAKE - 1);
        GameId race = GameId.next(StakeKind.RACE);
        Map<UUID, Outcome> paid = this.stakes.collect(race, PLAYERS, STAKE).join();
        assertEquals(Outcome.NOT_ENOUGH, paid.get(PLAYERS.getFirst()));
        this.stakes.settle(race, race(PLAYERS.subList(1, 3), 3, 0), this.told::add);
        assertEquals(3 * STAKE, payouts());
    }

    @Test
    void whoLeavesBeforeTheStartIsNotInThePot() {
        GameId race = GameId.next(StakeKind.RACE);
        this.stakes.collect(race, PLAYERS, STAKE).join();
        this.stakes.giveBack(race, PLAYERS.getFirst());
        this.stakes.giveBack(race, PLAYERS.getFirst());
        assertEquals(STAKE, payouts());
        this.stakes.settle(race, race(PLAYERS.subList(1, 4), 3, 0), this.told::add);
        assertEquals(4 * STAKE, payouts());
        assertEquals(3 * STAKE, this.book.sum(StakeState.SPENT));
    }

    @Test
    void ifNobodyArrivesAllGetItBack() {
        GameId race = GameId.next(StakeKind.RACE);
        this.stakes.collect(race, PLAYERS, STAKE).join();
        this.stakes.settle(race, race(List.of(), 4, PRIZE), this.told::add);
        assertEquals(4 * STAKE, this.book.sum(StakeState.RETURNED));
        assertEquals(4 * STAKE, payouts());
        assertTrue(this.told.isEmpty());
    }

    /** As when the races are switched off. */
    @Test
    void whoPaysForACancelledRaceGetsItBack() {
        GameId race = GameId.next(StakeKind.RACE);
        int[] questions = {0};
        this.fate = () -> {
            if (++questions[0] == 5) this.stakes.giveBackAll(race);
            return Fate.OK;
        };
        this.stakes.collect(race, PLAYERS, STAKE).join();
        assertEquals(4 * STAKE, this.book.sum(StakeState.RETURNED));
        assertEquals(4 * STAKE, payouts());
    }

    @Test
    void aCrashGivesEverythingBack() {
        this.stakes.collect(GameId.next(StakeKind.RACE), PLAYERS, STAKE).join();
        this.stakes.goOn();
        assertEquals(0, payouts(), "the race still runs");
        this.stakes = server();
        this.stakes.goOn();
        this.stakes.goOn();
        assertEquals(4 * STAKE, payouts());
    }

    @Test
    void theWinnersAreToldOnceEvenIfTheDatabaseIsAway() {
        GameId race = GameId.next(StakeKind.RACE);
        this.stakes.collect(race, PLAYERS, STAKE).join();
        this.fate = () -> Fate.LOST;
        this.stakes.settle(race, race(PLAYERS, 4, PRIZE), this.told::add);
        assertTrue(this.told.isEmpty());
        this.fate = () -> Fate.OK;
        this.stakes.goOn();
        this.stakes.goOn();
        assertEquals(1, this.told.size());
        assertEquals(4 * STAKE + PRIZE, payouts());
    }

    @Test
    void whateverFailsNoCoinIsLostOrMade() {
        for (int seed = 0; seed < 400; seed++) {
            Random random = new Random(seed);
            this.fate = () -> random.nextInt(4) > 0 ? Fate.OK : random.nextBoolean() ? Fate.DOWN : Fate.LOST;
            for (int race = 0; race < 6; race++) race(random);
            this.fate = () -> Fate.OK;
            this.stakes = server();
            this.stakes.goOn();
            this.stakes.goOn();
            isBalanced("seed " + seed);
        }
    }

    private void race(Random random) {
        GameId race = GameId.next(StakeKind.RACE);
        List<UUID> players = new ArrayList<>(PLAYERS.subList(0, random.nextInt(2, 5)));
        Map<UUID, Outcome> paid = this.stakes.collect(race, players, STAKE).join();
        players.removeIf(player -> paid.get(player) != Outcome.PAID);
        if (random.nextInt(4) == 0 && !players.isEmpty()) this.stakes.giveBack(race, players.removeFirst());
        if (random.nextInt(4) == 0) this.stakes.goOn();
        switch (random.nextInt(4)) {
            case 0 -> this.stakes.giveBackAll(race);
            case 1 -> this.stakes = server();
            default -> {
                Collections.shuffle(players, random);
                List<UUID> arrived = players.subList(0, random.nextInt(players.size() + 1));
                this.stakes.settle(race, race(arrived, players.size(), PRIZE), this.told::add);
            }
        }
        if (random.nextBoolean()) this.stakes.goOn();
    }

    private void isBalanced(String when) {
        assertEquals(0, this.book.sum(StakeState.PAYING) + this.book.sum(StakeState.PAID), when);
        long returned = this.book.sum(StakeState.RETURNED);
        long spent = this.book.sum(StakeState.SPENT);
        assertEquals(all(), returned + spent, when);
        long prizes =
                this.book.prizes.values().stream().mapToLong(Long::longValue).sum();
        assertEquals(returned + spent + prizes, payouts(), when);
    }

    @Test
    void winnersOfARoundShareThePotEqually() {
        GameId round = GameId.next(StakeKind.ROUND);
        this.stakes.collect(round, PLAYERS, STAKE).join();
        this.stakes.settle(round, GameResult.equal(PLAYERS.subList(0, 3)), this.told::add);
        assertEquals(List.of(Map.of(PLAYERS.get(0), 34L, PLAYERS.get(1), 33L, PLAYERS.get(2), 33L)), this.told);
        assertEquals(4 * STAKE, payouts());
    }

    @Test
    void equalSharesAreTheWholePot() {
        for (long pot = 0; pot < 60; pot++) {
            for (int winners = 1; winners <= 8; winners++) {
                List<Long> shares = PotSplit.EQUAL.split(pot, winners);
                assertEquals(winners, shares.size());
                assertEquals(pot, shares.stream().mapToLong(Long::longValue).sum());
                assertTrue(shares.getFirst() - shares.getLast() <= 1);
            }
        }
    }
}
