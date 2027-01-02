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
import static de.datenente.cyberente.servertest.TradeWorld.is;

import de.datenente.cyberente.core.CyberEnteCore;
import de.datenente.cyberente.money.MoneyService;
import de.datenente.cyberente.space.battery.Charge;
import de.datenente.cyberente.space.battery.DeviceKind;
import de.datenente.cyberente.space.features.Feature;
import de.datenente.cyberente.space.guns.LaserGun;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Mannequin;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * A Bedrock player in the moon station: everything there is a form for him. Whatever he presses, closes or answers twice, no coin
 * and no item is lost or there twice.
 */
final class BedrockStationChecks {

    static final long MONEY = 100_000;

    /** Of the config of Core. */
    private static final long GIFTS = 100 + 10;

    // From the middle of the station, see StationBlueprint, StorageRoom and SuitChecks
    private static final int[] VEGA = {-4, 8};
    private static final int[] BENCH = {31, 7};
    static final int[] CHEST = {5, 15};

    // See SaleWindow
    private static final int SELL = 40;
    private static final int LIST = 36;

    // See shop.json; not more than the limit of a day
    private static final int IRON = 5;
    private static final int IRON_PRICE = 5;

    private final SpaceServerTest server;
    private final String moon;

    BedrockStationChecks(SpaceServerTest server, String moon) {
        this.server = server;
        this.moon = moon;
    }

    private interface Scene {
        void play(BedrockPlayer player) throws Exception;
    }

    void run() {
        if (!ServerTestPlugin.DATABASE) return;
        BedrockStorageChecks storage = new BedrockStorageChecks(this.server, this);
        check("the shop sells once for each click", "Shop", this::shops, Feature.SHOP);
        check("what he wants to sell is his until it is paid", "Sale", this::sells, Feature.SHOP, Feature.SELLING);
        check("the bench improves the suit once", "Bench", this::improves, Feature.SUIT, Feature.SUIT_MODULES);
        check(
                "the bench repairs once",
                "Fix",
                this::repairs,
                Feature.SUIT,
                Feature.SUIT_MODULES,
                Feature.GUNS,
                Feature.BATTERY);
        check("the storage opens and grows once", "Store", storage::stores, Feature.STORAGE);
        check(
                "the chest of the station shows its history",
                "Chest",
                storage::looks,
                Feature.STORAGE,
                Feature.STATION_CHEST);
        check(
                "an offer is made, taken back and bought once",
                "Bids",
                storage::trades,
                Feature.STORAGE,
                Feature.AUCTION);
        check(
                "a package is offered and changed while somebody wants to buy it",
                "Packs",
                storage::tradesPackages,
                Feature.STORAGE,
                Feature.AUCTION);
    }

    private void check(String name, String player, Scene scene, Feature... features) {
        this.server.check("Bedrock: " + name, () -> {
            for (Feature feature : features) this.server.space("enable " + feature.word());
            try (BedrockPlayer bedrock = BedrockPlayer.joined(this.server, "Bed" + player)) {
                bedrock.client().act(() -> {
                    bedrock.player().setGameMode(GameMode.SURVIVAL);
                    bedrock.player().getInventory().clear();
                    return true;
                });
                pay(bedrock, MONEY);
                scene.play(bedrock);
            } finally {
                for (Feature feature : List.of(features).reversed()) this.server.space("disable " + feature.word());
            }
        });
    }

    // region Places and things
    static MoneyService money() {
        return JavaPlugin.getPlugin(CyberEnteCore.class).getMoney().orElseThrow();
    }

    static void pay(BedrockPlayer player, long amount) throws Exception {
        pay(player.client(), amount);
    }

    /** Sets his balance, after he has got what everybody gets for the first join and the day: that comes a moment later. */
    static void pay(TestPlayer player, long amount) throws Exception {
        eventually(() -> balance(player.id()) == GIFTS, "no money for the first join");
        await(money().set(player.id(), amount, "test"));
    }

    static long balance(BedrockPlayer player) throws Exception {
        return balance(player.client().id());
    }

    static long balance(UUID player) throws Exception {
        return await(money().balance(player));
    }

    /** The block above the floor. */
    Location place(int[] place) throws Exception {
        return this.server.onServer(() -> {
            World world = Objects.requireNonNull(SpaceServerTest.world(this.moon));
            int[] middle = world.getPersistentDataContainer()
                    .get(new NamespacedKey("cyberente", "moon_station"), PersistentDataType.INTEGER_ARRAY);
            return new Location(world, middle[0] + place[0], middle[1] + 1, middle[2] + place[1]);
        });
    }

