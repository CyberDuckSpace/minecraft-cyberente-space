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

import de.datenente.cyberente.space.auction.AuctionConfig;
import de.datenente.cyberente.space.freight.BoxDatabase;
import de.datenente.cyberente.space.freight.BoxDatabase.Placing;
import de.datenente.cyberente.space.freight.BoxDatabase.Result;
import de.datenente.cyberente.space.freight.BoxDatabase.Step;
import de.datenente.cyberente.space.freight.BoxPlace;
import de.datenente.cyberente.space.freight.BoxSize;
import de.datenente.cyberente.space.freight.BoxState;
import de.datenente.cyberente.space.freight.CargoBox;
import de.datenente.cyberente.space.freight.Crate;
import de.datenente.cyberente.space.freight.FreightDatabase;
import de.datenente.cyberente.space.freight.FreightDatabase.PostResult;
import de.datenente.cyberente.space.freight.FreightDatabase.Registration;
import de.datenente.cyberente.space.freight.FreightRows;
import de.datenente.cyberente.space.freight.Posting;
import de.datenente.cyberente.space.freight.TripDatabase;
import de.datenente.cyberente.space.freight.TripDatabase.Acceptance;
import de.datenente.cyberente.space.payments.Cashier;
import de.datenente.cyberente.space.storage.StoredItems;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

/** Cargo boxes in a real database: every box and its content is in one place, whoever wants it at the same moment. */
final class CargoChecks {

    private static final int MAX_BOXES = 3;
    private static final int RACERS = 6;
    private static final int GOODS = 100;
    private static final long WAGE = 50;
    private static final Duration DURATION = Duration.ofHours(2);
    private static final AuctionConfig.Orders LIMITS =
            new AuctionConfig.Orders(MAX_BOXES, DURATION, List.of(), 1, 10_000);

    /** One item, so that a box in the storage can be counted. */
    private static final Function<BoxSize, byte[]> BOX_ITEM =
            size -> StoredItems.write(new ItemStack[] {ItemStack.of(Material.PAPER)});

    private final SpaceServerTest server;

    CargoChecks(SpaceServerTest server) {
        this.server = server;
    }

    /** What a server has. */
    private record Yard(BoxDatabase boxes, FreightDatabase crates, TripDatabase trips, Cashier cashier) {

        static Yard of(TradeWorld world, String server) {
            Cashier cashier = world.cashier(server);
            FreightRows rows = TradeWorld.rows(cashier);
            return new Yard(
                    new BoxDatabase(world.database, server, rows, MAX_BOXES, world.clock),
                    new FreightDatabase(world.database, server, rows, LIMITS, world.clock),
                    new TripDatabase(world.database, server, rows, LIMITS, world.clock, BOX_ITEM),
                    cashier);
        }

        CargoBox look(UUID box) throws Exception {
            return await(this.boxes.look(box)).orElseThrow();
        }

        Result place(UUID box, UUID owner, BoxSize size) throws Exception {
            return await(this.boxes.place(new Placing(box, owner, "Owner", size, at(0))))
                    .result();
        }

        /** Posts an order that is paid. */
        UUID post(UUID box, UUID owner) throws Exception {
            Posting posting = new Posting(UUID.randomUUID(), box, owner, TradeWorld.BASE, WAGE, null);
            is(PostResult.POSTED, await(this.crates.post(posting)));
            await(this.crates.finish(posting));
            return posting.id();
        }
    }

    void database(TradeWorld world) {
        this.server.check("a cargo box is placed and packed once", () -> placesAndPacks(world));
        this.server.check("nobody has more cargo boxes than allowed", () -> limits(world));
        this.server.check("a ship never has more boxes than berths", () -> berths(world));
        this.server.check("a box is in one ship, whoever loads it", () -> twoShips(world));
        this.server.check("the content of a box reaches the storage once", () -> brings(world));
        this.server.check("a sealed box belongs to its carrier", () -> seals(world));
        this.server.check("a delivered box is paid once and comes back empty", () -> delivers(world));
        this.server.check("a failed order brings box, goods and wage back", () -> fails(world));
        this.server.check("a loading crate becomes a box with its order", () -> converts(world));
        this.server.check("everything at once with a cargo box", () -> races(world));
    }

    private static BoxPlace at(double x) {
        return new BoxPlace(TradeWorld.BASE, x + 0.5, 64, 0.5, 90);
    }

    private static List<Result> results(List<CompletableFuture<Step>> steps) throws Exception {
        return awaitAll(steps).stream().map(Step::result).toList();
    }

