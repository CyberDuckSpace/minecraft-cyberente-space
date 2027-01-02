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

import de.datenente.cyberente.space.freight.CargoBox;
import de.datenente.cyberente.space.freight.Order;
import de.datenente.cyberente.space.vehicles.ship.Ship;
import de.datenente.cyberente.space.vehicles.ship.ShipCargo;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

/** What this server knows about the boxes in one ship. The database decides; until it has answered nothing is known. */
final class CargoDeck {

    private final Ship ship;
    private final UUID cargo;
    private volatile List<CargoBox> boxes = List.of();

    /** Something may have changed since the last answer. */
    private volatile boolean isStale = true;

    /** Of the newest question: older answers are ignored. */
    private final AtomicInteger question = new AtomicInteger();

    /** Boxes on their way in. */
    private final AtomicInteger loading = new AtomicInteger();

    /** Which boxes hang in the beam, and how far below the ship. Only on the region of the ship. */
    final Map<UUID, Double> caught = new HashMap<>();

    int ticks;

    CargoDeck(Ship ship) {
        this.ship = ship;
        this.cargo = ship.cargoId();
    }

    Ship ship() {
        return this.ship;
    }

    UUID cargo() {
        return this.cargo;
    }

    /** As far as somebody knows. */
    List<CargoBox> boxes() {
        return this.boxes;
    }

    boolean isKnown() {
        return !this.isStale;
    }

    int count() {
        return this.isStale || this.loading.get() > 0 ? ShipCargo.UNKNOWN : this.boxes.size();
    }

    /** Whether the goods of an order here must have arrived by themselves. Another server may have done that. */
    boolean isOutdated(Instant now) {
        return boxes().stream()
                .map(CargoBox::order)
                .filter(Objects::nonNull)
                .map(Order::arrival)
                .anyMatch(arrival -> arrival != null && arrival.isBefore(now));
    }

    boolean has(UUID box) {
        return boxes().stream().anyMatch(found -> found.id().equals(box));
    }

    // region News
    int ask() {
        return this.question.incrementAndGet();
    }

    void answer(int asked, List<CargoBox> found) {
        if (this.question.get() != asked) return;
        this.boxes = List.copyOf(found);
        this.isStale = false;
    }

    void startLoading() {
        this.loading.incrementAndGet();
    }

    /** What is in it has to be asked again. */
    void endLoading() {
        this.isStale = true;
        this.loading.decrementAndGet();
    }
    // endregion
}
