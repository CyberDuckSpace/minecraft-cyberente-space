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
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.hibernate.Session;

/** Steps with one order that several transactions have in common, under the key of this server or group (ADR-074). */
final class Orders {

    private final String scope;
    private final Payouts payouts;

    /**
     * @param scope from {@code DataScopes}, for {@code space}
     * @param payouts where a wage goes back, under the key of the bank
     */
    Orders(String scope, Payouts payouts) {
        this.scope = scope;
        this.payouts = payouts;
    }

    /** Locked until the end of the transaction. */
    Optional<SQLOrder> lock(Session session, UUID order) {
        return session.createSelectionQuery(
                        "FROM SQLOrder row WHERE row.scope = :scope AND row.id = :id", SQLOrder.class)
                .setParameter("scope", this.scope)
                .setParameter("id", order.toString())
                .setLockMode(LockModeType.PESSIMISTIC_WRITE)
                .uniqueResultOptional();
    }

    /** The one of a crate that is not over, not locked. */
    Optional<SQLOrder> active(Session session, UUID crate) {
        return session.createSelectionQuery(
                        "FROM SQLOrder row WHERE row.scope = :scope AND row.activeCrate = :crate", SQLOrder.class)
                .setParameter("scope", this.scope)
                .setParameter("crate", crate.toString())
                .uniqueResultOptional();
    }

    /** Only with the crate locked: then no new one can come. */
    Optional<SQLOrder> lockActive(Session session, UUID crate) {
        return session.createSelectionQuery(
                        "SELECT row.id FROM SQLOrder row WHERE row.scope = :scope AND row.activeCrate = :crate",
                        String.class)
                .setParameter("scope", this.scope)
                .setParameter("crate", crate.toString())
                .uniqueResultOptional()
                .flatMap(id -> lock(session, UUID.fromString(id)))
                .filter(row -> row.getActiveCrate() != null);
    }

    /** The crate of an order, not locked. */
    Optional<String> crateOf(Session session, UUID order) {
        return session.createSelectionQuery(
                        "SELECT row.crate FROM SQLOrder row WHERE row.scope = :scope AND row.id = :id", String.class)
                .setParameter("scope", this.scope)
                .setParameter("id", order.toString())
                .uniqueResultOptional();
    }

    /** Everybody can accept it, and its time begins. */
    static void open(SQLOrder row, Instant deadline) {
        row.setState(OrderState.OPEN);
        row.setDeadline(deadline);
    }

    /** From then on no carrier can bring the goods any more, and the customer cannot take the order back: they arrive. */
    static boolean isOver(SQLOrder row, Instant now) {
        return row.getDeadline() != null && !row.getDeadline().isAfter(now);
    }

    /** The crate and the carrier are free for the next one. */
    static void end(SQLOrder row, OrderState state) {
        row.setState(state);
        row.setActiveCrate(null);
        row.setActiveCarrier(null);
    }

    /** Ends an order whose wage is paid; the customer gets it back. */
    void refund(Session session, SQLOrder row) {
        refund(session, row, row.getWage());
        end(row, OrderState.CANCELLED);
    }

    /** Once for each order, all of the wage or a part of it. */
    void refund(Session session, SQLOrder row, long amount) {
        pay(
                session,
                UUID.fromString(row.getOwner()),
                amount,
                "pickup order refund",
                "space:freight:refund:" + row.getId(),
                row.getServer());
    }

    /** Money of an order for a player, see {@link Payouts#add}. */
    void pay(Session session, UUID player, long amount, String reason, String key, String server) {
        this.payouts.add(session, player, amount, reason, key, server);
    }

    /** Others can accept it again, in the time that is left. */
    static void free(SQLOrder row) {
        row.setState(OrderState.OPEN);
        row.setCarrier(null);
        row.setCarrierName(null);
        row.setActiveCarrier(null);
        row.setShip(null);
    }
}