    private static UUID full(TradeWorld world, Yard yard, UUID owner) throws Exception {
        UUID box = UUID.randomUUID();
        is(Result.DONE, yard.place(box, owner, BoxSize.SMALL));
        world.fill(owner, box, ItemStack.of(Material.IRON_ORE, 64), ItemStack.of(Material.IRON_ORE, 36));
        return box;
    }

    // region Item and box
    private void placesAndPacks(TradeWorld world) throws Exception {
        Yard yard = Yard.of(world, TradeWorld.SERVER_A);
        UUID owner = world.player(0);
        UUID box = UUID.randomUUID();
        // Asked again after a crash
        for (int i = 0; i < 3; i++) is(Result.DONE, yard.place(box, owner, BoxSize.SMALL));
        is(1, await(yard.boxes().of(owner)).size(), "boxes");
        world.fill(owner, box, ItemStack.of(Material.DIRT));
        is(Result.NOT_EMPTY, await(yard.boxes().pack(box, UUID.randomUUID())).result());
        world.fill(owner, box);
        world.lock(owner, box, TradeWorld.SERVER_B);
        is(Result.IN_USE, await(yard.boxes().pack(box, UUID.randomUUID())).result());
        world.lock(owner, box, null);
        List<CompletableFuture<Step>> tries = new ArrayList<>();
        List<UUID> trades = new ArrayList<>();
        for (int i = 0; i < RACERS; i++) {
            trades.add(UUID.randomUUID());
            tries.add(yard.boxes().pack(box, trades.getLast()));
        }
        List<Result> results = results(tries);
        is(1, count(results, Result.DONE), "items of one box");
        UUID winner = trades.get(results.indexOf(Result.DONE));
        is(Result.DONE, await(yard.boxes().pack(box, winner)).result());
        // The old trade of placing is asked again much later
        is(Result.DONE, yard.place(box, owner, BoxSize.SMALL));
        is(BoxState.GONE, yard.look(box).state());
    }

    private void limits(TradeWorld world) throws Exception {
        Yard yard = Yard.of(world, TradeWorld.SERVER_A);
        UUID owner = world.player(0);
        for (int i = 0; i < MAX_BOXES; i++) is(Result.DONE, yard.place(UUID.randomUUID(), owner, BoxSize.LARGE));
        is(Result.TOO_MANY, yard.place(UUID.randomUUID(), owner, BoxSize.LARGE));
        is(MAX_BOXES, await(yard.boxes().of(owner)).size(), "boxes");
    }
    // endregion

    // region Ships
    private void berths(TradeWorld world) throws Exception {
        Yard yard = Yard.of(world, TradeWorld.SERVER_A);
        UUID ship = UUID.randomUUID();
        UUID carrier = world.player(0);
        List<CompletableFuture<Step>> tries = new ArrayList<>();
        for (int i = 0; i < RACERS; i++) {
            UUID box = full(world, yard, world.player(0));
            tries.add(yard.boxes().load(box, ship, 2, carrier));
        }
        List<Result> results = results(tries);
        is(2, count(results, Result.DONE), "boxes in the ship");
        is(RACERS - 2, count(results, Result.FULL), "boxes outside");
        List<CargoBox> aboard = await(yard.boxes().aboard(ship));
        is(2, aboard.size(), "boxes the ship finds");
        // It flies to the other server and lets one out
        Yard other = Yard.of(world, TradeWorld.SERVER_B);
        UUID first = aboard.getFirst().id();
        is(Result.DONE, await(other.boxes().unload(first, ship, at(5))).result());
        is(Result.GONE, await(yard.boxes().unload(first, ship, at(6))).result());
        is(TradeWorld.SERVER_B, other.look(first).server());
        is(at(5), other.look(first).place());
        is(1, await(yard.boxes().aboard(ship)).size(), "boxes in the ship");
        is(Result.GONE, await(yard.boxes().move(first, at(7), carrier)).result());
    }

    private void twoShips(TradeWorld world) throws Exception {
        Yard yard = Yard.of(world, TradeWorld.SERVER_A);
        UUID owner = world.player(0);
        UUID box = full(world, yard, owner);
        List<UUID> ships = List.of(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID());
        List<CompletableFuture<Step>> tries = new ArrayList<>();
        for (UUID ship : ships) tries.add(yard.boxes().load(box, ship, 4, owner));
        is(1, count(results(tries), Result.DONE), "ships with the box");
        UUID ship = yard.look(box).ship();
        is(Result.DONE, await(yard.boxes().load(box, ship, 4, owner)).result());
        is(Result.GONE, await(yard.boxes().pack(box, UUID.randomUUID())).result());
        is(GOODS, world.inCrate(owner, box), "goods in the box");
    }

