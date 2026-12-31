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
import static de.datenente.cyberente.servertest.TradeWorld.count;
import static de.datenente.cyberente.servertest.TradeWorld.is;

import de.datenente.cyberente.core.CyberEnteCore;
import de.datenente.cyberente.space.auction.AuctionConfig;
import de.datenente.cyberente.space.freight.BoxSize;
import de.datenente.cyberente.space.freight.Crate;
import de.datenente.cyberente.space.freight.FreightDatabase;
import de.datenente.cyberente.space.freight.FreightDatabase.PostResult;
import de.datenente.cyberente.space.freight.FreightDatabase.Registration;
import de.datenente.cyberente.space.freight.FreightDatabase.Removal;
import de.datenente.cyberente.space.freight.FreightDesk;
import de.datenente.cyberente.space.freight.FreightRows;
import de.datenente.cyberente.space.freight.Order;
import de.datenente.cyberente.space.freight.Posting;
import de.datenente.cyberente.space.freight.TripDatabase;
import de.datenente.cyberente.space.freight.TripDatabase.Acceptance;
import de.datenente.cyberente.space.payments.Cashier;
import de.datenente.cyberente.space.payments.Cashier.Outcome;
import de.datenente.cyberente.space.storage.StoredItems;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import org.jspecify.annotations.Nullable;

/** Loading crates and pickup orders with a real database: wages, races and what a crash leaves behind. */
final class FreightChecks {

    private static final int MAX_CRATES = 3;
    private static final int CARRIERS = 16;
    private static final long WAGE = 50;
    private static final int GOODS = 100;
    private static final Duration DURATION = Duration.ofHours(2);
    private static final int HOURS = 6;

    /** What a cargo box is in the storage does not matter here. */
    private static final Function<BoxSize, byte[]> BOX_ITEM =
            size -> StoredItems.write(new ItemStack[] {ItemStack.of(Material.PAPER, size == BoxSize.LARGE ? 2 : 1)});

    private static final AuctionConfig.Orders LIMITS =
            new AuctionConfig.Orders(MAX_CRATES, DURATION, List.of(), 1, 10_000);

    private final SpaceServerTest server;

    FreightChecks(SpaceServerTest server) {
        this.server = server;
    }

    /** What a server has in memory; a new one is as after a restart. */
    private record Yard(FreightDatabase crates, TripDatabase trips, FreightDesk desk, Cashier cashier) {

        static Yard of(TradeWorld world) {
            Cashier cashier = world.cashier(TradeWorld.SERVER_A);
            FreightRows rows = TradeWorld.rows(cashier);
            FreightDatabase crates =
                    new FreightDatabase(world.database, TradeWorld.SERVER_A, rows, LIMITS, world.clock);
            TripDatabase trips =
                    new TripDatabase(world.database, TradeWorld.SERVER_A, rows, LIMITS, world.clock, BOX_ITEM);
            FreightDesk desk = new FreightDesk(
                    JavaPlugin.getPlugin(CyberEnteCore.class).getTaskScheduler(),
                    world.messages,
                    crates,
                    trips,
                    carrier -> {},
                    box -> {},
                    cashier);
            return new Yard(crates, trips, desk, cashier);
        }

        Order order(UUID crate) throws Exception {
            return await(this.crates.look(crate)).orElseThrow().order();
        }
    }

    void database(TradeWorld world) {
        this.server.check("crates are counted and copies are found out", () -> registers(world));
        this.server.check("the wage of an order is paid first and comes back", () -> postsAndCancels(world));
        this.server.check("of many carriers one gets the order, and each only one", () -> carriersRace(world));
        this.server.check("goods and wage change hands once", () -> delivers(world));
        this.server.check("late carriers lose the order and nothing else", () -> late(world));
        this.server.check("the time the customer has chosen counts from accepting", () -> chosenTime(world));
        this.server.check("an order is finished after a crash", () -> crashes(world));
        this.server.check("cancelling, accepting and clearing at once", () -> everythingRaces(world));
        this.server.check("a crate that is gone gives its goods back", () -> clears(world));
    }

    private static Crate crate(UUID owner, int x) {
        return new Crate(UUID.randomUUID(), owner, "Owner", TradeWorld.BASE, x, 64, 0);
    }

    private static Crate full(TradeWorld world, Yard yard, UUID owner) throws Exception {
        Crate crate = crate(owner, 0);
        is(Registration.KNOWN, await(yard.crates().register(crate)));
        world.fill(owner, crate.id(), ItemStack.of(Material.IRON_ORE, 64), ItemStack.of(Material.IRON_ORE, 36));
        return crate;
    }

