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
import de.datenente.cyberente.space.storage.Growth.Step;
import de.datenente.cyberente.space.storage.Shelf.Page;
import de.datenente.cyberente.utils.hibernate.HibernateConnection;
import de.datenente.cyberente.utils.hibernate.HibernateDatabase;
import jakarta.persistence.LockModeType;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import org.bukkit.inventory.ItemStack;
import org.hibernate.Session;
import org.hibernate.query.SelectionQuery;
import org.jspecify.annotations.Nullable;

/**
 * The compartments of all players. A server that opens one locks it until its last change is in the database, so two
 * servers never have it at the same time. Each change is one transaction.
 */
final class StorageDatabase implements HibernateDatabase, StorageService {

    /** All entities, for {@code Databases#openFor}. */
    static final Class<?>[] ENTITIES = {SQLCompartment.class, SQLDelivery.class};

    private static final String CRATES = CrateStorage.PREFIX + "%";

    private final PluginDatabase database;

    /** The id of this server in the locks. */
    private final String server;

    /** Key of the storages of this server or group (ADR-074). */
    private final String scope;

    private final Deliveries deliveries;

    /** @param scope from {@code DataScopes}, for {@code space} */
    StorageDatabase(PluginDatabase database, String server, String scope, Deliveries deliveries) {
        this.database = database;
        this.server = server;
        this.scope = scope;
        this.deliveries = deliveries;
    }

    /** What came of opening a compartment. */
    enum Access {
        OPEN,
        /** Another server has it, or had it when it crashed. */
        LOCKED,
        /** Somebody else on this server looks into it. */
        IN_USE,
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
    /** What the player has in each base, without loading crates; those never used are not in it. */
    CompletableFuture<Map<String, Shelf>> overview(UUID player) {
        return supplyAsync("read the storage of " + player, session -> {
            Map<String, Shelf> bases = new HashMap<>();
            session.createSelectionQuery(
                            "SELECT row.base, row.compartment, row.stacks, row.slots"
                                    + " FROM SQLCompartment row"
                                    + " WHERE row.scope = :scope AND row.playerUuid = :player"
                                    + " AND row.base NOT LIKE :crates",
                            Object[].class)
                    .setParameter("scope", this.scope)
                    .setParameter("player", player.toString())
                    .setParameter("crates", CRATES)
                    .list()
                    .forEach(row -> bases.merge(
                            (String) row[0],
                            Shelf.EMPTY.with((Integer) row[1], new Page((Integer) row[2], SQLCompartment.size((Integer)
                                    row[3]))),
                            Shelf::and));
            session.createSelectionQuery(
                            "SELECT DISTINCT row.base FROM SQLDelivery row"
                                    + " WHERE row.scope = :scope AND row.playerUuid = :player"
                                    + " AND row.items IS NOT NULL AND row.base NOT LIKE :crates",
                            String.class)
                    .setParameter("scope", this.scope)
                    .setParameter("player", player.toString())
                    .setParameter("crates", CRATES)
                    .list()
                    .forEach(base -> bases.merge(base, Shelf.EMPTY.withDelivery(), Shelf::and));
            return bases;
        });
    }

    /** Players who have compartments open that this server has locked. */
    CompletableFuture<List<UUID>> locked() {
        return supplyAsync(
                "look for open storages",
                session -> session
                        .createSelectionQuery(
                                "SELECT DISTINCT COALESCE(row.lockPlayer, row.playerUuid) FROM SQLCompartment row"
                                        + " WHERE row.scope = :scope AND row.lockServer = :server",
                                String.class)
                        .setParameter("scope", this.scope)
                        .setParameter("server", this.server)
                        .list()
                        .stream()
                        .map(UUID::fromString)
                        .toList());
    }
    // endregion

