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
import de.datenente.cyberente.money.MoneyService;
import de.datenente.cyberente.space.auction.AuctionConfig;
import de.datenente.cyberente.space.auction.ItemFacts;
import de.datenente.cyberente.space.freight.Order.Trip;
import de.datenente.cyberente.space.storage.StationBases;
import java.time.Clock;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.kyori.adventure.text.Component;
import org.bukkit.World;
import org.bukkit.inventory.ItemStack;

/** How crates and orders are described in the windows. */
final class OrderTexts {

    /** Minutes are more useful than hours up to then. */
    private static final Duration LONG = Duration.ofHours(2);

    private final Messages messages;
    private final StationBases bases;
    private final ItemFacts facts;
    private final AuctionConfig.Orders limits;
    private final Clock clock;

    OrderTexts(Messages messages, StationBases bases, AuctionConfig.Orders limits, Clock clock) {
        this.messages = messages;
        this.bases = bases;
        this.facts = new ItemFacts(messages);
        this.limits = limits;
        this.clock = clock;
    }

    /** World and coordinates. */
    Component place(Crate crate) {
        World world = crate.findWorld();
        String name = world == null ? crate.world() : world.getName();
        return this.messages.text("crate.place", name, crate.x(), crate.y(), crate.z());
    }

    /** Everything a carrier has to know; the last line says how far it is. */
    List<Component> describe(Order order, List<ItemStack> goods, MoneyService service) {
        List<Component> text = new ArrayList<>();
        text.add(this.messages.text("freight.order.customer", order.crate().ownerName()));
        text.add(this.messages.text("freight.order.wage", service.text(order.wage())));
        text.add(this.messages.text("freight.order.from", place(order.crate())));
        text.add(this.messages.text(
                "freight.order.to", this.bases.find(order.base()).name()));
        if (order.trip() == null) text.add(this.messages.text("freight.order.time-left", timeLeft(order)));
        this.facts.contents(goods, text);
        state(order).ifPresent(text::add);
        return text;
    }

    /** For the customer. */
    Component stateForOwner(Order order) {
        return state(order).orElseGet(() -> this.messages.text("freight.state.waiting", timeLeft(order)));
    }

    /** Empty while everybody can accept it. */
    private Optional<Component> state(Order order) {
        Trip trip = order.trip();
        if (order.state() == OrderState.POSTING) return Optional.of(this.messages.text("freight.state.posting"));
        if (trip == null) return Optional.empty();
        return Optional.of(this.messages.text(
                trip.ship() == null ? "freight.state.on-the-way" : "freight.state.on-board",
                trip.carrierName(),
                timeLeft(order)));
    }

    Component hours(Duration time) {
        return this.messages.text("freight.time.hours", time.toHours());
    }

    /** Until the goods arrive by themselves; before the wage is paid all of the time. */
    Component timeLeft(Order order) {
        if (order.arrival() == null) return hours(this.limits.duration(order.hours()));
        Duration left = Duration.between(this.clock.instant(), order.arrival());
        if (left.compareTo(LONG) >= 0) return hours(left);
        return this.messages.text("freight.time.minutes", Math.max(0, left.toMinutes()));
    }
}
