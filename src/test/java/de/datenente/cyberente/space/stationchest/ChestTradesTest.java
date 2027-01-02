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
package de.datenente.cyberente.space.stationchest;

import static de.datenente.cyberente.space.shop.TestItems.count;
import static de.datenente.cyberente.space.shop.TestItems.item;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.datenente.cyberente.space.stationchest.ChestOrder.Kind;
import de.datenente.cyberente.space.stationchest.ChestResult.Answer;
import de.datenente.cyberente.space.stationchest.PageContents.Change;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.stream.Stream;
import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;

/** Whatever fails, on two servers with one chest: every item is in exactly one place. */
class ChestTradesTest {

    private static final PageKey PAGE = new PageKey("minecraft:moon", 1);
    private static final String DIAMOND = "diamond";
    private static final int SLOTS = 3;
    private static final int STACK = 64;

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

    /** Like {@link ChestDatabase}: one transaction after the other, for all servers. */
    private static final class Chest {

        private @Nullable ItemStack[] slots = new ItemStack[SLOTS];
        private final Map<UUID, List<ItemStack>> answers = new HashMap<>();
        private final Map<UUID, UUID> lastOrder = new HashMap<>();
        private long version;

        private ChestResult trade(UUID player, ChestOrder order) {
            List<ItemStack> known = this.answers.get(order.id());
            if (known != null) return new ChestResult(Answer.DONE, known, null);
            PageContents contents = new PageContents(this.slots.clone());
            Change change = contents.apply(order);
            if (change.moved() > 0) {
                this.slots = contents.slots();
                this.version++;
                this.answers.put(order.id(), change.items());
                UUID before = this.lastOrder.put(player, order.id());
                if (before != null) this.answers.put(before, List.of());
            }
            return new ChestResult(change.answer(), change.items(), new ChestView(this.version, this.slots.clone()));
        }

        private int diamonds() {
            return count(DIAMOND, this.slots);
        }
    }

    /** What is in the file of a player, or in the memory of the server. */
    private record State(
            List<ItemStack> inventory,
            List<ItemStack> kept,
            @Nullable ChestOrder order) {

        private int diamonds() {
            int put = this.order != null && this.order.kind() == Kind.PUT
                    ? this.order.item().getAmount()
                    : 0;
            return count(DIAMOND, this.inventory) + count(DIAMOND, this.kept) + put;
        }
    }

    private static final class TestTrader implements Trader {

        private final UUID uuid = UUID.randomUUID();
        private final List<String> told = new ArrayList<>();
        private State now = new State(List.of(), List.of(), null);
        private State onDisk = this.now;
        private boolean isFull;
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
        public @Nullable ChestOrder order() {
            return this.now.order();
        }

        @Override
        public void setOrder(@Nullable ChestOrder order) {
            this.now = new State(this.now.inventory(), this.now.kept(), order);
        }

        @Override
        public void keep(String group, List<ItemStack> items) {
            this.now = new State(this.now.inventory(), both(this.now.kept(), items), this.now.order());
        }

        @Override
        public int handBack() {
            if (this.isFull) return count(DIAMOND, this.now.kept());
            this.now = new State(both(this.now.inventory(), this.now.kept()), List.of(), this.now.order());
            return 0;
        }

        private static List<ItemStack> both(List<ItemStack> some, List<ItemStack> more) {
            return Stream.concat(some.stream(), more.stream()).toList();
        }

        @Override
        public void save() {
            this.onDisk = this.now;
        }

        @Override
        public void tell(String key, Object... values) {
            this.told.add(key);
        }

        private void has(int diamonds) {
            this.now = new State(List.of(item(DIAMOND, diamonds)), List.of(), null);
            save();
        }

        /** Takes them out of the inventory as a click does. */
        private ItemStack give(int amount) {
            int left = count(DIAMOND, this.now.inventory()) - amount;
            List<ItemStack> rest = left == 0 ? List.of() : List.of(item(DIAMOND, left));
            this.now = new State(rest, this.now.kept(), this.now.order());
            return item(DIAMOND, amount);
        }
    }

    private final class Server implements ChestTrades.Traders, ChestBook {

