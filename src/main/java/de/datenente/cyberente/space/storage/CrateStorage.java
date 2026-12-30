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

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.bukkit.inventory.ItemStack;
import org.hibernate.Session;
import org.hibernate.query.SelectionQuery;

/**
 * What lies in the loading crates of the players. A crate is a compartment of its owner like those in the stations, so it
 * opens and saves in the same way ({@link StorageModule#openCrate}); only its base is not a station. While goods wait for a
 * freighter or are on their way, the crate is sealed: the lock of the compartment is held by nobody's server, so none opens
 * it. All methods are part of a transaction of the caller.
 */
public final class CrateStorage {

    /** The base of a crate is this and its id. */
    static final String PREFIX = "crate:";

    /** In place of a server. The ids of servers have no exclamation mark. */
    private static final String SEAL = "sealed!";

    private static final String REMOVED = "removed!";

    /** What came of sealing a crate. */
    public enum Sealing {
        SEALED,
        EMPTY,
        /** Its owner is looking into it, or the last change is not saved yet. */
        IN_USE
    }

    /** Key of the storages of this server or group (ADR-074). */
    private final String scope;

    private final Deliveries deliveries;

    /**
     * @param scope from {@code DataScopes}, for {@code space}
     * @param deliveries of the same key
     */
    public CrateStorage(String scope, Deliveries deliveries) {
        this.scope = scope;
        this.deliveries = deliveries;
    }

    static String base(UUID crate) {
        return PREFIX + crate;
    }

    static Compartment compartment(UUID owner, UUID crate) {
        return new Compartment(owner, base(crate), Compartment.FIRST);
    }

    /** For a box that is not as large as a loading crate. */
    public void create(Session session, UUID owner, UUID crate, int slots) {
        if (lock(session, owner, crate).isPresent()) return;
        SQLCompartment row = new SQLCompartment(this.scope, compartment(owner, crate));
        row.setSlots(slots);
        session.persist(row);
    }

    /** Whether something is in it or on its way into it. */
    public boolean isEmpty(Session session, UUID owner, UUID crate) {
        return stacks(session, owner, crate) == 0 && !isMoreWaiting(session, owner, crate);
    }

    /** Whether somebody looks into it, or did when a server crashed. */
    public boolean isOpen(Session session, UUID owner, UUID crate) {
        return query(session, owner, crate)
                .uniqueResultOptional()
                .map(SQLCompartment::getLockServer)
                .filter(lock -> !SEAL.equals(lock) && !REMOVED.equals(lock))
                .isPresent();
    }

    public Sealing seal(Session session, UUID owner, UUID crate) {
        SQLCompartment row = lock(session, owner, crate).orElse(null);
        if (row == null) return Sealing.EMPTY;
        if (row.getLockServer() != null) return Sealing.IN_USE;
        if (row.getStacks() == 0) return Sealing.EMPTY;
        row.setLockServer(SEAL);
        return Sealing.SEALED;
    }

    /** The goods stay in the crate and its owner can open it again. */
    public void unseal(Session session, UUID owner, UUID crate) {
        lock(session, owner, crate)
                .filter(row -> SEAL.equals(row.getLockServer()))
                .ifPresent(row -> row.setLockServer(null));
    }

    /** How many slots are used, without locking anything. */
    public int stacks(Session session, UUID owner, UUID crate) {
        return query(session, owner, crate)
                .uniqueResultOptional()
                .map(SQLCompartment::getStacks)
                .orElse(0);
    }

    /** What is in it, without locking anything. */
    public List<ItemStack> goods(Session session, UUID owner, UUID crate) {
        return query(session, owner, crate)
                .uniqueResultOptional()
                .map(row -> StoredItems.list(row.getContents()))
                .orElse(List.of());
    }

    /**
     * Moves everything into the storage of the owner in a station.
     *
     * @param key see {@link StorageService#put}
     * @return false if it is open somewhere; then nothing happens
     */
    public boolean moveOut(Session session, UUID owner, UUID crate, String base, String key) {
        SQLCompartment row = lock(session, owner, crate).orElse(null);
        if (row != null) {
            if (row.getLockServer() != null && !SEAL.equals(row.getLockServer())) return false;
            if (row.getStacks() > 0) this.deliveries.add(session, owner, base, row.getContents(), key);
            row.setContents(null);
            row.setStacks(0);
            row.setVersion(row.getVersion() + 1);
            row.setLockServer(null);
        }
        // What was at the mouse in a crash
        session.createMutationQuery("UPDATE SQLDelivery row SET row.base = :base WHERE row.scope = :scope"
                        + " AND row.playerUuid = :owner AND row.base = :crate AND row.items IS NOT NULL")
                .setParameter("base", base)
                .setParameter("scope", this.scope)
                .setParameter("owner", owner.toString())
                .setParameter("crate", base(crate))
                .executeUpdate();
        return true;
    }

    /**
     * For a crate that is taken away: nobody opens it from now on, also with an old window. The empty compartment stays for
     * good, its version tells an old change that comes back with the file of a player after a crash from a new one.
     *
     * @return false if there is something in it or it is open; then nothing happens
     */
    public boolean remove(Session session, UUID owner, UUID crate) {
        SQLCompartment row = lock(session, owner, crate).orElse(null);
        if (row == null) {
            row = new SQLCompartment(this.scope, compartment(owner, crate));
            session.persist(row);
        }
        if (row.getStacks() > 0 || row.getLockServer() != null || isMoreWaiting(session, owner, crate)) return false;
        row.setLockServer(REMOVED);
        return true;
    }

    /** For a crate that is there (again), e.g. because the world is older than the database after a crash. */
    public void restore(Session session, UUID owner, UUID crate) {
        lock(session, owner, crate)
                .filter(row -> REMOVED.equals(row.getLockServer()))
                .ifPresent(row -> row.setLockServer(null));
    }

    private boolean isMoreWaiting(Session session, UUID owner, UUID crate) {
        return session.createSelectionQuery(
                                "SELECT COUNT(*) FROM SQLDelivery row"
                                        + " WHERE row.scope = :scope AND row.playerUuid = :owner AND row.base = :crate"
                                        + " AND row.items IS NOT NULL",
                                Long.class)
                        .setParameter("scope", this.scope)
                        .setParameter("owner", owner.toString())
                        .setParameter("crate", base(crate))
                        .getSingleResult()
                > 0;
    }

    /** Until the end of the transaction. */
    private Optional<SQLCompartment> lock(Session session, UUID owner, UUID crate) {
        return query(session, owner, crate)
                .setLockMode(LockModeType.PESSIMISTIC_WRITE)
                .uniqueResultOptional();
    }

    private SelectionQuery<SQLCompartment> query(Session session, UUID owner, UUID crate) {
        return session.createSelectionQuery(
                        "FROM SQLCompartment row WHERE row.scope = :scope AND row.playerUuid = :owner"
                                + " AND row.base = :crate",
                        SQLCompartment.class)
                .setParameter("scope", this.scope)
                .setParameter("owner", owner.toString())
                .setParameter("crate", base(crate));
    }
}