    private static Posting posting(Crate crate) {
        return posting(crate, null);
    }

    /** @param hours null as in an order from before customers chose the time */
    private static Posting posting(Crate crate, @Nullable Integer hours) {
        return new Posting(UUID.randomUUID(), crate.id(), crate.owner(), TradeWorld.BASE, WAGE, hours);
    }

    private static Order posted(Yard yard, Crate crate) throws Exception {
        FreightDesk.Posted posted = await(yard.desk().post(posting(crate)));
        is(PostResult.POSTED, posted.result());
        is(Outcome.PAID, posted.receipt().outcome());
        return yard.order(crate.id());
    }

    // region Crates
    private void registers(TradeWorld world) throws Exception {
        Yard yard = Yard.of(world);
        UUID owner = world.player(0);
        Crate first = crate(owner, 1);
        for (int i = 0; i < 2; i++) is(Registration.KNOWN, await(yard.crates().register(first)));
        Crate copy = new Crate(first.id(), owner, "Owner", TradeWorld.BASE, 9, 64, 0);
        is(Registration.COPY, await(yard.crates().register(copy)));
        for (int i = 1; i < MAX_CRATES; i++)
            is(Registration.KNOWN, await(yard.crates().register(crate(owner, i))));
        is(Registration.TOO_MANY, await(yard.crates().register(crate(owner, 5))));
        world.fill(owner, first.id(), ItemStack.of(Material.DIRT));
        is(Removal.NOT_EMPTY, await(yard.crates().remove(first.id())));
        world.fill(owner, first.id());
        is(Removal.REMOVED, await(yard.crates().remove(first.id())));
        // An old window must not open it any more
        is("removed!", world.lock(owner, first.id()));
        is(MAX_CRATES - 1, await(yard.crates().of(owner)).size(), "crates");
    }

    private void clears(TradeWorld world) throws Exception {
        Yard yard = Yard.of(world);
        UUID owner = world.player(WAGE);
        UUID carrier = world.player(0);
        Crate crate = full(world, yard, owner);
        Order order = posted(yard, crate);
        is(Acceptance.ACCEPTED, await(yard.trips().accept(order.id(), carrier, "Carrier")));
        is(Removal.NOT_EMPTY, await(yard.crates().remove(crate.id())));
        is(Removal.REMOVED, await(yard.crates().clear(crate.id(), TradeWorld.BASE)));
        await(yard.crates().clear(crate.id(), TradeWorld.BASE));
        await(yard.cashier().payOut());
        is(GOODS, world.items(owner), "goods");
        is(WAGE, world.balance(owner), "money of the owner");
        isTrue(!await(yard.trips().giveUp(order.id(), carrier)), "the carrier still has it");
        isTrue(await(yard.trips().of(carrier)).isEmpty(), "the carrier still has it");
        // The block is back after a crash
        is(Registration.KNOWN, await(yard.crates().register(crate)));
        is(0, world.inCrate(owner, crate.id()), "goods in the crate");
        is("null", world.lock(owner, crate.id()));
    }
    // endregion

    // region Orders
    private void postsAndCancels(TradeWorld world) throws Exception {
        Yard yard = Yard.of(world);
        UUID owner = world.player(WAGE);
        Crate crate = crate(owner, 0);
        await(yard.crates().register(crate));
        is(PostResult.EMPTY, await(yard.desk().post(posting(crate))).result());
        world.fill(owner, crate.id(), ItemStack.of(Material.IRON_ORE, 64), ItemStack.of(Material.IRON_ORE, 36));
        world.lock(owner, crate.id(), TradeWorld.SERVER_A);
        is(PostResult.IN_USE, await(yard.desk().post(posting(crate))).result());
        world.lock(owner, crate.id(), null);
        List<CompletableFuture<FreightDesk.Posted>> tries = new ArrayList<>();
        for (int i = 0; i < 5; i++) tries.add(yard.desk().post(posting(crate)));
        List<PostResult> results =
                awaitAll(tries).stream().map(FreightDesk.Posted::result).toList();
        is(1, count(results, PostResult.POSTED), "orders for one crate");
        is(0, world.balance(owner), "money after posting");
        is("sealed!", world.lock(owner, crate.id()));

        Order order = yard.order(crate.id());
        is(Acceptance.GONE, await(yard.trips().accept(order.id(), owner, "Owner")));
        awaitAll(List.of(yard.desk().cancel(order), yard.desk().cancel(order)));
        await(yard.cashier().payOut());
        eventually(() -> world.balance(owner) == WAGE, "no refund");
        is("null", world.lock(owner, crate.id()));
        is(GOODS, world.inCrate(owner, crate.id()), "goods in the crate");

        await(world.money.set(owner, WAGE - 1, "test"));
        is(Outcome.NOT_ENOUGH, await(yard.desk().post(posting(crate))).receipt().outcome());
        is("null", world.lock(owner, crate.id()));
        is(WAGE - 1, world.balance(owner), "money of the owner");
    }

