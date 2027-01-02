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

import de.datenente.cyberente.space.storage.StoredItems;
import java.time.Clock;
import java.util.UUID;
import java.util.function.Function;
import org.hibernate.Session;
import org.jspecify.annotations.Nullable;

/** How the goods of an order get into the storage of the customer, whether somebody brings them or not. */
final class Handover {

    private final FreightRows rows;
    private final Function<BoxSize, byte[]> boxItem;
    private final Clock clock;

    /** @param boxItem a cargo box as {@link StoredItems#write} makes it: the customer gets it back empty */
    Handover(FreightRows rows, Function<BoxSize, byte[]> boxItem, Clock clock) {
        this.rows = rows;
        this.boxItem = boxItem;
        this.clock = clock;
    }

    /**
     * Part of the transaction of the caller that ends the order. A loading crate stays empty where it is, a cargo box goes
     * into the storage too.
     *
     * @param row locked
     * @param box of this order, locked; null for a loading crate
     * @return false if somebody has it open; then nothing happens
     */
    boolean bring(Session session, SQLOrder row, @Nullable SQLCargoBox box) {
        UUID owner = UUID.fromString(row.getOwner());
        boolean isMoved = this.rows
                .storage()
                .moveOut(
                        session,
                        owner,
                        UUID.fromString(row.getCrate()),
                        row.getBase(),
                        "freight:delivered:" + row.getId());
        if (!isMoved) return false;
        if (box == null) return true;
        this.rows
                .deliveries()
                .add(
                        session,
                        owner,
                        row.getBase(),
                        this.boxItem.apply(box.getSize()),
                        "freight:delivered-box:" + row.getId());
        this.rows.boxes().end(session, box, null, this.clock.instant());
        return true;
    }
}