    private void brings(TradeWorld world) throws Exception {
        Yard yard = Yard.of(world, TradeWorld.SERVER_A);
        UUID owner = world.player(0);
        UUID box = full(world, yard, owner);
        UUID ship = UUID.randomUUID();
        await(yard.boxes().load(box, ship, 4, owner));
        is(Result.DONE, await(yard.boxes().aim(box, ship, TradeWorld.BASE)).result());
        is(TradeWorld.BASE, yard.look(box).target());
        world.lock(owner, box, TradeWorld.SERVER_B);
        is(Result.IN_USE, await(yard.boxes().bring(box, TradeWorld.BASE)).result());
        world.lock(owner, box, null);
        List<CompletableFuture<Step>> tries = new ArrayList<>();
        for (int i = 0; i < RACERS; i++) tries.add(yard.boxes().bring(box, TradeWorld.BASE));
        awaitAll(tries);
        is(GOODS, world.items(owner), "goods in the storage");
        is(0, world.inCrate(owner, box), "goods in the box");
        isTrue(yard.look(box).target() == null, "it still wants to go there");
        is(BoxState.ABOARD, yard.look(box).state());
        // Lost with the ship: box and content come back
        long seen = yard.look(box).version();
        List<CompletableFuture<Step>> rescues = new ArrayList<>();
        for (int i = 0; i < RACERS; i++) {
            rescues.add(yard.boxes().clear(box, seen, TradeWorld.BASE, BOX_ITEM.apply(BoxSize.SMALL)));
        }
        is(1, count(results(rescues), Result.DONE), "rescues");
        is(GOODS + 1, world.items(owner), "goods and the box in the storage");
    }
    // endregion

    // region Orders
    private void seals(TradeWorld world) throws Exception {
        Yard yard = Yard.of(world, TradeWorld.SERVER_A);
        UUID owner = world.player(0);
        UUID carrier = world.player(0);
        UUID box = full(world, yard, owner);
        UUID order = yard.post(box, owner);
        UUID ship = UUID.randomUUID();
        for (UUID player : List.of(owner, carrier)) {
            is(Result.SEALED, await(yard.boxes().move(box, at(3), player)).result());
            is(Result.SEALED, await(yard.boxes().load(box, ship, 4, player)).result());
        }
        is(Acceptance.ACCEPTED, await(yard.trips().accept(order, carrier, "Carrier")));
        is(Result.SEALED, await(yard.boxes().move(box, at(3), owner)).result());
        is(Result.DONE, await(yard.boxes().move(box, at(3), carrier)).result());
        is(Result.DONE, await(yard.boxes().load(box, ship, 4, carrier)).result());
        is(Result.SEALED, await(yard.boxes().unload(box, ship, at(4))).result());
        is(Result.SEALED, await(yard.boxes().bring(box, TradeWorld.BASE)).result());
        is(ship, await(yard.trips().of(carrier)).orElseThrow().trip().ship());
    }

    private void delivers(TradeWorld world) throws Exception {
        Yard yard = Yard.of(world, TradeWorld.SERVER_A);
        UUID owner = world.player(0);
        UUID carrier = world.player(0);
        UUID box = full(world, yard, owner);
        UUID order = yard.post(box, owner);
        UUID ship = UUID.randomUUID();
        await(yard.trips().accept(order, carrier, "Carrier"));
        await(yard.boxes().load(box, ship, 4, carrier));
        isTrue(!await(yard.trips().deliver(order, carrier, null)), "delivered without its ship");
        List<CompletableFuture<Boolean>> tries = new ArrayList<>();
        for (int i = 0; i < RACERS; i++) tries.add(yard.trips().deliver(order, carrier, ship));
        is(1, count(awaitAll(tries), true), "deliveries");
        await(yard.cashier().payOut());
        eventually(() -> world.balance(carrier) == WAGE, "no wage");
        is(GOODS + 1, world.items(owner), "goods and the empty box");
        is(BoxState.GONE, yard.look(box).state());
        isTrue(await(yard.boxes().aboard(ship)).isEmpty(), "still in the ship");
    }

