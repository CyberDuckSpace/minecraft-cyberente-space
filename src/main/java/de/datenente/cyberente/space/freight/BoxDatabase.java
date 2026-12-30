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
import de.datenente.cyberente.hibernate.Transactions;
import de.datenente.cyberente.utils.hibernate.DatabaseUnavailableException;
import de.datenente.cyberente.utils.hibernate.HibernateConnection;
import de.datenente.cyberente.utils.hibernate.HibernateDatabase;
import java.time.Clock;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.concurrent.RejectedExecutionException;
import java.util.function.Function;
import java.util.logging.Level;
import java.util.stream.Collectors;
import org.hibernate.Session;
import org.jspecify.annotations.Nullable;

/**
 * The cargo boxes. The database alone decides where a box is; what players see in the world or in a hold only follows. Every
 * step is one transaction that locks crate, box, order and content in this order and can be done again: it then changes
 * nothing more.
 */
public final class BoxDatabase implements HibernateDatabase {

    private final PluginDatabase database;
    private final String server;
    private final FreightRows rows;
    private final int maxBoxes;
    private final Clock clock;

    /**
     * @param server the id of this server in the database
     * @param maxBoxes how many a player can have at the same time, with loading crates
     */
    public BoxDatabase(PluginDatabase database, String server, FreightRows rows, int maxBoxes, Clock clock) {
        this.database = database;
        this.server = server;
        this.rows = rows;
        this.maxBoxes = maxBoxes;
        this.clock = clock;
    }

    /** What came of a step. */
    public enum Result {
        DONE,
        /** It is not (any more) where the player thinks. */
        GONE,
        NOT_EMPTY,
        /** Somebody looks into it. */
        IN_USE,
        /** It belongs to an order of somebody else. */
        SEALED,
        /** No place is free in the ship. */
        FULL,
        TOO_MANY
    }

    /** @param box as it is now; null if there never was one */
    public record Step(Result result, @Nullable CargoBox box) {}

    @Override
    public HibernateConnection getHibernateConnection() {
        return this.database.getHibernateConnection();
    }

    @Override
    public Executor getExecutor() {
        return this.database.getExecutor();
    }

    /** Whether it is in a world of this server, or was when it was loaded. */
    public boolean isHere(CargoBox box) {
        return box.server().equals(this.server);
    }

    // region Looking
    public CompletableFuture<Optional<CargoBox>> look(UUID id) {
        return supply(
                "look at a cargo box",
                session -> Optional.ofNullable(this.rows.boxes().find(session, id.toString()))
                        .map(row -> box(session, row)));
    }

    /** All in the worlds of this server. */
    public CompletableFuture<List<CargoBox>> standing() {
        return list("row.state = :state AND row.server = :value", this.server, BoxState.STANDING);
    }

    public CompletableFuture<List<CargoBox>> aboard(UUID ship) {
        return list("row.state = :state AND row.ship = :value", ship.toString(), BoxState.ABOARD);
    }

    /** All that are not gone, on every server. */
    public CompletableFuture<List<CargoBox>> of(UUID owner) {
        return list("row.state <> :state AND row.owner = :value", owner.toString(), BoxState.GONE);
    }

    private CompletableFuture<List<CargoBox>> list(String condition, String value, BoxState state) {
        return supply(
                "look for cargo boxes",
                session -> session
                        .createSelectionQuery(
                                "FROM SQLCargoBox row WHERE row.scope = :scope AND " + condition
                                        + " ORDER BY row.berth, row.id",
                                SQLCargoBox.class)
                        .setParameter("scope", this.rows.scope())
                        .setParameter("value", value)
                        .setParameter("state", state)
                        .list()
                        .stream()
                        .map(row -> box(session, row))
                        .toList());
    }