    /** In front of it. */
    Location goTo(BedrockPlayer player, int[] place) throws Exception {
        Location block = place(place);
        player.client().teleport(block.clone().add(1.5, 0, 0.5));
        return block;
    }

    void tapBlock(BedrockPlayer player, int[] place) throws Exception {
        Location block = goTo(player, place);
        player.forget();
        player.client().act(() -> {
            player.tap(block.getBlock());
            return true;
        });
    }

    boolean isOpen(BedrockPlayer player, InventoryType type) throws Exception {
        return player.client().act(() -> player.player().getOpenInventory().getType() == type);
    }

    void sees(BedrockPlayer player, InventoryType type) throws Exception {
        eventually(() -> isOpen(player, type), "no " + type + "; chat: " + player.chat());
    }

    int count(BedrockPlayer player, Material type) throws Exception {
        return player.client().act(() -> player.client().count(ItemStack.of(type)));
    }

    void give(BedrockPlayer player, ItemStack... items) throws Exception {
        player.client().act(() -> player.player().getInventory().addItem(items).isEmpty());
    }

    int items(BedrockPlayer player) throws Exception {
        return player.client().act(() -> {
            int amount = 0;
            for (ItemStack item : player.player().getInventory().getContents()) {
                if (item != null) amount += item.getAmount();
            }
            return amount;
        });
    }
    // endregion

    // region Shop
    private void shops(BedrockPlayer player) throws Exception {
        player.command("shop");
        BedrockForm groups = player.form("Grundausstattung");
        groups.press("Grundausstattung");
        BedrockForm goods = player.form("Die Zahl hinter dem Namen");
        goods.close();
        player.form("Werkzeug").press("Grundausstattung");
        player.form("Die Zahl hinter dem Namen").press(0);
        BedrockForm one = player.form("Kaufen für");
        one.press("Kaufen für");
        player.form("Gekauft");
        long price = MONEY - balance(player);
        isTrue(price > 0, "nothing paid");
        is(1, items(player), "bought");
        // The same answer again, and the way out of the old form
        one.press("Kaufen für");
        player.noForm();
        is(1, items(player), "bought twice");
        is(MONEY - price, balance(player), "money after the second answer");
        // Another button of the old form is another purchase, and paid like one
        one.press(1);
        player.form("Gekauft").close();
        player.form("Die Zahl hinter dem Namen").close();
        player.form("Werkzeug").close();
        player.noForm();
        is(MONEY - price * items(player), balance(player), "money for " + items(player));
        // Not enough: nothing happens but a text
        int before = items(player);
        await(money().set(player.client().id(), price - 1, "test"));
        player.command("shop");
        player.form("Grundausstattung").press("Grundausstattung");
        player.form("Die Zahl hinter dem Namen").press(0);
        player.form("Kaufen für").press("Kaufen für");
        player.form("reicht dein Geld nicht");
        is(before, items(player), "for free");
        is(price - 1, balance(player), "money of the poor");
    }

    private void sells(BedrockPlayer player) throws Exception {
        Location vega = goTo(player, VEGA);
        give(player, ItemStack.of(Material.IRON_INGOT, IRON));
        openSale(player, vega);
        put(player);
        press(player, LIST);
        BedrockForm list = player.form("So viel bekommst du dafür");
        is(IRON, count(player, Material.IRON_INGOT), "back in the inventory");
        list.press("Zurück");
        eventually(() -> isOpen(player, InventoryType.CHEST), "the window does not come back");
        put(player);
        player.client().act(() -> {
            player.closeWindow();
            return true;
        });
        is(IRON, count(player, Material.IRON_INGOT), "back after closing");
        is(MONEY, balance(player), "money for nothing");
        openSale(player, vega);
        put(player);
        press(player, SELL);
        eventually(() -> balance(player) == MONEY + IRON_PRICE, "not paid");
        press(player, SELL);
        player.client().act(() -> {
            player.closeWindow();
            return true;
        });
        Thread.sleep(500);
        is(MONEY + IRON_PRICE, balance(player), "money");
        is(0, count(player, Material.IRON_INGOT), "sold and kept");
    }

    private void openSale(BedrockPlayer player, Location vega) throws Exception {
        player.forget();
        try {
            // She comes with the chunk, and the first tap can be too early
            eventually(
                    () -> {
                        List<Mannequin> figures = figures(player, vega);
                        if (figures.isEmpty()) return false;
                        player.client().act(() -> {
                            player.tap(figures.getFirst());
                            return true;
                        });
                        Thread.sleep(500);
                        return isOpen(player, InventoryType.CHEST);
                    },
                    "");
        } catch (AssertionError none) {
            throw new AssertionError("no window of " + figures(player, vega) + "; chat: " + player.chat());
        }
    }

