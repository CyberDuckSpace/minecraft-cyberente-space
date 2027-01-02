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
package de.datenente.cyberente.servertest;

import static de.datenente.cyberente.servertest.ServerTestPlugin.await;
import static de.datenente.cyberente.servertest.ServerTestPlugin.isTrue;

import de.datenente.cyberente.core.CyberEnteCore;
import de.datenente.cyberente.hibernate.PluginDatabase;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.money.MoneyService;
import de.datenente.cyberente.space.CyberEnteSpace;
import de.datenente.cyberente.space.auction.AuctionConfig;
import de.datenente.cyberente.space.auction.SQLOffer;
import de.datenente.cyberente.space.auction.SQLOfferChange;
import de.datenente.cyberente.space.freight.FreightRows;
import de.datenente.cyberente.space.freight.SQLCargoBox;
import de.datenente.cyberente.space.freight.SQLCrate;
import de.datenente.cyberente.space.freight.SQLOrder;
import de.datenente.cyberente.space.payments.Cashier;
import de.datenente.cyberente.space.payments.Payouts;
import de.datenente.cyberente.space.payments.SQLPayout;
import de.datenente.cyberente.space.shop.SQLSale;
import de.datenente.cyberente.space.shop.SQLSaleDay;
import de.datenente.cyberente.space.stakes.SQLStake;
import de.datenente.cyberente.space.stationchest.SQLChestPayment;
import de.datenente.cyberente.space.stationchest.SQLChestTrade;
import de.datenente.cyberente.space.stationchest.SQLStationChest;
import de.datenente.cyberente.space.storage.CrateStorage;
import de.datenente.cyberente.space.storage.Deliveries;
import de.datenente.cyberente.space.storage.SQLCompartment;
import de.datenente.cyberente.space.storage.SQLDelivery;
import de.datenente.cyberente.space.storage.StoredItems;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import org.hibernate.Session;

/** Players who only exist in the database, with their money and storages, and a clock that can be moved. */
final class TradeWorld {

    static final String SERVER_A = "test-a";
    static final String SERVER_B = "test-b";
    static final String BASE = "minecraft:test_moon";

    /** Key of {@code bank} and {@code space} of both test servers: as if they were in one group (ADR-074). */
    static final String SCOPE = "group:servertest";

    /** As in the file of the plugin. */
    static final AuctionConfig.Refunds REFUNDS =
            new AuctionConfig.Refunds(new AuctionConfig.Share(1, 2), new AuctionConfig.Share(1, 3));

    final PluginDatabase database;
    final MoneyService money;
    final Messages messages;
    final TestClock clock = new TestClock();

    private final List<UUID> players = new ArrayList<>();

    TradeWorld(SpaceServerTest server) {
        CyberEnteCore core = JavaPlugin.getPlugin(CyberEnteCore.class);
        this.database = core.getDatabases()
                .openFor(
                        server,
                        SQLOffer.class,
                        SQLOfferChange.class,
                        SQLPayout.class,
                        SQLCrate.class,
                        SQLCargoBox.class,
                        SQLOrder.class,
                        SQLCompartment.class,
                        SQLDelivery.class,
                        SQLSale.class,
                        SQLSaleDay.class,
                        SQLStationChest.class,
                        SQLChestTrade.class,
                        SQLChestPayment.class,
                        SQLStake.class);
        this.money = core.getMoney().orElseThrow();
        this.messages = new Messages(CyberEnteSpace.class, server.getLogger(), null, core.getMessages());
        this.messages.load();
    }

    /** Starts now and only goes on when told. */
    static final class TestClock extends Clock {
        private volatile Instant now = Instant.now();

        void forward(Duration time) {
            this.now = this.now.plus(time);
        }

        @Override
        public Instant instant() {
            return this.now;
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }
    }

    Cashier cashier(String server) {
        return new Cashier(new Payouts(this.database, server, SCOPE), () -> Optional.of(this.money));
    }

