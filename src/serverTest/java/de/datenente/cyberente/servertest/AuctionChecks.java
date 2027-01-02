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
import de.datenente.cyberente.space.CyberEnteSpace;
import de.datenente.cyberente.space.auction.AuctionConfig;
import de.datenente.cyberente.space.auction.AuctionDatabase;
import de.datenente.cyberente.space.auction.AuctionHouse;
import de.datenente.cyberente.space.auction.Consignment;
import de.datenente.cyberente.space.auction.Offer;
import de.datenente.cyberente.space.auction.OfferQuery;
import de.datenente.cyberente.space.auction.OfferSort;
import de.datenente.cyberente.space.auction.Purchase;
import de.datenente.cyberente.space.features.Feature;
import de.datenente.cyberente.space.payments.Cashier;
import de.datenente.cyberente.space.payments.Cashier.Outcome;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

/** The auction house with a real database: many at once, two servers, and what a crash leaves behind. */
final class AuctionChecks {

    private static final int BUYERS = 20;
    static final int OFFERS = 10;
    static final long PRICE = 100;
    static final int FEE_PERCENT = 10;
    static final Duration DURATION = Duration.ofHours(5);

    private static final AuctionConfig.Offers LIMITS =
            new AuctionConfig.Offers(OFFERS, DURATION, 1, 10_000, FEE_PERCENT);

    private final SpaceServerTest server;

    AuctionChecks(SpaceServerTest server) {
        this.server = server;
    }

    /** One of two servers with the same database. */
    record Shop(AuctionDatabase database, AuctionHouse house, Cashier cashier) {

        static Shop of(SpaceServerTest server, TradeWorld world, String name) {
            Cashier cashier = world.cashier(name);
            AuctionDatabase database = new AuctionDatabase(
                    world.database, cashier.payouts(), TradeWorld.deliveries(), LIMITS, world.clock);
            AuctionHouse house = new AuctionHouse(
                    server.getLogger(),
                    JavaPlugin.getPlugin(CyberEnteCore.class).getTaskScheduler(),
                    world.messages,
                    database,
                    cashier);
            return new Shop(database, house, cashier);
        }
    }

    void switched() {
        this.server.check("/auction is off and is switched on and off", () -> {
            Path file = JavaPlugin.getPlugin(CyberEnteSpace.class)
                    .getDataFolder()
                    .toPath()
                    .resolve("auction.json");
            isTrue(Files.readString(file).contains("feePercent"), "auction.json is not complete");
            isTrue(!this.server.isUsable("auction"), "usable");
            this.server.space("enable auction");
            Thread.sleep(500);
            isTrue(!this.server.isUsable("auction"), "usable without the storage");
            this.server.space("enable storage");
            eventually(() -> this.server.isUsable("auction"), "still off");
            this.server.space("disable auction");
            eventually(() -> !this.server.isUsable("auction"), "still on");
            this.server.space("enable " + Feature.PICKUP_ORDERS.word());
            eventually(() -> this.server.isUsable("auction"), "off with pickup orders");
            this.server.space("disable " + Feature.PICKUP_ORDERS.word());
            this.server.space("disable storage");
        });
    }

    void database(TradeWorld world) {
        this.server.check("an offer is made once and one too many goes to the storage", () -> limits(world));
        this.server.check("offers are found, sorted and shown in pages", () -> searches(world));
        this.server.check("of many buyers on two servers one gets the item", () -> buyersRace(world));
        this.server.check("who cannot pay buys nothing and others can", () -> refuses(world));
        this.server.check("buying, taking back and expiring at once", () -> everythingRaces(world));
        this.server.check("a purchase is finished after a crash", () -> crashes(world));
        this.server.check("what nobody buys goes back", () -> expires(world));
        this.server.check("an admin removes an offer", () -> removes(world));
        new AuctionPackageChecks(this.server).run(world);
    }

    static UUID put(Shop shop, UUID seller, ItemStack item, long price) throws Exception {
        return put(shop, seller, List.of(item), price);
    }

    static UUID put(Shop shop, UUID seller, List<ItemStack> items, long price) throws Exception {
        Consignment consignment = Consignment.create(seller, "Seller", items, price, TradeWorld.BASE);
        isTrue(await(shop.database().put(consignment)), "not accepted");
        return consignment.id();
    }

