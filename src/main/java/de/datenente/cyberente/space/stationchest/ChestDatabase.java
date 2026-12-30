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
package de.datenente.cyberente.space.stationchest;

import de.datenente.cyberente.hibernate.PluginDatabase;
import de.datenente.cyberente.space.stationchest.ChestResult.Answer;
import de.datenente.cyberente.space.stationchest.PageContents.Change;
import de.datenente.cyberente.space.stationchest.StationChest.Page;
import de.datenente.cyberente.space.storage.StoredItems;
import de.datenente.cyberente.utils.hibernate.HibernateConnection;
import de.datenente.cyberente.utils.hibernate.HibernateDatabase;
import jakarta.persistence.LockModeType;
import java.time.Clock;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.gson.GsonComponentSerializer;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.hibernate.Session;
import org.hibernate.query.SelectionQuery;
import org.jspecify.annotations.Nullable;

/** The {@link ChestBook} in the database. Each order locks its page first, so all servers wait for each other. */
public final class ChestDatabase implements HibernateDatabase, ChestBook {

    static final int MAX_NAME = 1000;

    private static final int MAX_HISTORY = 200;

    private final PluginDatabase database;
    private final String server;

    /** Key of the chests of this server or group (ADR-074). */
    private final String scope;

    private final Clock clock;

