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
package de.datenente.cyberente.space.cargo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.datenente.cyberente.space.freight.BoxDatabase.Placing;
import de.datenente.cyberente.space.freight.BoxDatabase.Result;
import de.datenente.cyberente.space.freight.BoxDatabase.Step;
import de.datenente.cyberente.space.freight.BoxPlace;
import de.datenente.cyberente.space.freight.BoxSize;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import java.util.function.Supplier;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;

/** Whatever fails, with two players who want the same boxes: every box is an item or stands somewhere, exactly once. */
class BoxTradesTest {

    private static final int MAX_BOXES = 3;
    private static final BoxPlace PLACE = new BoxPlace("minecraft:moon", 0.5, 64, 0.5, 90);

    /** What becomes of the next question to the database. */
    private enum Fate {
        OK,
        /** Nothing has happened. */
        DOWN,
        /** It has happened, but nobody hears of it. */
        LOST,
        /** The answer comes later, or never if the server crashes before. */
        SLOW
    }

    /** Like {@code BoxDatabase}: one transaction after the other. */
    private static final class Boxes {

        /** By their id: who has packed it, null while it stands. */
        private final Map<UUID, @Nullable UUID> boxes = new HashMap<>();

        private Result place(Placing placing) {
            if (this.boxes.containsKey(placing.id())) return Result.DONE;
            if (standing().size() >= MAX_BOXES) return Result.TOO_MANY;
            this.boxes.put(placing.id(), null);
            return Result.DONE;
        }

        private Result pack(UUID box, UUID trade) {
            if (!this.boxes.containsKey(box)) return Result.GONE;
            UUID packedBy = this.boxes.get(box);
            if (packedBy != null) return packedBy.equals(trade) ? Result.DONE : Result.GONE;
            this.boxes.put(box, trade);
            return Result.DONE;
        }

        private List<UUID> standing() {
            return this.boxes.keySet().stream()
                    .filter(box -> this.boxes.get(box) == null)
                    .toList();
        }
    }

    /** In the memory of the server, or in the file of the player. */
    private record State(int items, @Nullable BoxTrade trade) {}

    private static final class TestTrader implements BoxTrader {

        private final UUID uuid = UUID.randomUUID();
        private final List<String> told = new ArrayList<>();
        private State now = new State(0, null);
        private State onDisk = this.now;
        private boolean isHere = true;

        @Override
        public UUID id() {
            return this.uuid;
        }

        @Override
        public String name() {
            return "Steve";
        }

        @Override
        public @Nullable BoxTrade trade() {
            return this.now.trade();
        }

        @Override
        public void setTrade(@Nullable BoxTrade trade) {
            this.now = new State(this.now.items(), trade);
        }

        @Override
        public void give(String group, BoxSize size) {
            this.now = new State(this.now.items() + 1, this.now.trade());
        }

        private void take() {
            this.now = new State(this.now.items() - 1, this.now.trade());
        }

        @Override
        public void save() {
            this.onDisk = this.now;
        }

        @Override
        public void tell(String key, Object... values) {
            this.told.add(key);
        }
    }

    private record Later(UUID player, Consumer<BoxTrader> work) {}

    /** The boxes, two players and what can go wrong. */
    private static final class World implements BoxTrades.Book, BoxTrades.Traders {

        private final Boxes database = new Boxes();
        private final List<TestTrader> traders = List.of(new TestTrader(), new TestTrader());
        private final List<Later> later = new ArrayList<>();
        private final List<Runnable> slow = new ArrayList<>();
        /** What the players hear with the next tick, if there are any. */
        private final List<Later> nextTick = new ArrayList<>();

        private boolean hasTicks;
        private Fate fate = Fate.OK;
        private BoxTrades trades = trades();

        private BoxTrades trades() {
            return new BoxTrades(this, this, box -> {});
        }

