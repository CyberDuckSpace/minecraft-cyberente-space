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

import de.datenente.cyberente.hibernate.PluginDatabase;
import de.datenente.cyberente.space.auction.AuctionConfig;
import de.datenente.cyberente.space.storage.CrateStorage;
import de.datenente.cyberente.space.storage.CrateStorage.Sealing;
import de.datenente.cyberente.utils.hibernate.HibernateConnection;
import de.datenente.cyberente.utils.hibernate.HibernateDatabase;
import java.time.Clock;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import org.bukkit.inventory.ItemStack;
import org.hibernate.Session;
import org.jspecify.annotations.Nullable;

/**
 * The loading crates of this server and what their owners do with them; {@link TripDatabase} has the part of the carriers.
 * Every step is one transaction that locks the crate first, then its order, then what is in it, the first two by
 * their id: another order or index could lead to deadlocks.
 */
public final class FreightDatabase implements HibernateDatabase {

    private final PluginDatabase database;
    private final String server;
    private final Crates crates;
    private final Orders orders;
    private final Boxes boxes;
    private final CrateStorage storage;
    private final AuctionConfig.Orders limits;
    private final Clock clock;

    /** @param server the id of this server in the database */
    public FreightDatabase(
            PluginDatabase database, String server, FreightRows rows, AuctionConfig.Orders limits, Clock clock) {
        this.database = database;
        this.server = server;
        this.crates = rows.crates();
        this.orders = rows.orders();
        this.boxes = rows.boxes();
        this.storage = rows.storage();
        this.limits = limits;
        this.clock = clock;
    }

    /** What came of putting a crate into the list. */
    public enum Registration {
        KNOWN,
        TOO_MANY,
        /** The crate with this id stands somewhere else. */
        COPY,
        /** It is a cargo box now, the block is only left over. */
        BOX
    }

    /** What came of posting an order. */
    public enum PostResult {
        POSTED,
        EMPTY,
        /** Its owner is looking into it. */
        IN_USE,
        /** There is an order already, or no such crate. */
        IMPOSSIBLE
    }

    /** What came of taking a crate away. */
    public enum Removal {
        REMOVED,
        /** The owner has to empty it first. */
        NOT_EMPTY,
        /** Somebody is looking into it, or its order cannot be ended now. */
        IN_USE
    }

    /**
     * @param stacks how many slots are used
     * @param order one that is not over
     */
    public record Contents(
            Crate crate, int stacks, @Nullable Order order) {}

    @Override
    public HibernateConnection getHibernateConnection() {
        return this.database.getHibernateConnection();
    }

    @Override
    public Executor getExecutor() {
        return this.database.getExecutor();
    }

    // region Crates
    /** For a crate that was just placed or is clicked. */
    public CompletableFuture<Registration> register(Crate crate) {
        return supplyAsync("register a loading crate", session -> {
            SQLCrate known = this.crates.lock(session, crate.id()).orElse(null);
            if (this.boxes.isBox(session, crate.id())) return Registration.BOX;
            if (known != null) {
                boolean isSame =
                        known.getServer().equals(this.server) && Crate.of(known).isAt(crate);
                return isSame ? Registration.KNOWN : Registration.COPY;
            }
            if (this.crates.count(session, crate.owner()) >= this.limits.maxCrates()) return Registration.TOO_MANY;
            SQLCrate row = new SQLCrate();
            row.setScope(this.crates.scope());
            row.setId(crate.id().toString());
            row.setOwner(crate.owner().toString());
            row.setOwnerName(crate.ownerName());
            row.setServer(this.server);
            row.setWorld(crate.world());
            row.setX(crate.x());
            row.setY(crate.y());
            row.setZ(crate.z());
            row.setPlaced(this.clock.instant());
            session.persist(row);
            this.storage.restore(session, crate.owner(), crate.id());
            return Registration.KNOWN;
        });
    }

    /** Empty if it is not registered. */
    public CompletableFuture<Optional<Contents>> look(UUID crate) {
        return supplyAsync(
                "look at a loading crate",
                session -> Optional.ofNullable(this.crates.find(session, crate.toString()))
                        .map(row -> contents(session, row)));
    }

