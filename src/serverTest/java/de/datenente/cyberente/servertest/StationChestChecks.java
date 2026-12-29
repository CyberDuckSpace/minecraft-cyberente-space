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
import static de.datenente.cyberente.servertest.TradeWorld.awaitAll;
import static de.datenente.cyberente.servertest.TradeWorld.is;

import de.datenente.cyberente.core.CyberEnteCore;
import de.datenente.cyberente.space.payments.Cashier;
import de.datenente.cyberente.space.payments.Cashier.Outcome;
import de.datenente.cyberente.space.payments.Cashier.Receipt;
import de.datenente.cyberente.space.stationchest.ChestDatabase;
import de.datenente.cyberente.space.stationchest.ChestFunds;
import de.datenente.cyberente.space.stationchest.ChestOrder;
import de.datenente.cyberente.space.stationchest.ChestOrder.Kind;
import de.datenente.cyberente.space.stationchest.ChestPayment;
import de.datenente.cyberente.space.stationchest.ChestPayments;
import de.datenente.cyberente.space.stationchest.ChestResult;
import de.datenente.cyberente.space.stationchest.ChestResult.Answer;
import de.datenente.cyberente.space.stationchest.HistoryEntry;
import de.datenente.cyberente.space.stationchest.PageKey;
import de.datenente.cyberente.space.stationchest.StationChest;
import de.datenente.cyberente.space.storage.Growth;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

/** The chest all players of a station share, used from two servers at once. The windows need players. */
final class StationChestChecks {

    private static final int PLAYERS = 20;
    private static final int STACK = 64;
    private static final long START = 1000;
    private static final long ROW_PRICE = 100;
    private static final long PAGE_PRICE = 300;
    private static final Growth GROWTH = new Growth(List.of(ROW_PRICE, ROW_PRICE, ROW_PRICE), List.of(PAGE_PRICE), 2);

    /** All rows and the second page. */
    private static final long ALL = 3 * ROW_PRICE + PAGE_PRICE;

    private final SpaceServerTest server;

    StationChestChecks(SpaceServerTest server) {
        this.server = server;
    }

    void database(TradeWorld world) {
        this.server.check("a trade with a station chest happens once", () -> once(world));
        this.server.check("many players on two servers use one station chest", () -> race(world));
        this.server.check("all pay for a station chest and too much comes back", () -> pays(world));
    }

    /** Another one for each check, they stay in the database. */
    private static PageKey page() {
        return new PageKey("test:" + UUID.randomUUID(), 1);
    }

    private static ChestDatabase chest(TradeWorld world, String server) {
        return new ChestDatabase(world.database, server, world.clock);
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

    private static ChestPayments payments(TradeWorld world, String server, Cashier cashier) {
        ChestFunds funds = new ChestFunds(world.database, server, GROWTH);
        return new ChestPayments(JavaPlugin.getPlugin(CyberEnteCore.class).getTaskScheduler(), funds, cashier);
    }

    private void pays(TradeWorld world) throws Exception {
        String base = page().base();
        Cashier cashier = world.cashier(TradeWorld.SERVER_A);
        ChestPayments here = payments(world, TradeWorld.SERVER_A, cashier);
        ChestPayments there = payments(world, TradeWorld.SERVER_B, cashier);
        UUID one = world.player(START);
        UUID two = world.player(START);
        ChestPayment first = ChestPayment.of(base, one, ROW_PRICE / 2);
        isTrue(await(here.pay(first)).outcome() == Outcome.PAID, "not paid");
        isTrue(await(here.pay(first)).outcome() == Outcome.GONE, "paid twice");
        StationChest chest = await(chest(world, TradeWorld.SERVER_B).look(base));
        is(ROW_PRICE / 2, chest.paid(), "paid");
        is(Growth.FIRST_SLOTS, chest.pages().get(1).slots(), "slots before");
        // Both pay everything at the same time
        for (Receipt receipt : awaitAll(
                List.of(here.pay(ChestPayment.of(base, one, ALL)), there.pay(ChestPayment.of(base, two, ALL))))) {
            isTrue(receipt.outcome() == Outcome.PAID, "not paid: " + receipt.outcome());
        }
        await(cashier.payOut());
        await(world.cashier(TradeWorld.SERVER_B).payOut());
        chest = await(chest(world, TradeWorld.SERVER_A).look(base));
        is(2, chest.pages().size(), "pages");
        is(Growth.FULL, chest.pages().get(1).slots(), "slots of the first page");
        is(0, chest.paid(), "left over");
        is(2 * START - ALL, world.balance(one) + world.balance(two), "money left");
        UUID poor = world.player(1);
        Receipt refused = await(here.pay(ChestPayment.of(page().base(), poor, ROW_PRICE)));
        isTrue(refused.outcome() == Outcome.NOT_ENOUGH, "paid without money");
        is(1, world.balance(poor), "money of the poor one");
    }
}