        private CompletableFuture<Step> answer(Supplier<Result> work) {
            if (this.fate == Fate.DOWN) return CompletableFuture.failedFuture(new IllegalStateException("down"));
            Step step = new Step(work.get(), null);
            if (this.fate == Fate.LOST) return CompletableFuture.failedFuture(new IllegalStateException("lost"));
            if (this.fate == Fate.OK) return CompletableFuture.completedFuture(step);
            CompletableFuture<Step> answer = new CompletableFuture<>();
            this.slow.add(() -> answer.complete(step));
            return answer;
        }

        @Override
        public CompletableFuture<Step> place(Placing placing) {
            return answer(() -> this.database.place(placing));
        }

        @Override
        public CompletableFuture<Step> pack(UUID box, UUID trade) {
            return answer(() -> this.database.pack(box, trade));
        }

        @Override
        public void visit(UUID player, long ticks, Consumer<BoxTrader> work) {
            TestTrader trader = trader(player);
            if (ticks > 0) this.later.add(new Later(player, work));
            else if (this.hasTicks) this.nextTick.add(new Later(player, work));
            else if (trader.isHere) work.accept(trader);
        }

        private TestTrader trader(UUID player) {
            return this.traders.stream()
                    .filter(trader -> trader.id().equals(player))
                    .findFirst()
                    .orElseThrow();
        }

        private TestTrader steve() {
            return this.traders.getFirst();
        }

        private void placeOne(TestTrader trader) {
            if (trader.trade() != null || trader.now.items() == 0) return;
            trader.take();
            this.trades.start(trader, BoxTrade.placing("", BoxSize.SMALL, PLACE));
        }

        private void packOne(TestTrader trader, UUID box) {
            if (trader.trade() == null) this.trades.start(trader, BoxTrade.packing("", box, BoxSize.SMALL));
        }

        private void answerSlow() {
            List<Runnable> answers = List.copyOf(this.slow);
            this.slow.clear();
            answers.forEach(Runnable::run);
        }

        private void tick() {
            List<Later> waiting = List.copyOf(this.nextTick);
            this.nextTick.clear();
            for (Later work : waiting) {
                TestTrader trader = trader(work.player());
                if (trader.isHere) work.work().accept(trader);
            }
        }

        private void runLater() {
            List<Later> waiting = List.copyOf(this.later);
            this.later.clear();
            waiting.forEach(work -> visit(work.player(), 0, work.work()));
        }

        /** Everything in memory is gone; the players come back with what is in their files. */
        private void crash() {
            this.slow.clear();
            this.later.clear();
            this.nextTick.clear();
            this.trades = trades();
            for (TestTrader trader : this.traders) {
                trader.now = trader.onDisk;
                trader.isHere = true;
                this.trades.goOn(trader);
            }
        }

        private void settle() {
            this.fate = Fate.OK;
            answerSlow();
            tick();
            for (TestTrader trader : this.traders) {
                trader.isHere = true;
                this.trades.goOn(trader);
            }
            tick();
            runLater();
            tick();
        }

        private int all() {
            int items =
                    this.traders.stream().mapToInt(trader -> trader.now.items()).sum();
            return items + this.database.standing().size();
        }
    }

    @Test
    void anItemBecomesABoxAndBack() {
        World world = new World();
        TestTrader steve = world.steve();
        steve.now = new State(1, null);
        world.placeOne(steve);
        assertEquals(0, steve.now.items());
        assertEquals(1, world.database.standing().size());
        world.packOne(steve, world.database.standing().getFirst());
        assertEquals(1, steve.now.items());
        assertTrue(world.database.standing().isEmpty());
        assertEquals(List.of("cargo.placed", "cargo.packed"), steve.told);
        assertEquals(steve.now, steve.onDisk);
    }

    @Test
    void theTradeIsInTheFileBeforeTheDatabaseHearsOfIt() {
        World world = new World();
        TestTrader steve = world.steve();
        steve.now = new State(1, null);
        world.fate = Fate.SLOW;
        world.placeOne(steve);
        assertNotNull(steve.onDisk.trade());
        assertEquals(0, steve.onDisk.items());
        assertThrows(
                IllegalStateException.class,
                () -> world.trades.start(steve, BoxTrade.packing("", UUID.randomUUID(), BoxSize.SMALL)));
    }