    private CargoBox box(Session session, SQLCargoBox row) {
        UUID id = UUID.fromString(row.getId());
        UUID owner = UUID.fromString(row.getOwner());
        SQLCrate crate = this.rows.crates().find(session, row.getId());
        Order order = crate == null
                ? null
                : this.rows
                        .orders()
                        .active(session, id)
                        .map(active -> Order.of(active, Crate.of(crate)))
                        .orElse(null);
        return new CargoBox(
                id,
                owner,
                row.getOwnerName(),
                row.getSize(),
                row.getState(),
                row.getServer(),
                row.where(),
                row.getShip() == null ? null : UUID.fromString(row.getShip()),
                row.getTarget(),
                row.getState() == BoxState.GONE ? 0 : this.rows.storage().stacks(session, owner, id),
                order,
                row.getMoved(),
                row.getVersion());
    }
    // endregion

    // region Item and box
    /** @param id new for every item that is placed */
    public record Placing(UUID id, UUID owner, String ownerName, BoxSize size, BoxPlace place) {}

    /** The item becomes a box. */
    public CompletableFuture<Step> place(Placing placing) {
        return step("place a cargo box", placing.id(), (session, known) -> {
            if (known != null) return Result.DONE;
            if (this.rows.crates().count(session, placing.owner()) >= this.maxBoxes) return Result.TOO_MANY;
            SQLCrate crate = new SQLCrate();
            crate.setScope(this.rows.scope());
            crate.setId(placing.id().toString());
            crate.setOwner(placing.owner().toString());
            crate.setOwnerName(placing.ownerName());
            crate.setServer(this.server);
            crate.setWorld(placing.place().world());
            crate.setX(placing.place().blockX());
            crate.setY(placing.place().blockY());
            crate.setZ(placing.place().blockZ());
            crate.setPlaced(this.clock.instant());
            session.persist(crate);
            session.persist(row(crate, placing.size(), placing.place()));
            this.rows
                    .storage()
                    .create(
                            session,
                            placing.owner(),
                            placing.id(),
                            placing.size().slots());
            return Result.DONE;
        });
    }

    private SQLCargoBox row(SQLCrate crate, BoxSize size, BoxPlace place) {
        SQLCargoBox row = new SQLCargoBox();
        row.setScope(crate.getScope());
        row.setId(crate.getId());
        row.setOwner(crate.getOwner());
        row.setOwnerName(crate.getOwnerName());
        row.setSize(size);
        row.setState(BoxState.STANDING);
        row.setServer(this.server);
        row.setPlace(place.save());
        row.setMoved(this.clock.instant());
        row.setVersion(1);
        return row;
    }

    /**
     * The empty box becomes an item.
     *
     * @param trade new for every try: only the one that gets {@link Result#DONE} brings the item
     */
    public CompletableFuture<Step> pack(UUID id, UUID trade) {
        return step("pack a cargo box", id, (session, row) -> {
            if (row == null) return Result.GONE;
            if (trade.toString().equals(row.getPackedBy())) return Result.DONE;
            if (!standsHere(row)) return Result.GONE;
            if (this.rows.orders().lockActive(session, id).isPresent()) return Result.SEALED;
            UUID owner = UUID.fromString(row.getOwner());
            if (this.rows.storage().isOpen(session, owner, id)) return Result.IN_USE;
            if (!this.rows.storage().remove(session, owner, id)) return Result.NOT_EMPTY;
            this.rows.boxes().end(session, row, trade.toString(), this.clock.instant());
            return Result.DONE;
        });
    }

    private boolean standsHere(SQLCargoBox row) {
        return row.getState() == BoxState.STANDING && row.getServer().equals(this.server);
    }

    /**
     * Content and box go into the storage of the owner, the wage of an order goes back. For boxes nobody can reach, and for
     * admins.
     *
     * @param version of the box the player has seen: if something has happened since then, nothing is done
     * @param item the box, as {@code StoredItems#write} makes it
     */
    public CompletableFuture<Step> clear(UUID id, long version, String base, byte[] item) {
        return step("clear a cargo box", id, (session, row) -> {
            if (row == null || row.getState() == BoxState.GONE || row.getVersion() != version) return Result.GONE;
            SQLOrder order = this.rows.orders().lockActive(session, id).orElse(null);
            // It is not known yet whether the wage is paid
            if (order != null && order.getState() == OrderState.POSTING) return Result.IN_USE;
            UUID owner = UUID.fromString(row.getOwner());
            if (!this.rows.storage().moveOut(session, owner, id, base, "box:clear:" + id)) return Result.IN_USE;
            this.rows.deliveries().add(session, owner, base, item, "box:clear-item:" + id);
            if (order != null) this.rows.orders().refund(session, order);
            this.rows.boxes().end(session, row, null, this.clock.instant());
            return Result.DONE;
        });
    }
    // endregion