    static Offer offer(Shop shop, UUID seller, UUID id) throws Exception {
        return await(shop.database().of(seller)).stream()
                .filter(offer -> offer.id().equals(id))
                .findFirst()
                .orElseThrow();
    }

    /** Of an offer that was never changed. */
    static Purchase purchase(UUID offer, UUID buyer, long price) {
        return new Purchase(UUID.randomUUID(), offer, 0, buyer, "Buyer", TradeWorld.BASE, price);
    }

    static Purchase purchase(Offer offer, UUID buyer) {
        return new Purchase(
                UUID.randomUUID(), offer.id(), offer.version(), buyer, "Buyer", TradeWorld.BASE, offer.price());
    }

    // region Offers
    private void limits(TradeWorld world) throws Exception {
        Shop shop = Shop.of(this.server, world, TradeWorld.SERVER_A);
        UUID seller = world.player(0);
        Consignment first =
                Consignment.create(seller, "Seller", List.of(ItemStack.of(Material.DIRT, 3)), 5, TradeWorld.BASE);
        List<CompletableFuture<Boolean>> again = new ArrayList<>();
        isTrue(await(shop.database().put(first)), "not accepted");
        for (int i = 0; i < 5; i++) again.add(shop.database().put(first));
        is(5, count(awaitAll(again), true), "accepted again");
        is(1, await(shop.database().of(seller)).size(), "offers");
        for (int i = 1; i < OFFERS; i++) put(shop, seller, ItemStack.of(Material.DIRT), 5);
        Consignment tooMany =
                Consignment.create(seller, "Seller", List.of(ItemStack.of(Material.STONE, 7)), 5, TradeWorld.BASE);
        isTrue(!await(shop.database().put(tooMany)), "one too many");
        isTrue(!await(shop.database().put(tooMany)), "one too many, again");
        is(7, world.items(seller), "in the storage");
        // Over, but handed in once more by an old file of the player
        isTrue(await(shop.database().withdraw(first.id(), seller)), "not taken back");
        isTrue(!await(shop.database().withdraw(first.id(), seller)), "taken back twice");
        await(shop.database().put(first));
        is(OFFERS - 1, await(shop.database().of(seller)).size(), "offers after an old file");
        is(10, world.items(seller), "in the storage");
    }

    private void searches(TradeWorld world) throws Exception {
        Shop shop = Shop.of(this.server, world, TradeWorld.SERVER_A);
        for (int i = 0; i < 2; i++) {
            UUID seller = world.player(0);
            for (int j = 0; j < OFFERS; j++) {
                put(shop, seller, ItemStack.of(Material.HEART_OF_THE_SEA, 1 + j), 1000 - 10L * j);
            }
        }
        UUID other = world.player(0);
        ItemStack named = ItemStack.of(Material.STICK);
        named.editMeta(meta -> meta.displayName(Component.text("Z\u00E4uberstab 100%")));
        put(shop, other, named, 42);
        OfferQuery kind = OfferQuery.ofKind("minecraft:heart_of_the_sea");
        for (OfferSort sort : OfferSort.values()) {
            OfferQuery query = new OfferQuery(kind.kind(), null, sort, 0);
            AuctionDatabase.Page first = await(shop.database().page(query));
            AuctionDatabase.Page second = await(shop.database().page(new OfferQuery(kind.kind(), null, sort, 1)));
            isTrue(first.hasMore() && !second.hasMore(), "pages by " + sort);
            List<Offer> all = new ArrayList<>(first.offers());
            all.addAll(second.offers());
            is(20, all.stream().map(Offer::id).distinct().count(), "offers by " + sort);
            if (sort == OfferSort.CHEAPEST) is(910, all.getFirst().price(), "cheapest");
            if (sort == OfferSort.DEAREST) is(1000, all.getFirst().price(), "dearest");
            if (sort == OfferSort.CHEAPEST_EACH)
                is(10, all.getFirst().items().getFirst().getAmount(), "cheapest each");
        }
        is(
                20,
                await(shop.database().page(OfferQuery.search("Heart of")))
                                .offers()
                                .size()
                        + 6L,
                "found by name");
        is(
                1,
                await(shop.database().page(OfferQuery.search("z\u00E4uberstab 100%")))
                        .offers()
                        .size(),
                "own name");
        is(0, await(shop.database().page(OfferQuery.search("z%b"))).offers().size(), "found by a wildcard");
    }

