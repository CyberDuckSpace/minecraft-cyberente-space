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
package de.datenente.cyberente.space.storage;

import de.datenente.cyberente.hibernate.PluginDatabase;
import de.datenente.cyberente.utils.hibernate.HibernateConnection;
import de.datenente.cyberente.utils.hibernate.HibernateDatabase;
import jakarta.persistence.LockModeType;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import org.bukkit.inventory.ItemStack;
import org.hibernate.Session;
import org.jspecify.annotations.Nullable;

/**
 * The compartments of all players. A server that opens one locks it until its last change is in the database, so two
 * servers never have it at the same time. Each change is one transaction.
 */
final class StorageDatabase implements HibernateDatabase, StorageService {

    /** All entities, for {@code Databases#openFor}. */
    static final Class<?>[] ENTITIES = {SQLCompartment.class, SQLDelivery.class};

    private final PluginDatabase database;

    /** The name of this server in the locks. */
    private final String server;

    StorageDatabase(PluginDatabase database, String server) {
        this.database = database;
        this.server = server;
    }

    /** What came of opening a compartment. */
    enum Access {
        OPEN,
        /** Another server has it, or had it when it crashed. */
        LOCKED,
        /** It is not bought. */
        MISSING
    }

    /**
     * An opened compartment.
     *
     * @param items empty unless it is open
     * @param isMoreWaiting whether there was no room for all deliveries
     */
    record Opened(Access access, @Nullable ItemStack[] items, long version, boolean isMoreWaiting) {

        static Opened refused(Access access) {
            return new Opened(access, new ItemStack[0], 0, false);
        }
    }

    @Override
    public HibernateConnection getHibernateConnection() {
        return this.database.getHibernateConnection();
    }

    @Override
    public Executor getExecutor() {
        return this.database.getExecutor();
    }

    /** Whether the database was there at the last look. */
    boolean isAvailable() {
        return getHibernateConnection().isConnected();
    }

    // region Looking
    /** What the player has in each base; those never used are not in it. */
    CompletableFuture<Map<String, Shelf>> overview(UUID player) {
        return supplyAsync("read the storage of " + player, session -> {
            Map<String, Shelf> bases = new HashMap<>();
            session.createSelectionQuery(
                            "SELECT row.base, row.compartment, row.stacks FROM SQLCompartment row"
                                    + " WHERE row.playerUuid = :player",
                            Object[].class)
                    .setParameter("player", player.toString())
                    .list()
                    .forEach(row -> bases.merge(
                            (String) row[0], Shelf.EMPTY.with((Integer) row[1], (Integer) row[2]), Shelf::and));
            session.createSelectionQuery(
                            "SELECT DISTINCT row.base FROM SQLDelivery row"
                                    + " WHERE row.playerUuid = :player AND row.items IS NOT NULL",
                            String.class)
                    .setParameter("player", player.toString())
                    .list()
                    .forEach(base -> bases.merge(base, Shelf.EMPTY.withDelivery(), Shelf::and));
            return bases;
        });
    }

    /** Players with compartments that this server has locked. */
    CompletableFuture<List<UUID>> locked() {
        return supplyAsync(
                "look for open storages",
                session -> session
                        .createSelectionQuery(
                                "SELECT DISTINCT row.playerUuid FROM SQLCompartment row"
                                        + " WHERE row.lockServer = :server",
                                String.class)
                        .setParameter("server", this.server)
                        .list()
                        .stream()
                        .map(UUID::fromString)
                        .toList());
    }
    // endregion

    // region Changing
    /** Locks a compartment for this server and puts in what was delivered. */
    CompletableFuture<Opened> open(Compartment compartment) {
        return supplyAsync("open the storage of " + compartment.player(), session -> {
            SQLCompartment row = find(session, compartment).orElse(null);
            if (row == null) {
                if (compartment.number() != Compartment.FIRST) return Opened.refused(Access.MISSING);
                row = create(session, compartment);
            }
            if (row.getLockServer() != null && !row.getLockServer().equals(this.server)) {
                return Opened.refused(Access.LOCKED);
            }
            row.setLockServer(this.server);
            ItemStack[] items = StoredItems.read(row.getContents(), Compartment.SLOTS);
            List<SQLDelivery> deliveries = deliveries(session, compartment);
            for (SQLDelivery delivery : deliveries) unpack(delivery, items);
            if (!deliveries.isEmpty()) {
                row.setContents(StoredItems.write(items));
                row.setStacks(StoredItems.stacks(items));
                row.setVersion(row.getVersion() + 1);
            }
            boolean isMoreWaiting = deliveries.stream().anyMatch(delivery -> delivery.getItems() != null);
            return new Opened(Access.OPEN, items, row.getVersion(), isMoreWaiting);
        });
    }

    private static void unpack(SQLDelivery delivery, @Nullable ItemStack[] slots) {
        List<ItemStack> rest = StoredItems.fill(slots, StoredItems.list(delivery.getItems()));
        delivery.setItems(rest.isEmpty() ? null : StoredItems.write(rest.toArray(ItemStack[]::new)));
    }

    /** Saves a change while the player goes on. The same one can be saved again. */
    CompletableFuture<Void> save(StorageChange change) {
        return supplyAsync("save the storage of " + change.compartment().player(), session -> {
            store(session, change);
            return null;
        });
    }

