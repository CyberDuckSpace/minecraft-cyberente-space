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

import de.datenente.cyberente.space.payments.Payouts;
import de.datenente.cyberente.space.storage.CrateStorage;
import de.datenente.cyberente.space.storage.Deliveries;

/**
 * Crates, orders and cargo boxes under the key of {@code space} of this server or group (ADR-074), with their content in
 * the storage and the wages under the key of the bank. For the transactions of {@link FreightDatabase},
 * {@link TripDatabase}, {@link ArrivalDatabase} and {@link BoxDatabase}.
 */
public final class FreightRows {

    private final Crates crates;
    private final Orders orders;
    private final Boxes boxes;
    private final CrateStorage storage;
    private final Deliveries deliveries;

    /**
     * @param storage of the same key
     * @param deliveries of the same key
     */
    public FreightRows(String scope, CrateStorage storage, Deliveries deliveries, Payouts payouts) {
        this.crates = new Crates(scope);
        this.orders = new Orders(scope, payouts);
        this.boxes = new Boxes(this.crates, this.orders, storage);
        this.storage = storage;
        this.deliveries = deliveries;
    }

    Crates crates() {
        return this.crates;
    }

    Orders orders() {
        return this.orders;
    }

    Boxes boxes() {
        return this.boxes;
    }

    CrateStorage storage() {
        return this.storage;
    }

    Deliveries deliveries() {
        return this.deliveries;
    }

    String scope() {
        return this.crates.scope();
    }
}
