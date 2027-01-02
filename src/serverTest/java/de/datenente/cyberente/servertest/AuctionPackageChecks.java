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

import static de.datenente.cyberente.servertest.AuctionChecks.DURATION;
import static de.datenente.cyberente.servertest.AuctionChecks.FEE_PERCENT;
import static de.datenente.cyberente.servertest.AuctionChecks.OFFERS;
import static de.datenente.cyberente.servertest.AuctionChecks.PRICE;
import static de.datenente.cyberente.servertest.AuctionChecks.offer;
import static de.datenente.cyberente.servertest.AuctionChecks.purchase;
import static de.datenente.cyberente.servertest.AuctionChecks.put;
import static de.datenente.cyberente.servertest.ServerTestPlugin.await;
import static de.datenente.cyberente.servertest.ServerTestPlugin.eventually;
import static de.datenente.cyberente.servertest.ServerTestPlugin.isTrue;
import static de.datenente.cyberente.servertest.TradeWorld.awaitAll;
import static de.datenente.cyberente.servertest.TradeWorld.count;
import static de.datenente.cyberente.servertest.TradeWorld.is;

import de.datenente.cyberente.servertest.AuctionChecks.Shop;
import de.datenente.cyberente.space.auction.Offer;
import de.datenente.cyberente.space.auction.OfferChange;
import de.datenente.cyberente.space.auction.OfferQuery;
import de.datenente.cyberente.space.payments.Cashier;
import de.datenente.cyberente.space.payments.Cashier.Outcome;
import de.datenente.cyberente.space.storage.StoredItems;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

/** Offers with several items and what sellers change, with a real database. */
final class AuctionPackageChecks {

    private final SpaceServerTest server;

    AuctionPackageChecks(SpaceServerTest server) {
        this.server = server;
    }

    void run(TradeWorld world) {
        this.server.check("a package is found by all it has and sold as a whole", () -> packages(world));
        this.server.check("an offer from before packages is still sold", () -> oldOffers(world));
        this.server.check("a seller puts in, takes out and changes the price", () -> changes(world));
        this.server.check("a change and a purchase at once: nobody pays for something else", () -> changesRace(world));
    }

    private static List<UUID> found(Shop shop, OfferQuery query) throws Exception {
        return await(shop.database().page(query)).offers().stream()
                .map(Offer::id)
                .toList();
    }

    private void packages(TradeWorld world) throws Exception {
        Shop shop = Shop.of(this.server, world, TradeWorld.SERVER_A);
        UUID seller = world.player(0);
        UUID buyer = world.player(PRICE);
        ItemStack named = ItemStack.of(Material.CARROT_ON_A_STICK);
        named.editMeta(meta -> meta.customName(Component.text("Paketangel")));
        UUID single = put(shop, seller, ItemStack.of(Material.NAUTILUS_SHELL), 90);
        UUID mixed = put(
                shop,
                seller,
                List.of(
                        ItemStack.of(Material.NAUTILUS_SHELL, 60),
                        ItemStack.of(Material.ECHO_SHARD, 2),
                        ItemStack.of(Material.ECHO_SHARD, 1),
                        named),
                PRICE);
        is(List.of(mixed), found(shop, OfferQuery.ofKind("minecraft:echo_shard")));
        is(List.of(mixed), found(shop, OfferQuery.search("echo sh")));
        is(List.of(mixed), found(shop, OfferQuery.search("paketangel")));
        is(List.of(), found(shop, OfferQuery.ofKind("minecraft:echo")));
        // 90 for one is more than 100 for 64, but different things have no price for one
        is(List.of(single, mixed), found(shop, OfferQuery.ofKind("minecraft:nautilus_shell")));

        Offer offer = offer(shop, seller, mixed);
        is(4, offer.items().size(), "stacks");
        is(Outcome.PAID, await(shop.house().buy(purchase(offer, buyer), offer)).outcome());
        isTrue(await(shop.database().withdraw(single, seller)), "not taken back");
        is(64, world.items(buyer), "items of the buyer");
        is(0, world.balance(buyer), "money of the buyer");
        await(shop.cashier().payOut());
        eventually(() -> world.balance(seller) == PRICE - FEE_PERCENT, "the seller is not paid");
    }

    /** As a version before packages writes it: without the columns that came with them. */
    private void oldOffers(TradeWorld world) throws Exception {
        Shop shop = Shop.of(this.server, world, TradeWorld.SERVER_A);
        UUID seller = world.player(0);
        UUID buyer = world.player(PRICE);
        UUID id = UUID.randomUUID();
        await(world.database.supplyAsync(
                "write an old offer",
                session -> session.createNativeMutationQuery(
                                "INSERT INTO space_auction (scope, id, seller, sellerName, base, item, kind, search, amount,"
                                        + " price, fee, created, expires, state, server) VALUES (:scope, :id, :seller,"
                                        + " 'Seller', :base, :item, 'minecraft:diamond', 'diamond', 6, :price, 10, :now,"
                                        + " :later, 'OPEN', :server)")
                        .setParameter("scope", TradeWorld.SCOPE)
                        .setParameter("id", id.toString())
                        .setParameter("seller", seller.toString())
                        .setParameter("base", TradeWorld.BASE)
                        .setParameter("item", StoredItems.write(new ItemStack[] {ItemStack.of(Material.DIAMOND, 6)}))
                        .setParameter("price", PRICE)
                        .setParameter("now", world.clock.instant())
                        .setParameter("later", world.clock.instant().plus(DURATION))
                        .setParameter("server", TradeWorld.SERVER_A)
                        .executeUpdate()));
        Offer offer = offer(shop, seller, id);
        is(0, offer.version(), "version");
        is(Outcome.PAID, await(shop.house().buy(purchase(offer, buyer), offer)).outcome());
        is(6, world.items(buyer), "items of the buyer");
    }