    // region Moving
    /** It was carried somewhere else in the world. @param player who has done it */
    public CompletableFuture<Step> move(UUID id, BoxPlace place, UUID player) {
        return step("move a cargo box", id, (session, row) -> {
            if (row == null || !standsHere(row)) return Result.GONE;
            Result refusal = takeIfCarrier(session, row, player);
            if (refusal != null) return refusal;
            this.rows.boxes().stand(session, row, this.server, place, this.clock.instant());
            return Result.DONE;
        });
    }

    /** Null if the player may take it away: a sealed one only the carrier of its order, in time. */
    private @Nullable Result takeIfCarrier(Session session, SQLCargoBox row, UUID player) {
        SQLOrder order = this.rows
                .orders()
                .lockActive(session, UUID.fromString(row.getId()))
                .orElse(null);
        if (order == null) return null;
        boolean isCarrier = order.getState() == OrderState.ACCEPTED
                && player.toString().equals(order.getCarrier())
                && order.getDeadline().isAfter(this.clock.instant());
        if (!isCarrier) return Result.SEALED;
        Boxes.leaveHome(row);
        return null;
    }

    /**
     * Into the hold of a ship. Two boxes never get the same berth, whatever happens at the same moment.
     *
     * @param berths how many the ship has
     */
    public CompletableFuture<Step> load(UUID id, UUID ship, int berths, UUID player) {
        return step("load a cargo box", id, (session, row) -> {
            if (row == null) return Result.GONE;
            if (row.getState() == BoxState.ABOARD && ship.toString().equals(row.getShip())) return Result.DONE;
            if (!standsHere(row)) return Result.GONE;
            Result refusal = takeIfCarrier(session, row, player);
            if (refusal != null) return refusal;
            String berth = freeBerth(session, ship, berths);
            if (berth == null) return Result.FULL;
            row.setState(BoxState.ABOARD);
            row.setShip(ship.toString());
            row.setBerth(berth);
            row.setTarget(null);
            Boxes.changed(row, this.clock.instant());
            this.rows.orders().lockActive(session, id).ifPresent(order -> order.setShip(ship.toString()));
            return Result.DONE;
        });
    }

    private @Nullable String freeBerth(Session session, UUID ship, int berths) {
        Set<String> taken = session
                .createSelectionQuery(
                        "SELECT row.berth FROM SQLCargoBox row WHERE row.scope = :scope AND row.ship = :ship"
                                + " AND row.berth IS NOT NULL",
                        String.class)
                .setParameter("scope", this.rows.scope())
                .setParameter("ship", ship.toString())
                .list()
                .stream()
                .collect(Collectors.toUnmodifiableSet());
        // What does not fit any more, e.g. after a change of the numbers, still counts
        if (taken.size() >= berths) return null;
        for (int number = 0; number < berths; number++) {
            String berth = ship + "#" + number;
            if (!taken.contains(berth)) return berth;
        }
        return null;
    }

    /** Out of the hold. A sealed one stays until it is delivered or the order is given up. */
    public CompletableFuture<Step> unload(UUID id, UUID ship, BoxPlace place) {
        return step("unload a cargo box", id, (session, row) -> {
            if (row == null || !isAboard(row, ship)) return Result.GONE;
            if (this.rows.orders().lockActive(session, id).isPresent()) return Result.SEALED;
            this.rows.boxes().stand(session, row, this.server, place, this.clock.instant());
            return Result.DONE;
        });
    }

    private static boolean isAboard(SQLCargoBox row, UUID ship) {
        return row.getState() == BoxState.ABOARD && ship.toString().equals(row.getShip());
    }

    /** @param base the station where the content goes; null for none */
    public CompletableFuture<Step> aim(UUID id, UUID ship, @Nullable String base) {
        return step("choose where a cargo box goes", id, (session, row) -> {
            if (row == null || !isAboard(row, ship)) return Result.GONE;
            row.setTarget(base);
            row.setVersion(row.getVersion() + 1);
            return Result.DONE;
        });
    }
    // endregion