    /** Those of this server, oldest first. */
    public CompletableFuture<List<Contents>> of(UUID owner) {
        return supplyAsync(
                "look for the loading crates of " + owner,
                session -> session
                        .createSelectionQuery(
                                "FROM SQLCrate row WHERE row.scope = :scope AND row.owner = :owner"
                                        + " AND row.server = :server AND row.id NOT IN"
                                        + " (SELECT box.id FROM SQLCargoBox box WHERE box.scope = :scope)"
                                        + " ORDER BY row.placed",
                                SQLCrate.class)
                        .setParameter("scope", this.crates.scope())
                        .setParameter("owner", owner.toString())
                        .setParameter("server", this.server)
                        .list()
                        .stream()
                        .map(row -> contents(session, row))
                        .toList());
    }

    private Contents contents(Session session, SQLCrate row) {
        Crate crate = Crate.of(row);
        Order order = this.orders
                .active(session, crate.id())
                .map(active -> Order.of(active, crate))
                .orElse(null);
        return new Contents(crate, this.storage.stacks(session, crate.owner(), crate.id()), order);
    }

    public CompletableFuture<List<ItemStack>> goods(Crate crate) {
        return supplyAsync(
                "look into a loading crate", session -> this.storage.goods(session, crate.owner(), crate.id()));
    }

    /** Takes an empty crate without an order out of the list. */
    public CompletableFuture<Removal> remove(UUID crate) {
        return supplyAsync("remove a loading crate", session -> {
            SQLCrate row = this.crates.lock(session, crate).orElse(null);
            if (row == null) return Removal.REMOVED;
            if (this.boxes.isBox(session, crate)) return Removal.IN_USE;
            if (this.orders.lockActive(session, crate).isPresent()) return Removal.NOT_EMPTY;
            if (!this.storage.remove(session, UUID.fromString(row.getOwner()), crate)) return Removal.NOT_EMPTY;
            session.remove(row);
            return Removal.REMOVED;
        });
    }

    /**
     * Takes a crate out of the list whatever is in it: the goods go into the storage of the owner, the wage of an order goes
     * back. For crates that are gone, and for admins.
     *
     * @param base the station where the goods go
     */
    public CompletableFuture<Removal> clear(UUID crate, String base) {
        return supplyAsync("clear a loading crate", session -> {
            SQLCrate row = this.crates.lock(session, crate).orElse(null);
            if (row == null) return Removal.REMOVED;
            if (this.boxes.isBox(session, crate)) return Removal.IN_USE;
            SQLOrder order = this.orders.lockActive(session, crate).orElse(null);
            // It is not known yet whether the wage is paid
            if (order != null && order.getState() == OrderState.POSTING) return Removal.IN_USE;
            UUID owner = UUID.fromString(row.getOwner());
            boolean isMoved = this.storage.moveOut(session, owner, crate, base, "freight:clear:" + UUID.randomUUID());
            if (!isMoved) return Removal.IN_USE;
            this.storage.remove(session, owner, crate);
            if (order != null) this.orders.refund(session, order);
            session.remove(row);
            return Removal.REMOVED;
        });
    }
    // endregion

    // region Orders
    /** Seals the crate until the wage is paid. */
    public CompletableFuture<PostResult> post(Posting posting) {
        return supplyAsync("post an order of " + posting.owner(), session -> {
            SQLCrate crate = this.crates.lock(session, posting.crate()).orElse(null);
            if (crate == null
                    || !crate.getOwner().equals(posting.owner().toString())
                    || !crate.getServer().equals(this.server)
                    || this.orders.lockActive(session, posting.crate()).isPresent()) {
                return PostResult.IMPOSSIBLE;
            }
            boolean isAway = this.boxes
                    .lock(session, posting.crate())
                    .filter(box -> box.getState() != BoxState.STANDING)
                    .isPresent();
            if (isAway) return PostResult.IMPOSSIBLE;
            Sealing sealing = this.storage.seal(session, posting.owner(), posting.crate());
            if (sealing != Sealing.SEALED) {
                return sealing == Sealing.EMPTY ? PostResult.EMPTY : PostResult.IN_USE;
            }
            SQLOrder row = new SQLOrder();
            row.setScope(this.crates.scope());
            row.setId(posting.id().toString());
            row.setCrate(crate.getId());
            row.setActiveCrate(crate.getId());
            row.setOwner(crate.getOwner());
            row.setOwnerName(crate.getOwnerName());
            row.setServer(this.server);
            row.setBase(posting.base());
            row.setWage(posting.wage());
            row.setHours(posting.hours());
            row.setRefund(this.limits.refund(posting.hours(), posting.wage()));
            row.setStacks(this.storage.stacks(session, posting.owner(), posting.crate()));
            row.setState(OrderState.POSTING);
            row.setCreated(this.clock.instant());
            session.persist(row);
            return PostResult.POSTED;
        });
    }

