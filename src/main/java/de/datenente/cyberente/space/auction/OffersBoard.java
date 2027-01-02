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
import de.datenente.cyberente.money.MoneyService;
import de.datenente.cyberente.space.lobby.StationBoard;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;

/** The newest offers of the auction house, for the board in the trade hall. */
final class OffersBoard implements StationBoard.Content {

    private static final int MAX_OFFERS = 6;

    private final Messages messages;
    private final ItemFacts facts;
    private final AuctionDatabase database;
    private final Supplier<Optional<MoneyService>> money;

    /** As they were at the last look that has worked. */
    private volatile List<Offer> offers = List.of();

    OffersBoard(Messages messages, AuctionDatabase database, Supplier<Optional<MoneyService>> money) {
        this.messages = messages;
        this.facts = new ItemFacts(messages);
        this.database = database;
        this.money = money;
    }

    @Override
    public void refresh() {
        if (!this.database.isAvailable()) return;
        this.database
                .page(OfferQuery.ALL)
                .thenAccept(page ->
                        this.offers = page.offers().stream().limit(MAX_OFFERS).toList())
                // The next look is soon, and the database has written it down
                .exceptionally(error -> null);
    }

    @Override
    public Component text() {
        List<Offer> newest = this.offers;
        List<Component> lines = new ArrayList<>();
        lines.add(this.messages.text("auction.board.title"));
        if (newest.isEmpty()) lines.add(this.messages.text("auction.board.empty"));
        this.money
                .get()
                .ifPresent(service -> newest.forEach(offer -> lines.add(this.messages.text(
                        "auction.board.offer", this.facts.label(offer.items()), service.text(offer.price())))));
        lines.add(this.messages.text("auction.board.click"));
        return Component.join(JoinConfiguration.newlines(), lines);
    }
}