        private final TestTrader trader = new TestTrader();
        private final Deque<Runnable> slow = new ArrayDeque<>();
        private final List<Consumer<Trader>> later = new ArrayList<>();
        /** What the player hears with the next tick, if there are any. */
        private final Deque<Consumer<Trader>> nextTick = new ArrayDeque<>();

        /** Clicks that wait for the order before them, as in the window. */
        private final Deque<Runnable> clicks = new ArrayDeque<>();

        private final List<@Nullable Answer> tried = new ArrayList<>();

        private boolean hasTicks;
        private Fate fate = Fate.OK;
        private ChestTrades trades = new ChestTrades(this, this, ChestTradesTest.this::hear);

        @Override
        public void visit(UUID player, long ticks, Consumer<Trader> work) {
            if (ticks > 0) this.later.add(work);
            else if (this.hasTicks) this.nextTick.add(work);
            else if (this.trader.isHere) work.accept(this.trader);
        }

        @Override
        public void tried(Trader here, ChestOrder order, @Nullable ChestResult result) {
            this.tried.add(result == null ? null : result.answer());
            assertEquals(result != null, here.order() == null, "open only without an answer");
            if (result == null) this.clicks.clear();
            else assertEquals(this.trader.now, this.trader.onDisk, "what the answer brought must be on the disk");
            while (here.order() == null && !this.clicks.isEmpty())
                this.clicks.poll().run();
        }

        @Override
        public CompletableFuture<ChestResult> trade(UUID player, String name, ChestOrder order) {
            assertEquals(order, this.trader.onDisk.order(), "must be on the disk before");
            Supplier<ChestResult> work = () -> ChestTradesTest.this.chest.trade(player, order);
            return switch (this.fate) {
                case OK -> CompletableFuture.completedFuture(work.get());
                case DOWN -> CompletableFuture.failedFuture(new IllegalStateException("down"));
                case LOST -> {
                    work.get();
                    yield CompletableFuture.failedFuture(new IllegalStateException("lost"));
                }
                case SLOW -> {
                    CompletableFuture<ChestResult> answer = new CompletableFuture<>();
                    this.slow.add(() -> answer.complete(work.get()));
                    yield answer;
                }
            };
        }

        /** The player clicks on some of his diamonds. */
        private void put(int amount) {
            click(Kind.PUT, 0, this.trader.give(amount));
        }

        private void take(int slot, int amount) {
            click(Kind.TAKE, slot, item(DIAMOND, amount));
        }

        private void click(Kind kind, int slot, ItemStack item) {
            this.trades.trade(this.trader, new ChestOrder(UUID.randomUUID(), "space", PAGE, kind, slot, item));
        }

        /** One of the two, if it is still possible when it is its turn. */
        private void clickSomething(boolean isPut, int slot, int amount) {
            if (!isPut) take(slot, amount);
            else if (count(DIAMOND, this.trader.now.inventory()) >= amount) put(amount);
        }

        private void tick() {
            for (int left = this.nextTick.size(); left > 0; left--) {
                Consumer<Trader> work = this.nextTick.poll();
                if (this.trader.isHere) work.accept(this.trader);
            }
        }

        /** What was asked may still happen; nobody hears of it. */
        private void crash(boolean isAsked) {
            this.trader.isHere = false;
            while (!this.slow.isEmpty()) {
                Runnable work = this.slow.poll();
                if (isAsked) work.run();
            }
            this.later.clear();
            this.nextTick.clear();
            this.clicks.clear();
            this.trader.now = this.trader.onDisk;
            this.trades = new ChestTrades(this, this, ChestTradesTest.this::hear);
        }

        private void join() {
            this.trader.isHere = true;
            this.trades.goOn(this.trader);
            this.trader.handBack();
        }

        private int diamonds() {
            return this.trader.now.diamonds();
        }
    }

    private final Chest chest = new Chest();
    private final Server one = new Server();
    private final Server two = new Server();
    private long heard;

    private void hear(PageKey page, ChestView view) {
        assertEquals(PAGE, page);
        this.heard = Math.max(this.heard, view.version());
    }

