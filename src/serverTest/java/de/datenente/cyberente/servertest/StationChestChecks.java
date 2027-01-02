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
import static de.datenente.cyberente.servertest.ServerTestPlugin.eventually;
import static de.datenente.cyberente.servertest.ServerTestPlugin.isTrue;
import static de.datenente.cyberente.servertest.TradeWorld.awaitAll;
import static de.datenente.cyberente.servertest.TradeWorld.is;

import de.datenente.cyberente.space.features.Feature;
import de.datenente.cyberente.space.payments.Cashier;
import de.datenente.cyberente.space.stationchest.ChestDatabase;
import de.datenente.cyberente.space.stationchest.ChestOrder;
import de.datenente.cyberente.space.stationchest.ChestOrder.Kind;
import de.datenente.cyberente.space.stationchest.ChestRefunds;
import de.datenente.cyberente.space.stationchest.ChestResult;
import de.datenente.cyberente.space.stationchest.ChestResult.Answer;
import de.datenente.cyberente.space.stationchest.ChestView;
import de.datenente.cyberente.space.stationchest.HistoryEntry;
import de.datenente.cyberente.space.stationchest.PageKey;
import de.datenente.cyberente.space.stationchest.StationChest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.TextDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

/** The chest all players of a station share, used from two servers at once. Its window: {@link StationChestWindowChecks}. */
final class StationChestChecks {

    private static final int PLAYERS = 20;
    private static final int STACK = 64;
    private static final long START = 1000;
    private static final long PAID = 123;
    private static final int OLD_SLOTS = 27;
    private static final int OLD_VERSION = 5;

    /** More than every station has now. */
    private static final int EXTRA_PAGE = 8;

    private static final String REASON = "space station chest";

    /** See StorageRoom: the one for all on the moon, from the middle of the station. */
    private static final int[] MOON_CHEST = {9, 18};

    private final SpaceServerTest server;

    StationChestChecks(SpaceServerTest server) {
        this.server = server;
    }

    void database(TradeWorld world) {
        this.server.check("a trade with a station chest happens once", () -> once(world));
        this.server.check("many players on two servers use one station chest", () -> race(world));
        this.server.check("a station chest from before grows and keeps what is in it", () -> grows(world));
        this.server.check("what was being paid for a station chest comes back once", () -> refunds(world));
    }

    /** Another one for each check, they stay in the database. */
    private static PageKey page() {
        return new PageKey("test:" + UUID.randomUUID(), 1);
    }

    private static ChestDatabase chest(TradeWorld world, String server) {
        return new ChestDatabase(world.database, server, TradeWorld.SCOPE, world.clock);
    }

    private static ChestOrder order(PageKey page, Kind kind, int slot, ItemStack item) {
        return new ChestOrder(UUID.randomUUID(), "test", page, kind, slot, item);
    }

    private static int amount(List<ItemStack> items) {
        return items.stream().mapToInt(ItemStack::getAmount).sum();
    }

    private static int inside(ChestDatabase chest, PageKey page) throws Exception {
        return amount(Arrays.stream(await(chest.view(page)).orElseThrow().items())
                .filter(Objects::nonNull)
                .toList());
    }

    private void once(TradeWorld world) throws Exception {
        ChestDatabase chest = chest(world, TradeWorld.SERVER_A);
        PageKey page = page();
        UUID player = UUID.randomUUID();
        ChestOrder put = order(page, Kind.PUT, 0, ItemStack.of(Material.DIAMOND, 10));
        for (ChestResult result :
                awaitAll(List.of(chest.trade(player, "Player", put), chest.trade(player, "Player", put)))) {
            is(0, amount(result.items()), "comes back");
        }
        is(10, inside(chest, page), "inside");
        ChestOrder take = order(page, Kind.TAKE, 0, ItemStack.of(Material.DIAMOND, 4));
        is(4, amount(await(chest.trade(player, "Player", take)).items()), "taken");
        is(4, amount(await(chest.trade(player, "Player", take)).items()), "said again");
        is(6, inside(chest, page), "left");
        ChestOrder other = order(page, Kind.TAKE, 0, ItemStack.of(Material.DIRT, 1));
        isTrue(await(chest.trade(player, "Player", other)).answer() == Answer.CHANGED, "took something else");
        List<HistoryEntry> history = await(chest.history(page.base()));
        is(2, history.size(), "entries in the history");
        isTrue(history.getFirst().isTaken() && history.getFirst().amount() == 4, "wrong history");
        long version = await(chest.view(page)).orElseThrow().version();
        isTrue(await(chest.newer(page, version)).isEmpty(), "news without a change");
        isTrue(await(chest.newer(page, version - 1)).isPresent(), "no news after a change");
    }