    @Test
    void aRefusedBoxComesBackAsItem() {
        World world = new World();
        TestTrader steve = world.steve();
        steve.now = new State(MAX_BOXES + 1, null);
        for (int box = 0; box <= MAX_BOXES; box++) world.placeOne(steve);
        assertEquals(1, steve.now.items());
        assertEquals("cargo.too-many", steve.told.getLast());
        assertNull(steve.trade());
    }

    /** Refused, but asked again before he has heard of it, and now there is room for the box. */
    @Test
    void onlyTheNewestAnswerCounts() {
        World world = new World();
        TestTrader steve = world.steve();
        steve.now = new State(1, null);
        List<UUID> others = List.of(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID());
        others.forEach(box -> world.database.boxes.put(box, null));
        world.hasTicks = true;
        world.placeOne(steve);
        world.database.boxes.remove(others.getFirst());
        assertTrue(world.trades.goOn(steve));
        world.tick();
        assertNull(steve.trade());
        assertEquals(0, steve.now.items());
        assertEquals(MAX_BOXES, world.database.standing().size());
    }

    @Test
    void ofTwoPlayersOnePacksIt() {
        World world = new World();
        TestTrader steve = world.steve();
        steve.now = new State(1, null);
        world.placeOne(steve);
        UUID box = world.database.standing().getFirst();
        world.fate = Fate.SLOW;
        world.traders.forEach(trader -> world.packOne(trader, box));
        world.answerSlow();
        assertEquals(1, world.all());
        assertEquals("cargo.gone", world.traders.getLast().told.getLast());
    }

    @Test
    void withoutADatabaseTheItemWaits() {
        World world = new World();
        TestTrader steve = world.steve();
        steve.now = new State(1, null);
        world.fate = Fate.DOWN;
        world.placeOne(steve);
        assertEquals(List.of("cargo.later"), steve.told);
        world.runLater();
        assertNotNull(steve.trade());
        assertEquals(1, steve.told.size(), "told once");
        world.fate = Fate.OK;
        world.runLater();
        assertNull(steve.trade());
        assertEquals(1, world.database.standing().size());
        assertFalse(world.trades.goOn(steve));
    }

    @Test
    void nothingIsLostOrDoubledWhateverHappens() {
        for (int seed = 0; seed < 2000; seed++) {
            Random random = new Random(seed);
            World world = new World();
            world.hasTicks = seed % 2 == 0;
            world.traders.forEach(trader -> {
                trader.now = new State(2, null);
                trader.save();
            });
            for (int step = 0; step < 60; step++) step(world, random);
            world.settle();
            for (TestTrader trader : world.traders) assertNull(trader.trade(), "seed " + seed);
            assertEquals(4, world.all(), "seed " + seed);
        }
    }

    private static void step(World world, Random random) {
        TestTrader trader = world.traders.get(random.nextInt(2));
        world.fate = Fate.values()[random.nextInt(Fate.values().length)];
        List<UUID> standing = world.database.standing();
        if (random.nextBoolean()) world.tick();
        switch (random.nextInt(8)) {
            case 0, 1 -> {
                if (trader.isHere) world.placeOne(trader);
            }
            case 2, 3 -> {
                if (trader.isHere && !standing.isEmpty())
                    world.packOne(trader, standing.get(random.nextInt(standing.size())));
            }
            case 4 -> world.answerSlow();
            case 5 -> world.runLater();
            case 6 -> {
                // Leaves, or comes back
                if (trader.isHere) trader.save();
                trader.isHere = !trader.isHere;
                if (trader.isHere) world.trades.goOn(trader);
            }
            default -> {
                if (random.nextInt(4) == 0) world.crash();
            }
        }
    }
}