    /** Whether it is still waiting for the wage. */
    CompletableFuture<Boolean> isPosting(Posting posting) {
        return supplyAsync(
                "look for an order", session -> posting(session, posting).isPresent());
    }

    /** The wage is paid: from now on the time counts. */
    public CompletableFuture<Void> finish(Posting posting) {
        return supplyAsync("finish an order", session -> {
            posting(session, posting)
                    .ifPresent(
                            row -> Orders.open(row, this.clock.instant().plus(this.limits.duration(row.getHours()))));
            return null;
        });
    }

    /** The wage is not paid. */
    public CompletableFuture<Void> takeBack(Posting posting) {
        return supplyAsync("take back an order", session -> {
            posting(session, posting).ifPresent(row -> {
                Orders.end(row, OrderState.CANCELLED);
                this.storage.unseal(session, posting.owner(), posting.crate());
            });
            return null;
        });
    }

    private Optional<SQLOrder> posting(Session session, Posting posting) {
        return this.orders.lock(session, posting.id()).filter(row -> row.getState() == OrderState.POSTING);
    }

    /** Orders of this server whose payment nobody has finished yet. */
    public CompletableFuture<List<Posting>> unfinished() {
        return supplyAsync(
                "look for unfinished orders",
                session -> session
                        .createSelectionQuery(
                                "FROM SQLOrder row WHERE row.scope = :scope AND row.state = :posting"
                                        + " AND row.server = :server",
                                SQLOrder.class)
                        .setParameter("scope", this.crates.scope())
                        .setParameter("posting", OrderState.POSTING)
                        .setParameter("server", this.server)
                        .list()
                        .stream()
                        .map(row -> new Posting(
                                UUID.fromString(row.getId()),
                                UUID.fromString(row.getCrate()),
                                UUID.fromString(row.getOwner()),
                                row.getBase(),
                                row.getWage(),
                                row.getHours()))
                        .toList());
    }

    /** @return false if somebody is on the way already, or it is over or its time is */
    public CompletableFuture<Boolean> cancel(UUID order, UUID owner) {
        return supplyAsync("cancel an order of " + owner, session -> {
            Optional<SQLOrder> row = this.orders
                    .lock(session, order)
                    .filter(found -> found.getState() == OrderState.OPEN && !Orders.isOver(found, this.clock.instant()))
                    .filter(found -> found.getOwner().equals(owner.toString()));
            row.ifPresent(found -> {
                this.orders.refund(session, found);
                this.storage.unseal(session, owner, UUID.fromString(found.getCrate()));
            });
            return row.isPresent();
        });
    }

    /** By an admin: the wage goes back and the crate can be opened again, also if somebody is on the way. */
    public CompletableFuture<Boolean> remove(Order order) {
        return supplyAsync("remove an order", session -> {
            Optional<SQLCargoBox> box = this.boxes.lockOf(session, order.id());
            Optional<SQLOrder> row = this.orders
                    .lock(session, order.id())
                    .filter(found -> found.getState() == OrderState.OPEN || found.getState() == OrderState.ACCEPTED);
            row.ifPresent(found -> {
                this.orders.refund(session, found);
                box.ifPresent(taken -> this.boxes.bringBack(session, taken, found, this.clock.instant()));
                this.storage.unseal(
                        session, order.crate().owner(), order.crate().id());
            });
            return row.isPresent();
        });
    }
    // endregion
}
