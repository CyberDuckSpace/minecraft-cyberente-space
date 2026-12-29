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

import static de.datenente.cyberente.space.shop.TestItems.count;
import static de.datenente.cyberente.space.shop.TestItems.item;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.money.Balance;
import de.datenente.cyberente.money.Booking;
import de.datenente.cyberente.money.MoneyService;
import java.time.LocalDate;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import java.util.logging.Logger;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Whatever fails: either the money comes once and the items are gone, or the items come back once. */
class SaleTillTest {

    private static final LocalDate DAY = LocalDate.of(2026, 12, 29);
    private static final long LIMIT = 200;

    /** What the database answers, and whether it did what it was asked for. */
    private enum Answer {
        OK,
        /** Nothing has happened. */
        DOWN,
        /** It has happened, but nobody hears of it. */
        LOST
    }

    /** Of the next questions; then everything works. */
    private final Deque<Answer> answers = new ArrayDeque<>();

    private <T> CompletableFuture<T> answer(java.util.function.Supplier<T> work) {
        Answer answer = this.answers.isEmpty() ? Answer.OK : this.answers.poll();
        if (answer == Answer.DOWN) return CompletableFuture.failedFuture(new IllegalStateException("down"));
        T result = work.get();
        return answer == Answer.OK
                ? CompletableFuture.completedFuture(result)
                : CompletableFuture.failedFuture(new IllegalStateException("lost"));
    }

    private final class Book implements SalesBook {

        private final Map<String, Long> sales = new HashMap<>();
        private final Set<String> takenBack = new HashSet<>();
        private long earned;

        @Override
        public boolean isAvailable() {
            return true;
        }

        @Override
        public CompletableFuture<Long> earned(UUID player, LocalDate day) {
            return answer(() -> this.earned);
        }

        @Override
        public CompletableFuture<Entry> reserve(UUID player, LocalDate day, long price, String key, long limit) {
            return answer(() -> {
                if (this.sales.containsKey(key)) return new Entry(!this.takenBack.contains(key), this.earned);
                if (this.earned + price > limit) return new Entry(false, this.earned);
                this.sales.put(key, price);
                this.earned += price;
                return new Entry(true, this.earned);
            });
        }

        @Override
        public CompletableFuture<Long> takeBack(String key) {
            return answer(() -> {
                if (this.takenBack.add(key)) this.earned -= this.sales.get(key);
                return this.earned;
            });
        }
    }

    private static final class TestSeller implements Seller {

        private final UUID uuid = UUID.randomUUID();
        private final List<ItemStack> inventory = new ArrayList<>();
        private final List<ItemStack> kept = new ArrayList<>();
        private final List<String> told = new ArrayList<>();
        private @Nullable SaleOrder order;
        private @Nullable SaleOrder onDisk;
        private boolean isFull;

        @Override
        public UUID id() {
            return this.uuid;
        }

        @Override
        public String group() {
            return "space";
        }

        @Override
        public @Nullable SaleOrder order() {
            return this.order;
        }

        @Override
        public void setOrder(@Nullable SaleOrder order) {
            this.order = order;
        }

        @Override
        public void keep(String group, List<ItemStack> items) {
            this.kept.addAll(items);
        }

        @Override
        public int handBack() {
            if (this.isFull)
                return this.kept.stream().mapToInt(ItemStack::getAmount).sum();
            this.inventory.addAll(this.kept);
            this.kept.clear();
            return 0;
        }

        @Override
        public void save() {
            this.onDisk = this.order;
        }

        @Override
        public void tell(Component text) {
            this.told.add(((TextComponent) text).content());
        }

        /** Wherever they are. */
        int diamonds() {
            return count("diamond", this.inventory)
                    + count("diamond", this.kept)
                    + (this.order == null ? 0 : count("diamond", this.order.items()));
        }
    }

    private final Book book = new Book();
    private final TestSeller seller = new TestSeller();
    private final MoneyService money = mock();
    private final Messages messages = mock();
    private final Map<String, Long> bookings = new HashMap<>();
    private final List<Consumer<Seller>> later = new ArrayList<>();
    private boolean isAccountFull;
    private boolean isHere = true;
    private SaleTill till;

    @BeforeEach
    void prepare() {
        when(this.messages.text(anyString(), any(Object[].class)))
                .thenAnswer(call -> Component.text((String) call.getArgument(0)));
        when(this.messages.text(anyString())).thenAnswer(call -> Component.text((String) call.getArgument(0)));
        when(this.money.deposit(any(), anyLong(), any(), any()))
                .thenAnswer(call -> answer(() -> {
                    long amount = call.getArgument(1);
                    String key = call.getArgument(3);
                    if (this.bookings.containsKey(key)) return booking(Booking.Status.ALREADY_BOOKED);
                    if (this.isAccountFull) return booking(Booking.Status.ACCOUNT_FULL);
                    // Must be on the disk before the money comes
                    assertNotNull(this.seller.onDisk);
                    this.bookings.put(key, amount);
                    return booking(Booking.Status.BOOKED);
                }));
        this.till = till();
    }

    private static Booking booking(Booking.Status status) {
        return new Booking(status, new Balance(5, 1), null);
    }