    /** All put in a stack each, then all reach for the same ones. */
    private void race(TradeWorld world) throws Exception {
        List<ChestDatabase> servers = List.of(chest(world, TradeWorld.SERVER_A), chest(world, TradeWorld.SERVER_B));
        PageKey page = page();
        List<CompletableFuture<ChestResult>> all = new ArrayList<>();
        for (int i = 0; i < PLAYERS; i++) {
            ChestOrder put = order(page, Kind.PUT, 0, ItemStack.of(Material.DIAMOND, STACK));
            all.add(servers.get(i % 2).trade(UUID.randomUUID(), "Player" + i, put));
        }
        for (ChestResult result : awaitAll(all)) is(0, amount(result.items()), "comes back");
        is(PLAYERS * STACK, inside(servers.getFirst(), page), "inside");
        all.clear();
        for (int i = 0; i < PLAYERS; i++) {
            ChestOrder take = order(page, Kind.TAKE, i % 4, ItemStack.of(Material.DIAMOND, STACK / 2));
            all.add(servers.get(i % 2).trade(UUID.randomUUID(), "Player" + i, take));
        }
        int taken = 0;
        for (ChestResult result : awaitAll(all)) taken += amount(result.items());
        is(4 * STACK, taken, "taken");
        is((PLAYERS - 4) * STACK, inside(servers.getLast(), page), "left");
    }

    // region From before the room was free
    private static CompletableFuture<Integer> write(TradeWorld world, String sql, Map<String, Object> values) {
        return world.database.supplyAsync("write what was there before", session -> {
            var query = session.createNativeMutationQuery(sql);
            values.forEach(query::setParameter);
            return query.executeUpdate();
        });
    }

    private static <T> T read(TradeWorld world, String sql, String key, Class<T> type) throws Exception {
        return await(world.database.supplyAsync(
                "read what is there",
                session -> session.createNativeQuery(sql, type)
                        .setParameter("key", key)
                        .getSingleResult()));
    }

    private static ItemStack[] full(int slots) {
        ItemStack[] items = new ItemStack[slots];
        for (int slot = 0; slot < slots; slot++) items[slot] = ItemStack.of(Material.DIAMOND, slot + 1);
        ItemStack named = ItemStack.of(Material.NETHERITE_SWORD);
        named.editMeta(meta -> meta.customName(Component.text("Old")));
        items[slots / 2] = named;
        return items;
    }

    private static void oldPage(TradeWorld world, PageKey page, ItemStack[] items, long paid) throws Exception {
        await(write(
                world,
                "INSERT INTO space_station_chest (scope, base, pageNumber, slots, contents, stacks, version, paid)"
                        + " VALUES (:scope, :base, :number, :slots, :contents, :slots, :version, :paid)",
                Map.of(
                        "scope",
                        TradeWorld.SCOPE,
                        "base",
                        page.base(),
                        "number",
                        page.number(),
                        "slots",
                        items.length,
                        "contents",
                        ItemStack.serializeItemsAsBytes(items),
                        "version",
                        OLD_VERSION,
                        "paid",
                        paid)));
    }

    /** While both servers look into it. */
    private void grows(TradeWorld world) throws Exception {
        ChestDatabase a = chest(world, TradeWorld.SERVER_A);
        ChestDatabase b = chest(world, TradeWorld.SERVER_B);
        PageKey first = page();
        PageKey extra = new PageKey(first.base(), EXTRA_PAGE);
        ItemStack[] before = full(OLD_SLOTS);
        ItemStack[] more = full(StationChest.SLOTS);
        oldPage(world, first, before, PAID);
        oldPage(world, extra, more, 0);
        List<CompletableFuture<Optional<ChestView>>> views = new ArrayList<>();
        for (int i = 0; i < PLAYERS; i++) {
            for (int number = 1; number <= StationChest.PAGES; number++) {
                views.add((i % 2 == 0 ? a : b).view(new PageKey(first.base(), number)));
            }
        }
        for (Optional<ChestView> view : awaitAll(views)) {
            is(StationChest.SLOTS, view.orElseThrow().items().length, "slots");
        }
        ChestView now = await(b.newer(first, OLD_VERSION)).orElseThrow();
        is(OLD_VERSION + 1, now.version(), "version, it grows once");
        isTrue(Arrays.equals(Arrays.copyOf(before, StationChest.SLOTS), now.items()), "other items than before");
        isTrue(Arrays.equals(more, await(a.view(extra)).orElseThrow().items()), "the extra page has changed");
        isTrue(await(a.view(new PageKey(first.base(), EXTRA_PAGE + 1))).isEmpty(), "a page nobody has");
        StationChest chest = await(a.look(first.base()));
        is(StationChest.PAGES + 1, chest.pages().size(), "pages");
        is(OLD_SLOTS, chest.pages().get(1).used(), "used");
        String paid = "SELECT paid FROM space_station_chest WHERE scope = '" + TradeWorld.SCOPE
                + "' AND base = :key AND pageNumber = 1";
        is(PAID, read(world, paid, first.base(), Long.class), "recorded money");

        ChestOrder put = order(first, Kind.PUT, 0, ItemStack.of(Material.DIRT, STACK));
        is(0, amount(await(b.trade(UUID.randomUUID(), "Player", put)).items()), "comes back");
        isTrue(await(a.view(first)).orElseThrow().items()[OLD_SLOTS].getType() == Material.DIRT, "not in a new slot");
    }