    private void expires(TradeWorld world) throws Exception {
        Shop shop = Shop.of(this.server, world, TradeWorld.SERVER_A);
        UUID seller = world.player(0);
        UUID buyer = world.player(PRICE);
        UUID id = put(shop, seller, ItemStack.of(Material.DIAMOND, 9), PRICE);
        Offer offer = offer(shop, seller, id);
        world.clock.forward(DURATION.minusSeconds(1));
        await(shop.house().goOn());
        is(0, world.items(seller), "too early");
        world.clock.forward(Duration.ofSeconds(1));
        is(
                Outcome.GONE,
                await(shop.house().buy(purchase(id, buyer, PRICE), offer)).outcome());
        awaitAll(List.of(
                shop.house().goOn(),
                Shop.of(this.server, world, TradeWorld.SERVER_B).house().goOn()));
        is(9, world.items(seller), "back in the storage");
        is(PRICE, world.balance(buyer), "money of the buyer");
    }

    private void removes(TradeWorld world) throws Exception {
        Shop shop = Shop.of(this.server, world, TradeWorld.SERVER_A);
        UUID seller = world.player(0);
        UUID id = put(shop, seller, ItemStack.of(Material.DIAMOND, 4), PRICE);
        isTrue(!await(shop.database().withdraw(id, UUID.randomUUID())), "taken back by somebody else");
        isTrue(await(shop.database().remove(id)), "not removed");
        isTrue(!await(shop.database().remove(id)), "removed twice");
        is(4, world.items(seller), "back in the storage");
    }
    // endregion

    // region Buying
    private void buyersRace(TradeWorld world) throws Exception {
        Shop a = Shop.of(this.server, world, TradeWorld.SERVER_A);
        Shop b = Shop.of(this.server, world, TradeWorld.SERVER_B);
        UUID seller = world.player(0);
        UUID id = put(a, seller, ItemStack.of(Material.DIAMOND, 12), PRICE);
        Offer offer = offer(a, seller, id);
        List<UUID> buyers = new ArrayList<>();
        for (int i = 0; i < BUYERS; i++) buyers.add(world.player(PRICE));
        List<CompletableFuture<Outcome>> tries = new ArrayList<>();
        for (int i = 0; i < BUYERS; i++) {
            Shop shop = i % 2 == 0 ? a : b;
            tries.add(
                    shop.house().buy(purchase(id, buyers.get(i), PRICE), offer).thenApply(Cashier.Receipt::outcome));
        }
        List<Outcome> outcomes = awaitAll(tries);
        is(1, count(outcomes, Outcome.PAID), "bought");
        is(BUYERS - 1, count(outcomes, Outcome.GONE), "too late");
        int items = 0;
        long left = 0;
        for (UUID buyer : buyers) {
            items += world.items(buyer);
            left += world.balance(buyer);
        }
        is(12, items, "items of the buyers");
        is(PRICE * (BUYERS - 1), left, "money of the buyers");
        await(a.cashier().payOut());
        eventually(() -> world.balance(seller) == PRICE - FEE_PERCENT, "the seller is not paid");
        awaitAll(List.of(a.cashier().payOut(), b.cashier().payOut(), a.house().goOn()));
        is(PRICE - FEE_PERCENT, world.balance(seller), "money of the seller");
        is(0, world.items(seller), "items of the seller");
    }

    private void refuses(TradeWorld world) throws Exception {
        Shop shop = Shop.of(this.server, world, TradeWorld.SERVER_A);
        UUID seller = world.player(PRICE);
        UUID poor = world.player(PRICE - 1);
        UUID rich = world.player(PRICE);
        UUID id = put(shop, seller, ItemStack.of(Material.DIAMOND), PRICE);
        Offer offer = offer(shop, seller, id);
        is(
                Outcome.GONE,
                await(shop.house().buy(purchase(id, seller, PRICE), offer)).outcome());
        is(Outcome.GONE, await(shop.house().buy(purchase(id, rich, 1), offer)).outcome());
        is(
                Outcome.NOT_ENOUGH,
                await(shop.house().buy(purchase(id, poor, PRICE), offer)).outcome());
        is(PRICE - 1, world.balance(poor), "money of the poor");
        is(
                Outcome.PAID,
                await(shop.house().buy(purchase(id, rich, PRICE), offer)).outcome());
        is(1, world.items(rich), "items");
    }