    private void carriersRace(TradeWorld world) throws Exception {
        Yard yard = Yard.of(world);
        UUID owner = world.player(2 * WAGE);
        Order first = posted(yard, full(world, yard, owner));
        Order second = posted(yard, full(world, yard, owner));
        List<UUID> carriers = new ArrayList<>();
        List<CompletableFuture<Acceptance>> tries = new ArrayList<>();
        for (int i = 0; i < CARRIERS; i++) {
            UUID carrier = world.player(0);
            carriers.add(carrier);
            tries.add(yard.trips().accept(first.id(), carrier, "Carrier"));
        }
        is(1, count(awaitAll(tries), Acceptance.ACCEPTED), "carriers of one order");
        UUID chosen = yard.order(first.crate().id()).trip().carrier();
        is(Acceptance.BUSY, await(yard.trips().accept(second.id(), chosen, "Carrier")));
        isTrue(await(yard.trips().giveUp(first.id(), chosen)), "not given up");
        // One carrier for both at the same time
        List<Acceptance> both = awaitAll(List.of(
                yard.trips().accept(first.id(), chosen, "Carrier"),
                yard.trips().accept(second.id(), chosen, "Carrier")));
        is(1, count(both, Acceptance.ACCEPTED), "orders of one carrier");
    }

    private void delivers(TradeWorld world) throws Exception {
        Yard yard = Yard.of(world);
        UUID owner = world.player(WAGE);
        UUID carrier = world.player(0);
        UUID thief = world.player(0);
        UUID ship = UUID.randomUUID();
        Crate crate = full(world, yard, owner);
        Order order = posted(yard, crate);
        await(yard.trips().accept(order.id(), carrier, "Carrier"));
        isTrue(!await(yard.trips().deliver(order.id(), carrier, ship)), "delivered without loading");
        isTrue(!await(yard.trips().load(order.id(), thief, ship)), "loaded by somebody else");
        isTrue(await(yard.trips().load(order.id(), carrier, ship)), "not loaded");
        isTrue(!await(yard.trips().deliver(order.id(), carrier, UUID.randomUUID())), "delivered with another ship");
        isTrue(!await(yard.trips().deliver(order.id(), thief, ship)), "delivered by somebody else");
        is(
                GOODS,
                await(yard.crates().goods(crate)).stream()
                        .mapToInt(ItemStack::getAmount)
                        .sum(),
                "shown goods");
        // Again and again, while the customer wants it back
        List<CompletableFuture<Boolean>> tries = new ArrayList<>();
        for (int i = 0; i < 5; i++) tries.add(yard.trips().deliver(order.id(), carrier, ship));
        CompletableFuture<Boolean> cancelled = yard.desk().cancel(order);
        is(1, count(awaitAll(tries), true), "deliveries");
        isTrue(!await(cancelled), "cancelled on the way");
        awaitAll(List.of(yard.cashier().payOut(), Yard.of(world).cashier().payOut()));
        eventually(() -> world.balance(carrier) == WAGE, "no wage");
        is(0, world.balance(owner), "money of the owner");
        is(GOODS, world.items(owner), "goods of the owner");
        is(0, world.inCrate(owner, crate.id()), "goods in the crate");
        is("null", world.lock(owner, crate.id()));
        is(Removal.REMOVED, await(yard.crates().remove(crate.id())));
    }

    private void late(TradeWorld world) throws Exception {
        Yard yard = Yard.of(world);
        UUID owner = world.player(WAGE);
        UUID carrier = world.player(0);
        UUID ship = UUID.randomUUID();
        Crate crate = full(world, yard, owner);
        Order order = posted(yard, crate);
        await(yard.trips().accept(order.id(), carrier, "Carrier"));
        await(yard.trips().load(order.id(), carrier, ship));
        world.clock.forward(DURATION.minusSeconds(1));
        is(0, lateOnes(yard, carrier), "too early");
        world.clock.forward(Duration.ofSeconds(1));
        isTrue(!await(yard.trips().deliver(order.id(), carrier, ship)), "delivered too late");
        is(1, lateOnes(yard, carrier), "late carriers");
        isTrue(yard.order(crate.id()).trip() == null, "still on the way");
        is(GOODS, world.inCrate(owner, crate.id()), "goods in the crate");
        UUID next = world.player(0);
        is(Acceptance.ACCEPTED, await(yard.trips().accept(order.id(), next, "Next")));
        isTrue(!await(yard.trips().deliver(order.id(), next, ship)), "the old ship still has it");
    }