    private static String payment(TradeWorld world, UUID player, String server, String state) throws Exception {
        String key = "space:station-chest:" + UUID.randomUUID() + ":" + player;
        await(write(
                world,
                "INSERT INTO space_station_chest_payments (payKey, base, playerUuid, amount, server, state)"
                        + " VALUES (:key, 'test:refund', :player, :amount, :server, :state)",
                Map.of(
                        "key", key,
                        "player", player.toString(),
                        "amount", PAID,
                        "server", server,
                        "state", state)));
        return key;
    }

    private static String state(TradeWorld world, String key) throws Exception {
        return read(
                world,
                "SELECT CAST(state AS CHAR) FROM space_station_chest_payments WHERE payKey = :key",
                key,
                String.class);
    }

    private void refunds(TradeWorld world) throws Exception {
        Cashier cashier = world.cashier(TradeWorld.SERVER_A);
        ChestRefunds refunds = new ChestRefunds(this.server.getLogger(), world.database, TradeWorld.SERVER_A, cashier);
        UUID booked = world.player(START);
        UUID notBooked = world.player(START);
        UUID poor = world.player(1);
        UUID done = world.player(START);
        UUID elsewhere = world.player(START);
        String bookedKey = payment(world, booked, TradeWorld.SERVER_A, "OPEN");
        await(world.money.withdraw(booked, PAID, REASON, bookedKey));
        is(START - PAID, world.balance(booked), "money before");
        String notBookedKey = payment(world, notBooked, TradeWorld.SERVER_A, "OPEN");
        String poorKey = payment(world, poor, TradeWorld.SERVER_A, "OPEN");
        String doneKey = payment(world, done, TradeWorld.SERVER_A, "PAID");
        String elsewhereKey = payment(world, elsewhere, TradeWorld.SERVER_B, "OPEN");

        // Twice at the same time, and once more
        awaitAll(List.of(refunds.goOn(), refunds.goOn()));
        isTrue(await(refunds.goOn()), "something is still open");
        await(cashier.payOut());
        eventually(() -> world.balance(booked) == START, "the money did not come back");
        eventually(() -> world.balance(notBooked) == START, "money is missing without a reason");
        is(1, world.balance(poor), "money of the poor one");
        is(START, world.balance(done), "money for what the station has got");
        for (String key : List.of(bookedKey, notBookedKey, poorKey)) is("REFUSED", state(world, key));
        is("PAID", state(world, doneKey));
        is("OPEN", state(world, elsewhereKey));
    }
    // endregion

    // region Text above the chest
    void stations(String moon) {
        this.server.check("the station chest has its text while it is there and switched on", () -> label(moon));
        if (!ServerTestPlugin.DATABASE) return;
        this.server.check(
                "a player comes to the station chest",
                () -> new StationChestWindowChecks(this.server, chest(moon)).run());
    }

    private Location chest(String name) throws Exception {
        World world = this.server.onServer(() -> SpaceServerTest.world(name));
        int[] middle = this.server.onServer(() -> world.getPersistentDataContainer()
                .get(new NamespacedKey("cyberente", "moon_station"), PersistentDataType.INTEGER_ARRAY));
        return new Location(world, middle[0] + MOON_CHEST[0], middle[1] + 1, middle[2] + MOON_CHEST[1]);
    }

    private void label(String name) throws Exception {
        Location chest = chest(name);
        load(chest, true);
        this.server.space("enable storage");
        this.server.space("enable " + Feature.STATION_CHEST.word());
        try {
            eventually(() -> labels(chest) == 1, "no text");
            Thread.sleep(3000);
            is(1, labels(chest), "texts after a while");
            BlockData before = this.server.at(chest, () -> chest.getBlock().getBlockData());
            set(chest, Material.AIR.createBlockData());
            eventually(() -> labels(chest) == 0, "the text stays without the chest");
            set(chest, before);
            eventually(() -> labels(chest) == 1, "no text for the new chest");
            this.server.space("disable " + Feature.STATION_CHEST.word());
            eventually(() -> labels(chest) == 0, "the text stays although it is off");
        } finally {
            this.server.space("disable " + Feature.STATION_CHEST.word());
            this.server.space("disable storage");
            load(chest, false);
        }
    }

    private void load(Location place, boolean isForced) throws Exception {
        this.server.onServer(() -> {
            place.getWorld().setChunkForceLoaded(place.getBlockX() >> 4, place.getBlockZ() >> 4, isForced);
            return true;
        });
    }

    private int labels(Location chest) throws Exception {
        return this.server.at(
                chest, () -> chest.getNearbyEntitiesByType(TextDisplay.class, 2).size());
    }

    private void set(Location place, BlockData data) throws Exception {
        this.server.at(place, () -> {
            place.getBlock().setBlockData(data, false);
            return true;
        });
    }
    // endregion
}