    private void everythingRaces(TradeWorld world) throws Exception {
        Shop a = Shop.of(this.server, world, TradeWorld.SERVER_A);
        Shop b = Shop.of(this.server, world, TradeWorld.SERVER_B);
        UUID seller = world.player(0);
        UUID buyer = world.player(PRICE * OFFERS);
        List<UUID> ids = new ArrayList<>();
        for (int i = 0; i < OFFERS; i++) ids.add(put(a, seller, ItemStack.of(Material.DIAMOND), PRICE));
        List<Offer> offers = await(a.database().of(seller));
        world.clock.forward(DURATION.minusMillis(1));
        List<CompletableFuture<?>> all = new ArrayList<>();
        for (Offer offer : offers) {
            all.add(a.house().buy(purchase(offer.id(), buyer, PRICE), offer));
            all.add(b.house().buy(purchase(offer.id(), buyer, PRICE), offer));
            all.add(b.database().withdraw(offer.id(), seller));
            all.add(a.database().remove(offer.id()));
        }
        world.clock.forward(Duration.ofMillis(1));
        all.add(a.house().goOn());
        all.add(b.house().goOn());
        for (CompletableFuture<?> one : all) await(one);
        await(a.house().goOn());
        await(a.cashier().payOut());
        long sold = world.items(buyer);
        is(OFFERS, sold + world.items(seller), "items");
        is(PRICE * (OFFERS - sold), world.balance(buyer), "money of the buyer");
        eventually(() -> world.balance(seller) == sold * (PRICE - FEE_PERCENT), "the seller is not paid");
    }

    /** Between the steps nothing is running any more: a new house has to go on. */
    private void crashes(TradeWorld world) throws Exception {
        Shop before = Shop.of(this.server, world, TradeWorld.SERVER_A);
        UUID seller = world.player(0);
        UUID buyer = world.player(PRICE);
        UUID poor = world.player(0);
        UUID reserved = put(before, seller, ItemStack.of(Material.DIAMOND, 2), PRICE);
        UUID refused = put(before, seller, ItemStack.of(Material.EMERALD, 3), PRICE);
        Purchase paid = purchase(reserved, buyer, PRICE);
        isTrue(await(before.database().reserve(paid)), "not reserved");
        isTrue(await(before.database().reserve(purchase(refused, poor, PRICE))), "not reserved");
        isTrue(!await(before.database().reserve(purchase(reserved, poor, PRICE))), "reserved twice");
        isTrue(!await(before.database().withdraw(reserved, seller)), "taken back while it is paid");
        world.clock.forward(DURATION);
        await(before.database().expire());
        is(0, world.items(seller), "expired while it is paid");

        // Another server leaves it alone
        await(Shop.of(this.server, world, TradeWorld.SERVER_B).house().goOn());
        is(0, world.items(buyer), "finished by the wrong server");
        // The crash was after the payment
        isTrue(
                await(world.money.withdraw(
                                buyer, PRICE, "auction purchase", "space:auction:buy:" + paid.id() + ":" + buyer))
                        .isDone(),
                "not paid");
        is(0, world.balance(buyer), "money of the buyer");
        Shop after = Shop.of(this.server, world, TradeWorld.SERVER_A);
        awaitAll(List.of(after.house().goOn(), after.house().goOn()));
        await(after.house().goOn());
        is(2, world.items(buyer), "items of the buyer");
        is(0, world.balance(buyer), "paid twice");
        // Free again and by now over
        is(3, world.items(seller), "items of the seller");
        is(0, world.items(poor), "items of the poor");
        await(after.cashier().payOut());
        is(PRICE - FEE_PERCENT, world.balance(seller), "money of the seller");
    }
    // endregion
}