    private int all() {
        return this.chest.diamonds() + this.one.diamonds() + this.two.diamonds();
    }

    @Test
    void oneGivesAndTheOtherTakes() {
        this.one.trader.has(20);
        this.one.put(12);
        assertEquals(8, this.one.diamonds());
        this.two.take(0, 5);
        assertEquals(5, this.two.diamonds());
        assertEquals(7, this.chest.diamonds());
        assertEquals(2, this.heard);
        assertNull(this.one.trader.onDisk.order());
        assertTrue(this.one.trader.told.isEmpty());
    }

    /** Both have seen the same stack. */
    @Test
    void whoIsSlowerGetsWhatIsLeft() {
        this.one.trader.has(10);
        this.one.put(10);
        this.one.take(0, 7);
        this.two.take(0, 10);
        assertEquals(3, this.two.diamonds());
        this.two.take(0, 10);
        assertEquals("station-chest.changed", this.two.trader.told.getLast());
        assertEquals(10, all());
    }

    @Test
    void nothingElseIsTakenThanWhatWasSeen() {
        this.chest.slots[0] = item("dirt", 5);
        this.two.take(0, 5);
        assertEquals(0, this.two.diamonds());
        assertEquals(5, count("dirt", this.chest.slots));
    }

    @Test
    void whatDoesNotFitComesBack() {
        this.chest.slots[0] = item(DIAMOND, STACK);
        this.chest.slots[1] = item("dirt", 1);
        this.chest.slots[2] = item(DIAMOND, 60);
        this.one.trader.has(10);
        this.one.put(10);
        assertEquals(6, this.one.diamonds());
        this.one.put(6);
        assertEquals(6, this.one.diamonds());
        assertEquals("station-chest.full", this.one.trader.told.getLast());
    }

    @Test
    void theNextClickBeginsWhenTheOneBeforeIsOver() {
        this.one.trader.has(10);
        this.one.fate = Fate.SLOW;
        this.one.put(4);
        this.one.clicks.add(() -> this.one.put(3));
        this.one.clicks.add(() -> this.one.take(0, 7));
        assertEquals(6, count(DIAMOND, this.one.trader.onDisk.inventory()), "waiting clicks have moved something");
        for (int left = 3; left > 0; left--) {
            assertEquals(1, this.one.slow.size());
            this.one.slow.poll().run();
        }
        assertEquals(List.of(Answer.DONE, Answer.DONE, Answer.DONE), this.one.tried);
        assertEquals(10, this.one.diamonds());
        assertEquals(0, this.chest.diamonds());
    }

    @Test
    void withoutAnAnswerNothingElseBegins() {
        this.one.trader.has(10);
        this.one.fate = Fate.SLOW;
        this.one.put(4);
        ChestOrder order = this.one.trader.order();
        this.one.clicks.add(() -> this.one.put(3));
        this.one.slow.clear();
        this.one.crash(false);
        this.one.fate = Fate.DOWN;
        this.one.join();
        assertEquals(order, this.one.trader.order());
        this.one.fate = Fate.OK;
        this.one.join();
        assertEquals(6, this.one.diamonds());
        assertEquals(4, this.chest.diamonds());
        assertEquals(Arrays.asList(null, Answer.DONE), this.one.tried);
    }

    /** It is out of the chest, but the answer is lost: the next try must not take a second one. */
    @Test
    void aLostAnswerIsAskedForAgain() {
        this.chest.slots[0] = item(DIAMOND, 30);
        this.one.fate = Fate.LOST;
        this.one.take(0, 10);
        assertEquals(20, this.chest.diamonds());
        assertEquals(0, this.one.diamonds());
        assertEquals(List.of("station-chest.kept"), this.one.trader.told);
        this.one.fate = Fate.OK;
        this.one.later.getFirst().accept(this.one.trader);
        assertEquals(20, this.chest.diamonds());
        assertEquals(10, this.one.diamonds());
    }