    /** Those he sees: without the pack not the ones with our skins. */
    private List<Mannequin> figures(BedrockPlayer player, Location place) throws Exception {
        Location middle = place.clone().add(0.5, 0, 0.5);
        return player.client()
                .act(() -> SpaceServerTest.nearby(middle, Mannequin.class).stream()
                        .filter(player.player()::canSee)
                        .sorted(Comparator.comparingDouble(
                                (Entity figure) -> figure.getLocation().distanceSquared(middle)))
                        .toList());
    }

    private void put(BedrockPlayer player) throws Exception {
        player.client().act(() -> {
            player.client().shiftClick(player.client().ownSlot(0));
            return true;
        });
        // The window looks at its items once a tick
        Thread.sleep(200);
        int left = player.client()
                .act(() -> TestPlayer.count(player.player().getInventory(), ItemStack.of(Material.IRON_INGOT)));
        is(0, left, "not in the window");
    }

    private void press(BedrockPlayer player, int slot) throws Exception {
        player.client().act(() -> {
            player.client().click(slot);
            return true;
        });
    }
    // endregion

    // region Bench
    private void improves(BedrockPlayer player) throws Exception {
        ItemStack helmet = SpaceServerTest.extraItems().create("suit_helmet").orElseThrow();
        ItemStack crystals = SpaceServerTest.extraItems()
                .create("moon_crystal")
                .orElseThrow()
                .asQuantity(64);
        give(player, helmet, crystals);
        tapBlock(player, BENCH);
        player.form("Was willst du ausbauen").press(0);
        BedrockForm part = player.form("Belegte Plätze: 0");
        part.press(0);
        BedrockForm module = player.form("Stufe I kaufen und einbauen");
        module.press("Zurück");
        player.form("Belegte Plätze: 0").press(1);
        BedrockForm other = player.form("Stufe I kaufen und einbauen");
        long before = balance(player);
        other.press("Stufe I kaufen und einbauen");
        player.form("Eingebaut");
        long price = before - balance(player);
        int left = items(player);
        isTrue(price > 0 || left < 65, "for free");
        other.press("Stufe I kaufen und einbauen");
        player.noForm();
        is(before - price, balance(player), "money after the second answer");
        is(left, items(player), "items after the second answer");
        // An old form of the same part shows what is there now
        part.press(2);
        player.form("Stufe").press("Zurück");
        player.form("Belegte Plätze: 1").close();
        BedrockForm parts = player.form("Was willst du ausbauen");
        // The helmet is somewhere else in the meantime
        ItemStack improved = player.client().act(() -> {
            ItemStack item = player.player().getInventory().getItem(0);
            player.player().getInventory().setItem(0, null);
            return item;
        });
        parts.press(0);
        player.reads("nichts dabei");
        give(player, improved);
        player.client().teleport(place(CHEST).add(0.5, 0, -2));
        tapBlock(player, BENCH);
        BedrockForm far = player.form("Was willst du ausbauen");
        player.client().teleport(place(CHEST).add(0.5, 0, -2));
        far.press(0);
        player.reads("bei der Upgrade-Bank stehen");
        player.noForm();
    }

    private void repairs(BedrockPlayer player) throws Exception {
        player.client().act(() -> {
            ItemStack gun = SpaceServerTest.extraItems().create(LaserGun.ID).orElseThrow();
            new Charge(30, 40).save(gun, DeviceKind.LASER_GUN);
            return player.player().getInventory().addItem(gun).isEmpty();
        });
        tapBlock(player, BENCH);
        player.form("Was willst du ausbauen").press("Laser");
        BedrockForm device = player.form("40 % abgenutzt");
        device.press("40 % abgenutzt");
        player.form("Repariert.").press("Laser");
        player.form("nichts zu reparieren").close();
        long price = MONEY - balance(player);
        isTrue(price > 0, "for free");
        device.press("40 % abgenutzt");
        player.noForm();
        is(MONEY - price, balance(player), "money after the second answer");
        Charge charge = player.client().act(() -> {
            ItemStack gun =
                    Objects.requireNonNull(player.player().getInventory().getItem(0));
            return Charge.of(gun, DeviceKind.LASER_GUN);
        });
        isTrue(charge.equals(new Charge(30, 0)), "the gun has " + charge);
        is(1, items(player), "items");
    }
    // endregion
}