    private void fails(TradeWorld world) throws Exception {
        Yard yard = Yard.of(world, TradeWorld.SERVER_A);
        for (boolean isLate : new boolean[] {true, false}) {
            UUID owner = world.player(0);
            UUID carrier = world.player(0);
            UUID box = full(world, yard, owner);
            BoxPlace home = yard.look(box).place();
            UUID order = yard.post(box, owner);
            UUID ship = UUID.randomUUID();
            await(yard.trips().accept(order, carrier, "Carrier"));
            await(yard.boxes().move(box, at(9), carrier));
            await(yard.boxes().load(box, ship, 4, carrier));
            if (isLate) {
                world.clock.forward(DURATION);
                isTrue(!await(yard.trips().deliver(order, carrier, ship)), "delivered too late");
                awaitAll(List.of(yard.trips().freeLate(), yard.trips().freeLate()));
            } else isTrue(await(yard.trips().giveUp(order, carrier)), "not given up");
            await(yard.cashier().payOut());
            eventually(() -> world.balance(owner) == WAGE, "no refund");
            CargoBox back = yard.look(box);
            is(BoxState.STANDING, back.state());
            is(home, back.place());
            isTrue(!back.isSealed(), "still sealed");
            is("null", world.lock(owner, box));
            is(GOODS, world.inCrate(owner, box), "goods in the box");
            isTrue(await(yard.boxes().aboard(ship)).isEmpty(), "still in the ship");
        }
    }

    private void converts(TradeWorld world) throws Exception {
        Yard yard = Yard.of(world, TradeWorld.SERVER_A);
        UUID owner = world.player(0);
        Crate crate = new Crate(UUID.randomUUID(), owner, "Owner", TradeWorld.BASE, 4, 64, 4);
        is(Registration.KNOWN, await(yard.crates().register(crate)));
        world.fill(owner, crate.id(), ItemStack.of(Material.IRON_ORE, 64), ItemStack.of(Material.IRON_ORE, 36));
        UUID order = yard.post(crate.id(), owner);
        List<CompletableFuture<Step>> tries = new ArrayList<>();
        for (int i = 0; i < RACERS; i++) tries.add(yard.boxes().convert(crate));
        is(RACERS, count(results(tries), Result.DONE), "conversions");
        CargoBox box = yard.look(crate.id());
        is(BoxSize.LARGE, box.size());
        is(order, box.order().id());
        is(GOODS, world.inCrate(owner, crate.id()), "goods in the box");
        // The block is only left over
        is(Registration.BOX, await(yard.crates().register(crate)));
        isTrue(
                await(yard.boxes().blocks()).stream()
                        .noneMatch(found -> found.id().equals(crate.id())),
                "still a block");
    }

    /** Whatever wins: goods and boxes are there once, and the wage has one owner. */
    private void races(TradeWorld world) throws Exception {
        Yard yard = Yard.of(world, TradeWorld.SERVER_A);
        for (int seed = 0; seed < 20; seed++) {
            Random random = new Random(seed);
            UUID owner = world.player(0);
            UUID carrier = world.player(0);
            UUID box = full(world, yard, owner);
            boolean hasOrder = random.nextBoolean();
            UUID order = hasOrder ? yard.post(box, owner) : UUID.randomUUID();
            if (hasOrder) await(yard.trips().accept(order, carrier, "Carrier"));
            UUID mover = hasOrder ? carrier : owner;
            UUID ship = UUID.randomUUID();
            List<CompletableFuture<?>> all = new ArrayList<>();
            for (int step = 0; step < 12; step++) {
                all.add(
                        switch (random.nextInt(9)) {
                            case 0 -> yard.boxes().load(box, ship, 2, mover);
                            case 1 -> yard.boxes().unload(box, ship, at(2));
                            case 2 -> yard.boxes().move(box, at(3), mover);
                            case 3 -> yard.boxes().bring(box, TradeWorld.BASE);
                            case 4 -> yard.boxes().clear(box, 1, TradeWorld.BASE, BOX_ITEM.apply(BoxSize.SMALL));
                            case 5 -> yard.trips().giveUp(order, carrier);
                            case 6 -> yard.trips().deliver(order, carrier, ship);
                            case 7 -> yard.trips().deliver(order, carrier, null);
                            default -> yard.boxes().aim(box, ship, TradeWorld.BASE);
                        });
            }
            for (CompletableFuture<?> one : all) await(one);
            await(yard.cashier().payOut());
            boolean isGone = yard.look(box).state() == BoxState.GONE;
            is(GOODS + (isGone ? 1 : 0), world.items(owner) + world.inCrate(owner, box), "goods and box, seed " + seed);
            boolean isOpen = yard.look(box).isSealed();
            long paid = world.balance(owner) + world.balance(carrier);
            is(hasOrder && !isOpen ? WAGE : 0, paid, "wage, seed " + seed);
        }
    }
    // endregion
}
