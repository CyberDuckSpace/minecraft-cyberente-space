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
import jakarta.persistence.LockModeType;
import java.util.Optional;
import java.util.UUID;
import org.hibernate.Session;

/** Steps with one order that several transactions have in common. */
final class Orders {

    private Orders() {}

    /** Locked until the end of the transaction. */
    static Optional<SQLOrder> lock(Session session, UUID order) {
        return session.createSelectionQuery("FROM SQLOrder row WHERE row.id = :id", SQLOrder.class)
                .setParameter("id", order.toString())
                .setLockMode(LockModeType.PESSIMISTIC_WRITE)
                .uniqueResultOptional();
    }

    /** The crate and the carrier are free for the next one. */
    static void end(SQLOrder row, OrderState state) {
        row.setState(state);
        row.setActiveCrate(null);
        row.setActiveCarrier(null);
    }

    /** Ends an order whose wage is paid; the customer gets it back. */
    static void refund(Session session, SQLOrder row) {
        Payouts.add(
                session,
                UUID.fromString(row.getOwner()),
                row.getWage(),
                "pickup order refund",
                "space:freight:refund:" + row.getId(),
                row.getServer());
        end(row, OrderState.CANCELLED);
    }

    /** Others can accept it again. */
    static void free(SQLOrder row) {
        row.setState(OrderState.OPEN);
        row.setCarrier(null);
        row.setCarrierName(null);
        row.setActiveCarrier(null);
        row.setDeadline(null);
        row.setShip(null);
    }
}