    // region Changing
    /** Locks a compartment for this server and puts in what was delivered. */
    CompletableFuture<Opened> open(Compartment compartment, UUID holder) {
        return supplyAsync("open the storage of " + compartment.player(), session -> {
            SQLCompartment row = find(session, compartment).orElse(null);
            if (row == null) {
                if (compartment.number() != Compartment.FIRST) return Opened.refused(Access.MISSING);
                row = create(session, compartment);
            }
            if (row.getLockServer() != null && !row.getLockServer().equals(this.server)) {
                return Opened.refused(Access.LOCKED);
            }
            if (row.getLockServer() != null && !row.holder().equals(holder.toString())) {
                return Opened.refused(Access.IN_USE);
            }
            row.lock(this.server, holder);
            ItemStack[] items = StoredItems.read(row.getContents(), row.size());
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
     * Saves the last change and unlocks everything this server had open for the player, also in boxes of others. What was
     * still held with the mouse goes to the deliveries: only after a crash there is something. It can be done again.
     *
     * @param change {@code null} if there was none
     */
    CompletableFuture<Void> settle(UUID player, @Nullable StorageChange change) {
        return supplyAsync("save and close the storage of " + player, session -> {
            if (change != null) {
                boolean isNewest = store(session, change);
                if (isNewest && change.cursor() != null) {
                    this.deliveries.add(
                            session,
                            change.compartment().player(),
                            change.compartment().base(),
                            change.cursor(),
                            change.cursorKey());
                }
            }
            unlockAll(session, player);
            return null;
        });
    }

    /**
     * Looks without a lock and takes only these rows: an update by the server would lock what others have open, too, and
     * several players who close at once would wait for each other.
     */
    private void unlockAll(Session session, UUID holder) {
        session.createSelectionQuery(
                        "SELECT row.id FROM SQLCompartment row"
                                + " WHERE row.scope = :scope AND row.lockServer = :server AND (row.lockPlayer = :player"
                                + " OR row.lockPlayer IS NULL AND row.playerUuid = :player) ORDER BY row.id",
                        Long.class)
                .setParameter("scope", this.scope)
                .setParameter("player", holder.toString())
                .setParameter("server", this.server)
                .list()
                .forEach(id -> {
                    SQLCompartment row = session.find(SQLCompartment.class, id, LockModeType.PESSIMISTIC_WRITE);
                    // It may have changed since the look
                    boolean isTheirs = row != null
                            && this.server.equals(row.getLockServer())
                            && holder.toString().equals(row.holder());
                    if (isTheirs) row.unlock();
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
            this.deliveries.add(session, player, base, saved, key);
            return null;
        });
    }

    /** Whether not everything that waits for the player in this base would fit now. */
    CompletableFuture<Boolean> isFull(UUID player, String base) {
        return supplyAsync("look for room in the storage of " + player, session -> {
            List<ItemStack> slots = new ArrayList<>();
            pages(session, player, base)
                    .list()
                    .forEach(row -> slots.addAll(Arrays.asList(StoredItems.read(row.getContents(), row.size()))));
            // Nobody has opened it yet
            if (slots.isEmpty()) slots.addAll(Collections.nCopies(Growth.slotsOfNew(Compartment.FIRST), null));
            List<ItemStack> waiting = waiting(session, player, base).list().stream()
                    .flatMap(row -> StoredItems.list(row.getItems()).stream())
                    .toList();
            return !StoredItems.fill(slots.toArray(ItemStack[]::new), waiting).isEmpty();
        });
    }

    private List<SQLDelivery> deliveries(Session session, Compartment compartment) {
        return waiting(session, compartment.player(), compartment.base())
                .setLockMode(LockModeType.PESSIMISTIC_WRITE)
                .list();
    }

    private SelectionQuery<SQLDelivery> waiting(Session session, UUID player, String base) {
        return session.createSelectionQuery(
                        "FROM SQLDelivery row WHERE row.scope = :scope AND row.playerUuid = :player AND row.base = :base"
                                + " AND row.items IS NOT NULL ORDER BY row.id",
                        SQLDelivery.class)
                .setParameter("scope", this.scope)
                .setParameter("player", player.toString())
                .setParameter("base", base);
    }
    // endregion

    // region Buying
    /**
     * Begins to buy more room, or goes on with it: until it is finished the key stays the same, so it is never paid twice.
     *
     * @return the key for the payment; empty if this is not what comes next (any more)
     */
    CompletableFuture<Optional<String>> startPurchase(UUID player, String base, Step step) {
        return supplyAsync("sell more storage to " + player, session -> {
            SQLCompartment first = first(session, player, base);
            if (!isNext(sizes(session, player, base), step)) return Optional.empty();
            if (first.getPurchaseKey() == null) {
                first.setPurchaseKey("space:storage:" + UUID.randomUUID() + ":" + player);
            }
            return Optional.of(first.getPurchaseKey());
        });
    }

    /** It is paid. */
    CompletableFuture<Void> finishPurchase(UUID player, String base, Step step, String key) {
        return supplyAsync("add the bought storage of " + player, session -> {
            SQLCompartment first = first(session, player, base);
            // Else it is finished already
            if (!key.equals(first.getPurchaseKey())) return null;
            first.setPurchaseKey(null);
            Compartment page = new Compartment(player, base, step.page());
            SQLCompartment row = find(session, page).orElseGet(() -> create(session, page));
            row.setSlots(Math.max(row.size(), step.slots()));
            return null;
        });
    }

    /** Whether it is exactly one row or one page more than there is. */
    static boolean isNext(SortedMap<Integer, Integer> sizes, Step step) {
        Integer now = sizes.get(step.page());
        return step.isNewPage()
                ? now == null && sizes.lastKey() + 1 == step.page()
                : now != null && now < step.slots() && now + Growth.ROW >= step.slots();
    }

    private SortedMap<Integer, Integer> sizes(Session session, UUID player, String base) {
        SortedMap<Integer, Integer> sizes = new TreeMap<>();
        pages(session, player, base)
                .setLockMode(LockModeType.PESSIMISTIC_WRITE)
                .list()
                .forEach(row -> sizes.put(row.getCompartment(), row.size()));
        return sizes;
    }

    private SelectionQuery<SQLCompartment> pages(Session session, UUID player, String base) {
        return session.createSelectionQuery(
                        "FROM SQLCompartment row WHERE row.scope = :scope AND row.playerUuid = :player"
                                + " AND row.base = :base",
                        SQLCompartment.class)
                .setParameter("scope", this.scope)
                .setParameter("player", player.toString())
                .setParameter("base", base);
    }

    /** Everything about buying waits for this row. */
    private SQLCompartment first(Session session, UUID player, String base) {
        Compartment first = new Compartment(player, base, Compartment.FIRST);
        return find(session, first).orElseGet(() -> create(session, first));
    }
    // endregion

    /** Locked until the end of the transaction. */
    private Optional<SQLCompartment> find(Session session, Compartment compartment) {
        return session.createSelectionQuery(
                        "FROM SQLCompartment row WHERE row.scope = :scope AND row.playerUuid = :player"
                                + " AND row.base = :base AND row.compartment = :number",
                        SQLCompartment.class)
                .setParameter("scope", this.scope)
                .setParameter("player", compartment.player().toString())
                .setParameter("base", compartment.base())
                .setParameter("number", compartment.number())
                .setLockMode(LockModeType.PESSIMISTIC_WRITE)
                .uniqueResultOptional();
    }

    private SQLCompartment create(Session session, Compartment compartment) {
        SQLCompartment row = new SQLCompartment(this.scope, compartment);
        if (!compartment.base().startsWith(CrateStorage.PREFIX)) row.setSlots(Growth.slotsOfNew(compartment.number()));
        session.persist(row);
        return row;
    }
}