    @Test
    void aCrashAfterTheDatabaseHasItLosesNothing() {
        this.one.trader.has(10);
        this.one.fate = Fate.SLOW;
        this.one.put(10);
        this.one.crash(true);
        assertNotNull(this.one.trader.order());
        this.one.fate = Fate.OK;
        this.one.join();
        assertEquals(10, this.chest.diamonds());
        assertEquals(0, this.one.diamonds());
    }

    @Test
    void whileOneTryRunsThereIsNoSecondOne() {
        this.one.trader.has(10);
        this.one.fate = Fate.SLOW;
        this.one.put(4);
        assertThrows(IllegalStateException.class, () -> this.one.put(1));
        this.one.trader.has(6);
        this.one.trader.setOrder(this.one.trader.onDisk.order());
        assertEquals(1, this.one.slow.size());
    }

    /** He clicks again before he has heard that the stack was gone, and now there is one again. */
    @Test
    void onlyTheNewestAnswerCountsWhenTaking() {
        this.one.hasTicks = true;
        this.one.take(0, 10);
        this.chest.slots[0] = item(DIAMOND, 10);
        assertTrue(this.one.trades.goOn(this.one.trader));
        this.one.tick();
        assertNull(this.one.trader.order());
        assertEquals(10, all());
    }

    @Test
    void onlyTheNewestAnswerCountsWhenPutting() {
        for (int slot = 0; slot < SLOTS; slot++) this.chest.slots[slot] = item("dirt", 1);
        this.one.trader.has(10);
        this.one.hasTicks = true;
        this.one.put(10);
        this.chest.slots[0] = null;
        assertTrue(this.one.trades.goOn(this.one.trader));
        this.one.tick();
        assertNull(this.one.trader.order());
        assertEquals(10, all());
    }

    @Test
    void withoutRoomTheItemsWait() {
        this.chest.slots[0] = item(DIAMOND, 5);
        this.one.trader.isFull = true;
        this.one.take(0, 5);
        assertEquals(5, count(DIAMOND, this.one.trader.now.kept()));
        assertEquals("sell.waiting", this.one.trader.told.getLast());
    }

    /** Failures, crashes, full inventories, players who leave, on both servers in any order. */
    @Test
    void nothingIsLostOrDoubledWhateverHappens() {
        for (int seed = 0; seed < 500; seed++) {
            Random random = new Random(seed);
            this.chest.slots = new ItemStack[SLOTS];
            this.one.clicks.clear();
            this.two.clicks.clear();
            this.one.trader.has(90);
            this.two.trader.has(90);
            this.one.hasTicks = seed % 2 == 0;
            this.two.hasTicks = this.one.hasTicks;
            for (int step = 0; step < 40; step++) {
                step(random.nextBoolean() ? this.one : this.two, random);
            }
            for (Server server : List.of(this.one, this.two)) {
                server.fate = Fate.OK;
                server.trader.isFull = false;
                while (!server.slow.isEmpty()) server.slow.poll().run();
                server.tick();
                server.join();
                // Each click that still waits needs a tick
                for (int left = server.clicks.size(); left >= 0; left--) server.tick();
                assertNull(server.trader.order(), "seed " + seed);
            }
            assertEquals(180, all(), "seed " + seed);
        }
    }

    private static void step(Server server, Random random) {
        TestTrader trader = server.trader;
        trader.isFull = random.nextInt(4) == 0;
        if (random.nextBoolean()) server.tick();
        switch (random.nextInt(8)) {
            case 0 -> server.crash(random.nextBoolean());
            case 1 -> {
                if (!server.slow.isEmpty()) server.slow.poll().run();
            }
            // Leaving saves everything
            case 2 -> {
                trader.save();
                trader.isHere = false;
                server.clicks.clear();
            }
            default -> {
                server.fate = Fate.values()[random.nextInt(Fate.values().length)];
                if (!trader.isHere) server.join();
                boolean isPut = random.nextBoolean();
                int slot = random.nextInt(SLOTS);
                int amount = 1 + random.nextInt(STACK);
                if (trader.order() == null) {
                    server.clickSomething(isPut, slot, amount);
                    return;
                }
                server.clicks.add(() -> server.clickSomething(isPut, slot, amount));
                if (random.nextBoolean()) server.trades.goOn(trader);
            }
        }
    }
}