    private void changes(TradeWorld world) throws Exception {
        Shop shop = Shop.of(this.server, world, TradeWorld.SERVER_A);
        UUID seller = world.player(0);
        UUID buyer = world.player(1000);
        UUID id = put(shop, seller, List.of(ItemStack.of(Material.BREAD, 10), ItemStack.of(Material.APPLE, 4)), PRICE);
        Offer before = offer(shop, seller, id);
        OfferChange change =
                OfferChange.create(before, List.of(3, 0), List.of(ItemStack.of(Material.GOLDEN_APPLE, 2)), 200);
        isTrue(await(shop.database().change(change)), "not changed");
        // By an old file of the player, also on the other server
        Shop other = Shop.of(this.server, world, TradeWorld.SERVER_B);
        isTrue(await(other.database().change(change)), "not known");
        Offer after = offer(shop, seller, id);
        is(List.of(ItemStack.of(Material.BREAD, 3), ItemStack.of(Material.GOLDEN_APPLE, 2)), after.items());
        is(200, after.price(), "price");
        is(20, after.fee(), "fee");
        is(before.expires(), after.expires());
        is(7 + 4, world.items(seller), "taken out");
        isTrue(!found(shop, OfferQuery.ofKind("minecraft:apple")).contains(id), "found by what it had");

        // What he has seen is not there any more: neither for the seller nor for the buyer
        OfferChange late = OfferChange.create(before, List.of(10, 4), List.of(ItemStack.of(Material.DIRT, 5)), PRICE);
        isTrue(!await(shop.database().change(late)), "changed what he has not seen");
        isTrue(!await(shop.database().change(late)), "changed later");
        is(11 + 5, world.items(seller), "what he wanted to put in");
        is(
                Outcome.GONE,
                await(shop.house().buy(purchase(before, buyer), before)).outcome());
        is(1000, world.balance(buyer), "money of the buyer");
        OfferChange price = OfferChange.create(after, List.of(3, 2), List.of(), 150);
        isTrue(await(shop.database().change(price)), "another price");
        is(Outcome.GONE, await(shop.house().buy(purchase(after, buyer), after)).outcome());
        Offer last = offer(shop, seller, id);
        is(Outcome.PAID, await(shop.house().buy(purchase(last, buyer), last)).outcome());
        is(850, world.balance(buyer), "money of the buyer");
        is(5, world.items(buyer), "items of the buyer");
        is(16, world.items(seller), "items of the seller");
    }

    private void changesRace(TradeWorld world) throws Exception {
        Shop a = Shop.of(this.server, world, TradeWorld.SERVER_A);
        Shop b = Shop.of(this.server, world, TradeWorld.SERVER_B);
        UUID seller = world.player(0);
        UUID buyer = world.player(PRICE * OFFERS);
        for (int i = 0; i < OFFERS; i++) {
            put(a, seller, List.of(ItemStack.of(Material.DIAMOND, 2), ItemStack.of(Material.EMERALD, 3)), PRICE);
        }
        List<Offer> offers = await(a.database().of(seller));
        List<CompletableFuture<Boolean>> changes = new ArrayList<>();
        List<CompletableFuture<Outcome>> purchases = new ArrayList<>();
        for (Offer offer : offers) {
            // One emerald comes out and four diamonds go in
            OfferChange change =
                    OfferChange.create(offer, List.of(2, 2), List.of(ItemStack.of(Material.DIAMOND, 4)), PRICE);
            purchases.add(a.house().buy(purchase(offer, buyer), offer).thenApply(Cashier.Receipt::outcome));
            changes.add(b.database().change(change));
        }
        long sold = count(awaitAll(purchases), Outcome.PAID);
        long changed = count(awaitAll(changes), true);
        is(OFFERS, sold + changed, "one winner for each");
        is(5 * sold, world.items(buyer), "items of the buyer");
        is(PRICE * (OFFERS - sold), world.balance(buyer), "money of the buyer");
        // One of each change, and four that were refused
        is(changed + 4 * sold, world.items(seller), "items of the seller");
        for (Offer offer : await(a.database().of(seller))) {
            is(8, offer.items().stream().mapToInt(ItemStack::getAmount).sum(), "in the offer");
            isTrue(await(b.database().withdraw(offer.id(), seller)), "not taken back");
        }
        is(9 * changed + 4 * sold, world.items(seller), "items of the seller at the end");
    }
}