    // region Into the storage
    /** The content goes into the storage of the owner in this station, the empty box stays where it is. */
    public CompletableFuture<Step> bring(UUID id, String base) {
        return step("empty a cargo box", id, (session, row) -> bring(session, row, base));
    }

    private Result bring(Session session, @Nullable SQLCargoBox row, String base) {
        if (row == null || row.getState() == BoxState.GONE) return Result.GONE;
        UUID id = UUID.fromString(row.getId());
        if (this.rows.orders().lockActive(session, id).isPresent()) return Result.SEALED;
        UUID owner = UUID.fromString(row.getOwner());
        String key = "box:bring:" + id + ":" + row.getVersion();
        if (!this.rows.storage().moveOut(session, owner, id, base, key)) return Result.IN_USE;
        row.setTarget(null);
        row.setVersion(row.getVersion() + 1);
        return Result.DONE;
    }
    // endregion

    // region Old loading crates
    /** Those of this server that are still blocks and can become boxes: nobody is on the way with them. */
    public CompletableFuture<List<Crate>> blocks() {
        return supply(
                "look for old loading crates",
                session -> session
                        .createSelectionQuery(
                                "FROM SQLCrate row WHERE row.scope = :scope AND row.server = :server AND row.id NOT IN"
                                        + " (SELECT box.id FROM SQLCargoBox box WHERE box.scope = :scope)",
                                SQLCrate.class)
                        .setParameter("scope", this.rows.scope())
                        .setParameter("server", this.server)
                        .list()
                        .stream()
                        .filter(row -> this.rows
                                .orders()
                                .active(session, UUID.fromString(row.getId()))
                                .filter(order -> !canConvert(order))
                                .isEmpty())
                        .map(Crate::of)
                        .toList());
    }

    private static boolean canConvert(SQLOrder order) {
        return order.getState() == OrderState.OPEN;
    }

    /** The loading crate becomes a large box with the same content and order. */
    public CompletableFuture<Step> convert(Crate crate) {
        return step("make a cargo box of a loading crate", crate.id(), (session, known) -> {
            if (known != null) return Result.DONE;
            SQLCrate row = this.rows
                    .crates()
                    .lock(session, crate.id())
                    .filter(found -> found.getServer().equals(this.server)
                            && Crate.of(found).isAt(crate))
                    .orElse(null);
            if (row == null) return Result.GONE;
            if (this.rows
                    .orders()
                    .lockActive(session, crate.id())
                    .filter(order -> !canConvert(order))
                    .isPresent()) return Result.SEALED;
            session.persist(row(row, BoxSize.LARGE, BoxPlace.of(crate)));
            return Result.DONE;
        });
    }
    // endregion

    // region Running
    private interface Work {
        Result run(Session session, @Nullable SQLCargoBox box);
    }

    /** Locks the box, does the work and tells how the box is afterwards, also if nothing was done. */
    private CompletableFuture<Step> step(String action, UUID id, Work work) {
        return supply(action, session -> {
            Result result =
                    work.run(session, this.rows.boxes().lock(session, id).orElse(null));
            session.flush();
            SQLCargoBox row = this.rows.boxes().find(session, id.toString());
            return new Step(result, row == null ? null : box(session, row));
        });
    }

    /** Several who want the same box or ship can block each other in the database; it then stops one, who tries again. */
    private <T> CompletableFuture<T> supply(String action, Function<Session, T> work) {
        Transactions transactions = new Transactions(getHibernateConnection());
        try {
            return CompletableFuture.supplyAsync(() -> transactions.run(work), getExecutor())
                    .whenComplete((result, failure) -> {
                        if (failure == null) return;
                        getHibernateConnection()
                                .getLogger()
                                .log(Level.WARNING, "Could not " + action, HibernateDatabase.unwrap(failure));
                    });
        } catch (RejectedExecutionException ex) {
            return CompletableFuture.failedFuture(new DatabaseUnavailableException("Database is closed.", ex));
        }
    }
    // endregion
}