    static Deliveries deliveries() {
        return new Deliveries(SCOPE);
    }

    /** With the wages of this cashier. */
    static FreightRows rows(Cashier cashier) {
        return new FreightRows(SCOPE, new CrateStorage(SCOPE, deliveries()), deliveries(), cashier.payouts());
    }

    UUID player(long money) throws Exception {
        UUID player = UUID.randomUUID();
        await(this.money.set(player, money, "test"));
        this.players.add(player);
        return player;
    }

    long balance(UUID player) throws Exception {
        return await(this.money.balance(player));
    }

    /** Of all players this world has made. */
    long balances() throws Exception {
        long sum = 0;
        for (UUID player : this.players) sum += balance(player);
        return sum;
    }

    /** What is in the storages of a player, delivered or put in, without crates. */
    int items(UUID player) throws Exception {
        return await(this.database.supplyAsync("count items", session -> {
            int amount = 0;
            for (SQLDelivery row : session.createSelectionQuery(
                            "FROM SQLDelivery row WHERE row.scope = :scope AND row.playerUuid = :player"
                                    + " AND row.items IS NOT NULL",
                            SQLDelivery.class)
                    .setParameter("scope", SCOPE)
                    .setParameter("player", player.toString())
                    .list()) {
                amount += amount(StoredItems.list(row.getItems()));
            }
            return amount;
        }));
    }

    private static int amount(List<ItemStack> items) {
        return items.stream().mapToInt(ItemStack::getAmount).sum();
    }

    /** Puts something into a crate, as if its owner had done it. */
    void fill(UUID owner, UUID crate, ItemStack... items) throws Exception {
        await(this.database.supplyAsync("fill a crate", session -> {
            SQLCompartment row = compartment(session, owner, crate);
            if (row == null) {
                row = new SQLCompartment();
                row.setScope(SCOPE);
                row.setPlayerUuid(owner.toString());
                row.setBase("crate:" + crate);
                row.setCompartment(1);
                session.persist(row);
            }
            row.setContents(StoredItems.write(items));
            row.setStacks(items.length);
            row.setVersion(row.getVersion() + 1);
            return null;
        }));
    }

    /** Who has the crate open: a server, a seal or nobody. */
    String lock(UUID owner, UUID crate) throws Exception {
        return await(this.database.supplyAsync(
                "look at a crate",
                session -> String.valueOf(compartment(session, owner, crate).getLockServer())));
    }

    void lock(UUID owner, UUID crate, String server) throws Exception {
        await(this.database.supplyAsync("open a crate", session -> {
            compartment(session, owner, crate).setLockServer(server);
            return null;
        }));
    }

    int inCrate(UUID owner, UUID crate) throws Exception {
        return await(this.database.supplyAsync("look into a crate", session -> {
            SQLCompartment row = compartment(session, owner, crate);
            return row == null ? 0 : amount(StoredItems.list(row.getContents()));
        }));
    }

    private static SQLCompartment compartment(Session session, UUID owner, UUID crate) {
        return session.createSelectionQuery(
                        "FROM SQLCompartment row WHERE row.scope = :scope AND row.playerUuid = :owner"
                                + " AND row.base = :base",
                        SQLCompartment.class)
                .setParameter("scope", SCOPE)
                .setParameter("owner", owner.toString())
                .setParameter("base", "crate:" + crate)
                .uniqueResult();
    }

    static <T> List<T> awaitAll(Collection<CompletableFuture<T>> all) throws Exception {
        List<T> results = new ArrayList<>();
        for (CompletableFuture<T> one : all) results.add(await(one));
        return results;
    }

    static void is(long expected, long actual, String what) {
        isTrue(expected == actual, what + ": " + actual + " instead of " + expected);
    }

    static <T> void is(T expected, T actual) {
        isTrue(expected.equals(actual), actual + " instead of " + expected);
    }

    static <T> long count(List<T> all, T wanted) {
        return all.stream().filter(wanted::equals).count();
    }
}