    /**
     * @param server the id of this server in the database
     * @param scope from {@code DataScopes}, for {@code space}
     */
    public ChestDatabase(PluginDatabase database, String server, String scope, Clock clock) {
        this.database = database;
        this.server = server;
        this.scope = scope;
        this.clock = clock;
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
    public CompletableFuture<StationChest> look(String base) {
        return supplyAsync("look into the chest of " + base, session -> {
            Map<Integer, Page> pages = new HashMap<>();
            List<Object[]> rows = session.createSelectionQuery(
                            "SELECT row.pageNumber, row.stacks, row.slots FROM SQLStationChest row"
                                    + " WHERE row.scope = :scope AND row.base = :base",
                            Object[].class)
                    .setParameter("scope", this.scope)
                    .setParameter("base", base)
                    .list();
            for (Object[] row : rows) {
                pages.put((Integer) row[0], new Page((Integer) row[1], (Integer) row[2]));
            }
            return StationChest.of(pages);
        });
    }

    /** @return empty if the page is not there */
    public CompletableFuture<Optional<ChestView>> view(PageKey key) {
        return supplyAsync("open the chest of " + key.base(), session -> {
            create(session, key);
            return query(session, key).uniqueResultOptional().map(ChestDatabase::view);
        });
    }

    /** @return empty if it is still the same */
    public CompletableFuture<Optional<ChestView>> newer(PageKey key, long version) {
        return supplyAsync(
                "look for changes in the chest of " + key.base(),
                session -> session.createSelectionQuery(
                                "FROM SQLStationChest row WHERE row.scope = :scope AND row.base = :base"
                                        + " AND row.pageNumber = :number AND row.version > :version",
                                SQLStationChest.class)
                        .setParameter("scope", this.scope)
                        .setParameter("base", key.base())
                        .setParameter("number", key.number())
                        .setParameter("version", version)
                        .uniqueResultOptional()
                        .map(ChestDatabase::view));
    }

    private static ChestView view(SQLStationChest row) {
        return new ChestView(row.getVersion(), items(row));
    }

    /** The newest first. */
    public CompletableFuture<List<HistoryEntry>> history(String base) {
        return supplyAsync(
                "read the history of the chest of " + base,
                session -> session
                        .createSelectionQuery(
                                "SELECT row.tradeTime, row.playerName, row.isTaken, row.amount, row.itemType, row.itemName"
                                        + " FROM SQLChestTrade row WHERE row.scope = :scope AND row.base = :base"
                                        + " ORDER BY row.id DESC",
                                Object[].class)
                        .setParameter("scope", this.scope)
                        .setParameter("base", base)
                        .setMaxResults(MAX_HISTORY)
                        .list()
                        .stream()
                        .map(ChestDatabase::entry)
                        .toList());
    }

    private static HistoryEntry entry(Object[] row) {
        Material type = Objects.requireNonNullElse(Material.matchMaterial((String) row[4]), Material.PAPER);
        Component name = row[5] == null
                ? Component.translatable(type.getItemTranslationKey())
                : GsonComponentSerializer.gson().deserialize((String) row[5]);
        Instant time = Instant.ofEpochMilli((Long) row[0]);
        return new HistoryEntry(time, (String) row[1], (Boolean) row[2], (Integer) row[3], type, name);
    }
    // endregion

    // region Trading
    @Override
    public CompletableFuture<ChestResult> trade(UUID player, String name, ChestOrder order) {
        return supplyAsync("trade with the chest of " + order.page().base(), session -> {
            create(session, order.page());
            SQLStationChest row = lock(session, order.page()).orElseThrow();
            // Only now: another try with this order may have waited for the page as well
            Optional<SQLChestTrade> known = known(session, order.id());
            if (known.isPresent()) {
                return new ChestResult(Answer.DONE, StoredItems.list(known.get().getItems()), null);
            }
            PageContents contents;
            try {
                contents = new PageContents(items(row));
            } catch (StoredItems.UnreadableException ex) {
                return new ChestResult(Answer.UNREADABLE, unchanged(order), null);
            }
            Change change = contents.apply(order);
            if (change.moved() > 0) {
                row.setContents(StoredItems.write(contents.slots()));
                row.setStacks(StoredItems.stacks(contents.slots()));
                row.setVersion(row.getVersion() + 1);
                forgetAnswers(session, player);
                session.persist(logged(player, name, order, change));
            }
            return new ChestResult(change.answer(), change.items(), new ChestView(row.getVersion(), contents.slots()));
        });
    }

    /** What the player gets if nothing happens: what he wanted to put in. */
    private static List<ItemStack> unchanged(ChestOrder order) {
        return order.kind() == ChestOrder.Kind.PUT ? List.of(order.item()) : List.of();
    }

    /** With his next order in the file of the player the ones before are no longer there, so nobody asks for them. */
    private void forgetAnswers(Session session, UUID player) {
        session.createMutationQuery("UPDATE SQLChestTrade row SET row.items = NULL"
                        + " WHERE row.scope = :scope AND row.playerUuid = :player AND row.server = :server"
                        + " AND row.items IS NOT NULL")
                .setParameter("scope", this.scope)
                .setParameter("player", player.toString())
                .setParameter("server", this.server)
                .executeUpdate();
    }

    private SQLChestTrade logged(UUID player, String name, ChestOrder order, Change change) {
        SQLChestTrade trade = new SQLChestTrade();
        trade.setScope(this.scope);
        trade.setTradeId(order.id().toString());
        trade.setServer(this.server);
        trade.setBase(order.page().base());
        trade.setPageNumber(order.page().number());
        trade.setPlayerUuid(player.toString());
        trade.setPlayerName(name);
        trade.setTradeTime(this.clock.millis());
        trade.setTaken(order.kind() == ChestOrder.Kind.TAKE);
        trade.setItemType(order.item().getType().getKey().asString());
        trade.setItemName(name(order.item()));
        trade.setAmount(change.moved());
        if (!change.items().isEmpty()) {
            trade.setItems(StoredItems.write(change.items().toArray(ItemStack[]::new)));
        }
        return trade;
    }

    private static @Nullable String name(ItemStack item) {
        if (!item.hasItemMeta()) return null;
        String name = GsonComponentSerializer.gson().serialize(item.effectiveName());
        return name.length() > MAX_NAME ? null : name;
    }

    private Optional<SQLChestTrade> known(Session session, UUID id) {
        return session.createSelectionQuery(
                        "FROM SQLChestTrade row WHERE row.scope = :scope AND row.tradeId = :id", SQLChestTrade.class)
                .setParameter("scope", this.scope)
                .setParameter("id", id.toString())
                .uniqueResultOptional();
    }
    // endregion

    // region Rows
    /**
     * The free pages are there as soon as somebody needs them. One from before, which had fewer slots, gets the others and
     * counts as changed, so whoever looks into it on another server sees them. What lies in it is not touched. Can be done
     * again and by several servers at once: it is one step of the database.
     */
    private void create(Session session, PageKey key) {
        if (!StationChest.isFree(key.number())) return;
        // From the left to the right: the version still sees the slots from before
        session.createNativeMutationQuery("INSERT INTO " + SQLStationChest.TABLE
                        + " (scope, base, pageNumber, slots, stacks, version, paid)"
                        + " VALUES (:scope, :base, :number, :slots, 0, 0, 0)"
                        + " ON DUPLICATE KEY UPDATE version = version + IF(slots < :slots, 1, 0),"
                        + " slots = GREATEST(slots, :slots)")
                .setParameter("scope", this.scope)
                .setParameter("base", key.base())
                .setParameter("number", key.number())
                .setParameter("slots", StationChest.SLOTS)
                .executeUpdate();
    }

    private SelectionQuery<SQLStationChest> query(Session session, PageKey key) {
        return session.createSelectionQuery(
                        "FROM SQLStationChest row WHERE row.scope = :scope AND row.base = :base"
                                + " AND row.pageNumber = :number",
                        SQLStationChest.class)
                .setParameter("scope", this.scope)
                .setParameter("base", key.base())
                .setParameter("number", key.number());
    }

    /** Until the end of the transaction. */
    private Optional<SQLStationChest> lock(Session session, PageKey key) {
        return query(session, key).setLockMode(LockModeType.PESSIMISTIC_WRITE).uniqueResultOptional();
    }

    private static @Nullable ItemStack[] items(SQLStationChest row) {
        return StoredItems.read(row.getContents(), row.getSlots());
    }
    // endregion
}