    private void chosenTime(TradeWorld world) throws Exception {
        Yard yard = Yard.of(world);
        UUID carrier = world.player(0);
        Crate crate = full(world, yard, world.player(WAGE));
        is(PostResult.POSTED, await(yard.desk().post(posting(crate, HOURS))).result());
        Order order = yard.order(crate.id());
        is(HOURS, order.hours(), "hours");
        world.clock.forward(Duration.ofHours(HOURS));
        is(Acceptance.ACCEPTED, await(yard.trips().accept(order.id(), carrier, "Carrier")));
        Instant deadline = yard.order(crate.id()).trip().deadline();
        world.clock.forward(Duration.ofHours(HOURS).minusSeconds(1));
        is(Acceptance.ACCEPTED, await(yard.trips().accept(order.id(), carrier, "Carrier")));
        is(deadline, yard.order(crate.id()).trip().deadline());
        is(0, lateOnes(yard, carrier), "too early");
        world.clock.forward(Duration.ofSeconds(1));
        is(1, lateOnes(yard, carrier), "late carriers");
    }

    private void crashes(TradeWorld world) throws Exception {
        Yard before = Yard.of(world);
        UUID owner = world.player(WAGE);
        UUID poor = world.player(0);
        Crate crate = full(world, before, owner);
        Crate other = full(world, before, poor);
        Posting paid = posting(crate);
        is(PostResult.POSTED, await(before.crates().post(paid)));
        is(PostResult.POSTED, await(before.crates().post(posting(other))));
        is(Removal.IN_USE, await(before.crates().clear(crate.id(), TradeWorld.BASE)));
        String key = "space:freight:post:" + paid.id() + ":" + owner;
        isTrue(await(world.money.withdraw(owner, WAGE, "pickup order", key)).isDone(), "not paid");
        Yard after = Yard.of(world);
        awaitAll(List.of(after.desk().goOn(), after.desk().goOn()));
        await(after.desk().goOn());
        is(0, world.balance(owner), "money of the owner");
        isTrue(after.order(crate.id()) != null, "the order is gone");
        isTrue(after.order(other.id()) == null, "an order nobody has paid");
        is("null", world.lock(poor, other.id()));
        // The crash was after the delivery and before the wage
        UUID carrier = world.player(0);
        UUID ship = UUID.randomUUID();
        await(after.trips().accept(paid.id(), carrier, "Carrier"));
        await(after.trips().load(paid.id(), carrier, ship));
        isTrue(await(after.trips().deliver(paid.id(), carrier, ship)), "not delivered");
        is(0, world.balance(carrier), "paid already");
        await(Yard.of(world).desk().goOn());
        is(WAGE, world.balance(carrier), "wage");
        is(GOODS, world.items(owner), "goods");
    }

    private void everythingRaces(TradeWorld world) throws Exception {
        Yard yard = Yard.of(world);
        for (int round = 0; round < 8; round++) {
            UUID owner = world.player(WAGE);
            UUID carrier = world.player(0);
            UUID ship = UUID.randomUUID();
            Crate crate = full(world, yard, owner);
            Order order = posted(yard, crate);
            CompletableFuture<?> trip = yard.trips()
                    .accept(order.id(), carrier, "Carrier")
                    .thenCompose(result -> yard.trips().load(order.id(), carrier, ship))
                    .thenCompose(isLoaded -> yard.trips().deliver(order.id(), carrier, ship));
            CompletableFuture<?> cancel = yard.desk().cancel(order);
            CompletableFuture<?> clear = yard.crates().clear(crate.id(), TradeWorld.BASE);
            CompletableFuture<?> sweep = yard.desk().goOn();
            for (CompletableFuture<?> one : List.of(trip, cancel, clear, sweep)) await(one);
            eventually(
                    () -> {
                        await(yard.cashier().payOut());
                        return world.balance(owner) + world.balance(carrier) == WAGE;
                    },
                    "the wage is not there once");
            is(GOODS, world.items(owner) + world.inCrate(owner, crate.id()), "goods");
        }
    }
    // endregion

    private static long lateOnes(Yard yard, UUID carrier) throws Exception {
        return await(yard.trips().freeLate()).stream()
                .filter(late -> late.carrier().equals(carrier))
                .count();
    }
}
