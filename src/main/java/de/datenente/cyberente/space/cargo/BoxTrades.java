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

import de.datenente.cyberente.space.freight.BoxDatabase.Placing;
import de.datenente.cyberente.space.freight.BoxDatabase.Result;
import de.datenente.cyberente.space.freight.BoxDatabase.Step;
import de.datenente.cyberente.space.freight.CargoBox;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import org.jspecify.annotations.Nullable;

/**
 * Makes boxes of items and items of boxes, without losing or doubling one:
 *
 * <ol>
 *   <li>The trade is saved on the player ({@link BoxTrade}); an item that is placed leaves the inventory at once. Both are
 *       written into the file of the player before the database hears of it.
 *   <li>The database does it in one transaction and knows the trade afterwards: asked again, it says the same.
 *   <li>The player gets what the answer says, and in the same moment the trade is over.
 * </ol>
 *
 * Whatever comes in between, the trade is still in the file, and steps 2 and 3 are done again.
 */
final class BoxTrades {

    static final long TRY_AGAIN_TICKS = 30 * 20;

    /** The database, see {@code BoxDatabase}. */
    interface Book {

        CompletableFuture<Step> place(Placing placing);

        CompletableFuture<Step> pack(UUID box, UUID trade);
    }

    /** The players on this server. */
    interface Traders {

        /** On the player's thread, if they are here; later at the earliest after so many ticks. */
        void visit(UUID player, long ticks, Consumer<BoxTrader> work);
    }

    private final Book book;
    private final Traders traders;
    private final Consumer<CargoBox> news;

    /** The newest question to the database for each trade: another one can end differently, only its answer counts. */
    private final Map<UUID, CompletableFuture<Step>> asked = new ConcurrentHashMap<>();

    /** @param news hears how a box is after a trade, on any thread */
    BoxTrades(Book book, Traders traders, Consumer<CargoBox> news) {
        this.book = book;
        this.traders = traders;
        this.news = news;
    }

    /** The item of a new box is not in the inventory any more. The player has no other trade. On the player's thread. */
    void start(BoxTrader trader, BoxTrade trade) {
        if (trader.trade() != null) throw new IllegalStateException("There is a trade already");
        trader.setTrade(trade);
        // Must be on the disk before the database has the box, or gives it away
        trader.save();
        ask(trader, trade, true);
    }

    /** Goes on with a trade that is still open; false if there is none. On the player's thread. */
    boolean goOn(BoxTrader trader) {
        BoxTrade trade = trader.trade();
        if (trade == null) return false;
        ask(trader, trade, false);
        return true;
    }

    /** @param isNew whether the player has just clicked */
    private void ask(BoxTrader trader, BoxTrade trade, boolean isNew) {
        CompletableFuture<Step> before = this.asked.get(trade.id());
        if (before != null && !before.isDone()) return;
        UUID player = trader.id();
        CompletableFuture<Step> answer = answer(player, trader.name(), trade);
        this.asked.put(trade.id(), answer);
        answer.whenComplete((step, error) -> {
            if (step != null && step.box() != null) this.news.accept(step.box());
            this.traders.visit(
                    player, 0, here -> settle(here, trade.id(), answer, step == null ? null : step.result(), isNew));
        });
    }

    private CompletableFuture<Step> answer(UUID player, String name, BoxTrade trade) {
        try {
            return trade.isPlacing()
                    ? this.book.place(new Placing(trade.box(), player, name, trade.size(), trade.place()))
                    : this.book.pack(trade.box(), trade.id());
        } catch (RuntimeException ex) {
            // The database is being closed
            return CompletableFuture.failedFuture(ex);
        }
    }

    /** @param result null if nobody knows whether it has happened */
    private void settle(
            BoxTrader trader, UUID id, CompletableFuture<Step> answer, @Nullable Result result, boolean isNew) {
        if (!this.asked.remove(id, answer)) return;
        BoxTrade trade = trader.trade();
        if (trade == null || !trade.id().equals(id)) return;
        if (result == null) {
            if (isNew) trader.tell("cargo.later");
            this.traders.visit(trader.id(), TRY_AGAIN_TICKS, this::goOn);
            return;
        }
        trader.setTrade(null);
        boolean isDone = result == Result.DONE;
        // A new box that was refused stays an item, a packed one becomes one
        if (trade.isPlacing() != isDone) trader.give(trade.group(), trade.size());
        // Now, or a crash would bring the trade back after the item is already somewhere else
        trader.save();
        if (isDone) trader.tell(trade.isPlacing() ? "cargo.placed" : "cargo.packed");
        else trader.tell(BoxTexts.refusal(result));
    }
}