    /** As after a restart. */
    private SaleTill till() {
        SaleTill.Sellers sellers = (player, ticks, work) -> {
            if (ticks > 0) this.later.add(work);
            else if (this.isHere) work.accept(this.seller);
        };
        return new SaleTill(
                mock(Logger.class),
                this.messages,
                () -> Optional.of(this.money),
                this.book,
                sellers,
                () -> LIMIT,
                (player, day, earned) -> assertEquals(DAY, day));
    }

    private long paid() {
        return this.bookings.values().stream().mapToLong(Long::longValue).sum();
    }

    private void sell(int diamonds) {
        SaleOrder order =
                new SaleOrder(UUID.randomUUID(), DAY, diamonds * 8L, "space", List.of(item("diamond", diamonds)));
        this.till.sell(this.seller, order);
    }

    @Test
    void theMoneyComesAndTheItemsAreGone() {
        sell(2);
        assertEquals(16, paid());
        assertEquals(0, this.seller.diamonds());
        assertNull(this.seller.onDisk);
        assertEquals(List.of("sell.sold"), this.seller.told);
    }

    @Test
    void overTheLimitTheItemsComeBack() {
        sell(20);
        sell(6);
        assertEquals(160, paid());
        assertEquals(6, this.seller.diamonds());
        assertEquals(160, this.book.earned);
        assertEquals("sell.over-limit", this.seller.told.getLast());
    }

    @Test
    void aFullAccountDoesNotUseUpTheDay() {
        this.isAccountFull = true;
        sell(3);
        assertEquals(0, paid());
        assertEquals(3, this.seller.diamonds());
        assertEquals(0, this.book.earned);
        assertNull(this.seller.order());
    }

    @Test
    void withoutRoomTheItemsWait() {
        this.isAccountFull = true;
        this.seller.isFull = true;
        sell(3);
        assertEquals(3, count("diamond", this.seller.kept));
        assertEquals("sell.waiting", this.seller.told.getLast());
    }

    /** The money is booked, but the answer is lost: the next try must not pay again. */
    @Test
    void aLostAnswerIsPaidOnce() {
        this.answers.addAll(List.of(Answer.OK, Answer.LOST));
        sell(2);
        assertNotNull(this.seller.order(), "the items wait");
        assertEquals(1, this.later.size());
        this.later.getFirst().accept(this.seller);
        assertEquals(16, paid());
        assertEquals(16, this.book.earned);
        assertEquals(0, this.seller.diamonds());
    }

    /** The items are given back in the database, but the server does not know. */
    @Test
    void aLostRefusalGivesTheItemsBackAndNoMoney() {
        this.isAccountFull = true;
        this.answers.addAll(List.of(Answer.OK, Answer.OK, Answer.LOST));
        sell(2);
        assertNotNull(this.seller.order());
        this.isAccountFull = false;
        assertTrue(this.till.goOn(this.seller));
        assertEquals(0, paid());
        assertEquals(2, this.seller.diamonds());
        assertNull(this.seller.order());
    }

    @Test
    void whoLeavesIsPaidOnceWhenHeComesBack() {
        this.isHere = false;
        sell(2);
        assertEquals(16, paid());
        assertNotNull(this.seller.order());
        this.isHere = true;
        this.till = till();
        this.till.goOn(this.seller);
        assertEquals(16, paid());
        assertEquals(0, this.seller.diamonds());
    }

    @Test
    void whileOneTryRunsThereIsNoSecondOne() {
        CompletableFuture<Booking> slow = new CompletableFuture<>();
        doReturn(slow).when(this.money).deposit(any(), anyLong(), any(), any());
        sell(2);
        this.till.goOn(this.seller);
        assertThrows(IllegalStateException.class, () -> sell(1));
        slow.complete(booking(Booking.Status.BOOKED));
        assertEquals(0, this.seller.diamonds());
        assertEquals(List.of("sell.sold"), this.seller.told);
    }

    /** Failures, crashes and full accounts in any order. */
    @Test
    void nothingIsLostOrDoubledWhateverHappens() {
        for (int seed = 0; seed < 300; seed++) {
            Random random = new Random(seed);
            this.bookings.clear();
            this.book.earned = 0;
            this.seller.inventory.clear();
            this.seller.kept.clear();
            this.seller.order = null;
            int sold = 0;
            for (int step = 0; step < 12; step++) {
                this.answers.clear();
                for (int i = 0; i < 3; i++) this.answers.add(Answer.values()[random.nextInt(3)]);
                this.isAccountFull = random.nextInt(4) == 0;
                this.isHere = random.nextInt(4) > 0;
                this.seller.isFull = random.nextBoolean();
                if (random.nextInt(5) == 0) this.till = till();
                if (this.seller.order() != null) {
                    this.till.goOn(this.seller);
                } else {
                    int amount = 1 + random.nextInt(9);
                    sold += amount;
                    sell(amount);
                }
            }
            this.answers.clear();
            this.isHere = true;
            this.till.goOn(this.seller);
            assertNull(this.seller.order(), "seed " + seed);
            assertEquals(sold * 8L, paid() + this.seller.diamonds() * 8L, "seed " + seed);
            assertEquals(paid(), this.book.earned, "seed " + seed);
            assertTrue(paid() <= LIMIT, "seed " + seed);
        }
    }
}
