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

import de.datenente.cyberente.space.stationchest.ChestResult.Answer;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import org.jspecify.annotations.Nullable;

/**
 * Brings items from players into the chest of a station and back, without losing or doubling one, also with many players on
 * several servers:
 *
 * <ol>
 *   <li>The click becomes an order on the player ({@link ChestOrder}). What is put in leaves the inventory at once. Both are
 *       written into the file of the player before anybody else hears of it.
 *   <li>The database does it in one transaction and remembers the answer ({@link ChestBook}).
 *   <li>The player gets what the answer says, and in the same moment the order is over.
 * </ol>
 *
 * Whatever comes in between (the player leaves, the database or the server fails), the order is still in the file, and
 * steps 2 and 3 are done again: at the next join, respawn or click, and every {@link #TRY_AGAIN_TICKS} while the database is
 * down. If the order is no longer in the file, the player has what it brought.
 */
final class ChestTrades {

    static final long TRY_AGAIN_TICKS = 30 * 20;

    /** The players on this server. */
    interface Traders {

        /** On the player's thread, if he is here; later at the earliest after so many ticks. */
        void visit(UUID player, long ticks, Consumer<Trader> work);

        /**
         * The last thing after a try. On the player's thread, so the next order can begin in here.
         *
         * @param result null if nobody knows whether it has happened: then the order is still open
         */
        void tried(Trader trader, ChestOrder order, @Nullable ChestResult result);
    }

    private final ChestBook book;
    private final Traders traders;
    private final BiConsumer<PageKey, ChestView> news;

    /**
     * The newest question to the database for each order. Another one can end differently as long as nothing has moved, so
     * the answers before it do not count any more.
     */
    private final Map<UUID, CompletableFuture<ChestResult>> asked = new ConcurrentHashMap<>();

    /** @param news hears what is in a page after an order, on any thread */
    ChestTrades(ChestBook book, Traders traders, BiConsumer<PageKey, ChestView> news) {
        this.book = book;
        this.traders = traders;
        this.news = news;
    }

    /** What is put in is nowhere else any more. The player has no other order. On the player's thread. */
    void trade(Trader trader, ChestOrder order) {
        if (trader.order() != null) throw new IllegalStateException("There is an order already");
        trader.setOrder(order);
        // Must be on the disk before the chest has it, or gives it away
        trader.save();
        ask(trader, order, true);
    }

    /** Goes on with an order that is still open; false if there is none. On the player's thread. */
    boolean goOn(Trader trader) {
        ChestOrder order = trader.order();
        if (order == null) return false;
        ask(trader, order, false);
        return true;
    }

    /** @param isNew whether the player has just clicked */
    private void ask(Trader trader, ChestOrder order, boolean isNew) {
        CompletableFuture<ChestResult> before = this.asked.get(order.id());
        if (before != null && !before.isDone()) return;
        UUID player = trader.id();
        CompletableFuture<ChestResult> answer = answer(player, trader.name(), order);
        this.asked.put(order.id(), answer);
        answer.whenComplete((result, error) -> {
            if (result != null && result.view() != null) this.news.accept(order.page(), result.view());
            this.traders.visit(player, 0, here -> settle(here, order.id(), answer, result, isNew));
        });
    }

    private CompletableFuture<ChestResult> answer(UUID player, String name, ChestOrder order) {
        try {
            return this.book.trade(player, name, order);
        } catch (RuntimeException ex) {
            // The database is being closed
            return CompletableFuture.failedFuture(ex);
        }
    }

    /** @param result null if nobody knows whether it has happened */
    private void settle(
            Trader trader,
            UUID id,
            CompletableFuture<ChestResult> answer,
            @Nullable ChestResult result,
            boolean isNew) {
        if (!this.asked.remove(id, answer)) return;
        ChestOrder order = trader.order();
        if (order == null || !order.id().equals(id)) return;
        if (result == null) {
            if (isNew) trader.tell("station-chest.kept");
            this.traders.visit(trader.id(), TRY_AGAIN_TICKS, this::goOn);
            this.traders.tried(trader, order, null);
            return;
        }
        trader.setOrder(null);
        trader.keep(order.group(), result.items());
        int waiting = trader.handBack();
        // Now, or a crash would bring the order back after the items are already somewhere else
        trader.save();
        tell(trader, result.answer(), waiting);
        this.traders.tried(trader, order, result);
    }

    private static void tell(Trader trader, Answer answer, int waiting) {
        switch (answer) {
            case DONE -> {}
            case FULL -> trader.tell("station-chest.full");
            case CHANGED -> trader.tell("station-chest.changed");
            case UNREADABLE -> trader.tell("station-chest.unreadable");
        }
        if (waiting > 0) trader.tell("sell.waiting", waiting);
    }
}