    /**
     * Saves the last change and unlocks everything this server had open for the player. What was still held with the mouse
     * goes to the deliveries: only after a crash there is something. It can be done again.
     *
     * @param change {@code null} if there was none
     */
    CompletableFuture<Void> settle(UUID player, @Nullable StorageChange change) {
        return supplyAsync("save and close the storage of " + player, session -> {
            if (change != null) {
                boolean isNewest = store(session, change);
                if (isNewest && change.cursor() != null) {
                    deliver(session, player, change.compartment().base(), change.cursor(), change.cursorKey());
                }
            }
            session.createMutationQuery("UPDATE SQLCompartment row SET row.lockServer = NULL"
                            + " WHERE row.playerUuid = :player AND row.lockServer = :server")
                    .setParameter("player", player.toString())
                    .setParameter("server", this.server)
                    .executeUpdate();
            return null;
        });
    }

    /** @return false if the database has a newer one */
    private boolean store(Session session, StorageChange change) {
        SQLCompartment row = find(session, change.compartment()).orElse(null);
        if (row == null) row = create(session, change.compartment());
        else if (row.getVersion() >= change.version()) return row.getVersion() == change.version();
        else if (!this.server.equals(row.getLockServer())) {
            // Somebody has changed the table by hand. The player keeps the change
            throw new IllegalStateException("The compartment is not locked by this server");
        }
        row.setContents(change.contents());
        row.setStacks(change.stacks());
        row.setVersion(change.version());
        return true;
    }
    // endregion

    // region Deliveries
    @Override
    public CompletableFuture<Void> put(UUID player, String base, List<ItemStack> items, String key) {
        if (key.isBlank() || key.length() > MAX_KEY) throw new IllegalArgumentException("No usable key: " + key);
        List<ItemStack> present = items.stream().filter(item -> !item.isEmpty()).toList();
        if (present.isEmpty()) return CompletableFuture.completedFuture(null);
        byte[] saved = StoredItems.write(present.toArray(ItemStack[]::new));
        return supplyAsync("deliver to the storage of " + player, session -> {
            deliver(session, player, base, saved, key);
            return null;
        });
    }

    /** Nothing happens if the key was used, also by a transaction of another server that is just running. */
    private static void deliver(Session session, UUID player, String base, byte[] items, String key) {
        session.createNativeMutationQuery("INSERT INTO " + SQLDelivery.TABLE
                        + " (deliveryKey, playerUuid, base, items) VALUES (:key, :player, :base, :items)"
                        + " ON DUPLICATE KEY UPDATE deliveryKey = deliveryKey")
                .setParameter("key", key)
                .setParameter("player", player.toString())
                .setParameter("base", base)
                .setParameter("items", items)
                .executeUpdate();
    }

    private static List<SQLDelivery> deliveries(Session session, Compartment compartment) {
        return session.createSelectionQuery(
                        "FROM SQLDelivery row WHERE row.playerUuid = :player AND row.base = :base"
                                + " AND row.items IS NOT NULL ORDER BY row.id",
                        SQLDelivery.class)
                .setParameter("player", compartment.player().toString())
                .setParameter("base", compartment.base())
                .setLockMode(LockModeType.PESSIMISTIC_WRITE)
                .list();
    }
    // endregion

    // region Buying
    /**
     * Begins to buy a compartment, or goes on with it: until it is finished the key stays the same, so it is never paid
     * twice.
     *
     * @return the key for the payment; empty if this is not the next compartment (any more)
     */
    CompletableFuture<Optional<String>> startPurchase(Compartment next) {
        return supplyAsync("sell a compartment to " + next.player(), session -> {
            if (highest(session, next) + 1 != next.number()) return Optional.empty();
            SQLCompartment first = first(session, next);
            if (first.getPurchaseKey() == null) {
                first.setPurchaseKey("space:storage:" + UUID.randomUUID() + ":" + next.player());
            }
            return Optional.of(first.getPurchaseKey());
        });
    }

    /** The compartment is paid. */
    CompletableFuture<Void> finishPurchase(Compartment bought, String key) {
        return supplyAsync("add the bought compartment of " + bought.player(), session -> {
            SQLCompartment first = first(session, bought);
            // Else it is finished already
            if (key.equals(first.getPurchaseKey())) {
                first.setPurchaseKey(null);
                if (find(session, bought).isEmpty()) create(session, bought);
            }
            return null;
        });
    }

    private static int highest(Session session, Compartment compartment) {
        Integer highest = session.createSelectionQuery(
                        "SELECT MAX(row.compartment) FROM SQLCompartment row"
                                + " WHERE row.playerUuid = :player AND row.base = :base",
                        Integer.class)
                .setParameter("player", compartment.player().toString())
                .setParameter("base", compartment.base())
                .uniqueResult();
        return highest == null ? Compartment.FIRST : highest;
    }

    private static SQLCompartment first(Session session, Compartment compartment) {
        Compartment first = new Compartment(compartment.player(), compartment.base(), Compartment.FIRST);
        return find(session, first).orElseGet(() -> create(session, first));
    }
    // endregion

    /** Locked until the end of the transaction. */
    private static Optional<SQLCompartment> find(Session session, Compartment compartment) {
        return session.createSelectionQuery(
                        "FROM SQLCompartment row WHERE row.playerUuid = :player AND row.base = :base"
                                + " AND row.compartment = :number",
                        SQLCompartment.class)
                .setParameter("player", compartment.player().toString())
                .setParameter("base", compartment.base())
                .setParameter("number", compartment.number())
                .setLockMode(LockModeType.PESSIMISTIC_WRITE)
                .uniqueResultOptional();
    }

    private static SQLCompartment create(Session session, Compartment compartment) {
        SQLCompartment row = new SQLCompartment(compartment);
        session.persist(row);
        return row;
    }
}
