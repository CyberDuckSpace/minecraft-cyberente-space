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

import de.datenente.cyberente.space.storage.CrateStorage;
import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.hibernate.Session;
import org.jspecify.annotations.Nullable;

/** Steps with one cargo box that several transactions have in common, under the key of this server or group (ADR-074). */
final class Boxes {

    private final Crates crates;
    private final Orders orders;
    private final CrateStorage storage;

    Boxes(Crates crates, Orders orders, CrateStorage storage) {
        this.crates = crates;
        this.orders = orders;
        this.storage = storage;
    }

    /** Not locked. */
    @Nullable SQLCargoBox find(Session session, String id) {
        return session.find(SQLCargoBox.class, new SQLCargoBox.Key(this.crates.scope(), id));
    }

    boolean isBox(Session session, UUID crate) {
        return find(session, crate.toString()) != null;
    }

    /** Locks crate and box until the end of the transaction, in this order. Empty for a loading crate that is a block. */
    Optional<SQLCargoBox> lock(Session session, UUID id) {
        this.crates.lock(session, id);
        return session.createSelectionQuery(
                        "FROM SQLCargoBox row WHERE row.scope = :scope AND row.id = :id", SQLCargoBox.class)
                .setParameter("scope", this.crates.scope())
                .setParameter("id", id.toString())
                .setLockMode(LockModeType.PESSIMISTIC_WRITE)
                .uniqueResultOptional();
    }

    /** The box of an order. Before the order itself is locked. */
    Optional<SQLCargoBox> lockOf(Session session, UUID order) {
        return this.orders.crateOf(session, order).flatMap(crate -> lock(session, UUID.fromString(crate)));
    }

    static void changed(SQLCargoBox box, Instant now) {
        box.setMoved(now);
        box.setVersion(box.getVersion() + 1);
    }

    /** It stands there from now on. */
    void stand(Session session, SQLCargoBox box, String server, BoxPlace place, Instant now) {
        box.setState(BoxState.STANDING);
        box.setServer(server);
        box.setPlace(place.save());
        leaveShip(box);
        changed(box, now);
        this.crates.lock(session, UUID.fromString(box.getId())).ifPresent(crate -> {
            crate.setServer(server);
            crate.setWorld(place.world());
            crate.setX(place.blockX());
            crate.setY(place.blockY());
            crate.setZ(place.blockZ());
        });
    }

    private static void leaveShip(SQLCargoBox box) {
        box.setShip(null);
        box.setBerth(null);
        box.setTarget(null);
    }

    /** A carrier takes it: where it was is remembered. */
    static void leaveHome(SQLCargoBox box) {
        if (box.getHome() == null) box.setHome(box.getPlace());
    }

    /** Its order is over and was not delivered: it can be opened again and stands where the carrier has found it. */
    void bringBack(Session session, SQLCargoBox box, SQLOrder order, Instant now) {
        this.storage.unseal(session, UUID.fromString(box.getOwner()), UUID.fromString(box.getId()));
        putBack(session, box, order, now);
    }

    /** It stands where the carrier has found it, and stays sealed. */
    void putBack(Session session, SQLCargoBox box, SQLOrder order, Instant now) {
        if (box.getHome() == null) return;
        stand(session, box, order.getServer(), BoxPlace.parse(box.getHome()), now);
        box.setHome(null);
    }

    /** It is an item now. Its content must have left it. */
    void end(Session session, SQLCargoBox box, @Nullable String packedBy, Instant now) {
        box.setState(BoxState.GONE);
        box.setPackedBy(packedBy);
        box.setHome(null);
        leaveShip(box);
        changed(box, now);
        this.storage.remove(session, UUID.fromString(box.getOwner()), UUID.fromString(box.getId()));
        this.crates.lock(session, UUID.fromString(box.getId())).ifPresent(session::remove);
    }
}
