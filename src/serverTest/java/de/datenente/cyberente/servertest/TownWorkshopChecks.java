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

import de.datenente.cyberente.core.CyberEnteCore;
import de.datenente.cyberente.menu.MenuStyle;
import de.datenente.cyberente.money.MoneyService;
import de.datenente.cyberente.space.battery.Charge;
import de.datenente.cyberente.space.battery.DeviceKind;
import de.datenente.cyberente.space.features.CreativeFree;
import de.datenente.cyberente.space.features.Feature;
import de.datenente.cyberente.space.guns.LaserGun;
import de.datenente.cyberente.space.moon.station.BlockPos;
import de.datenente.cyberente.space.planets.PlanetBase.Spot;
import de.datenente.cyberente.space.suit.bench.BenchBlock;
import de.datenente.cyberente.space.town.build.TownBlueprint;
import de.datenente.cyberente.space.town.goods.TownGood;
import de.datenente.cyberente.space.town.inventions.Invention;
import de.datenente.cyberente.space.town.inventions.InventionItems;
import de.datenente.cyberente.space.upgrades.Levels;
import de.datenente.cyberente.space.vehicles.ship.ShipItems;
import de.datenente.cyberente.space.vehicles.ship.ShipKind;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.jspecify.annotations.Nullable;

/** A real player goes through all services of Professor Zahnrad and pays with money out of the database. */
final class TownWorkshopChecks {

    private static final NamespacedKey COLOR = new NamespacedKey("cyberente", "ship_color");
    private static final NamespacedKey HOLD = new NamespacedKey("cyberente", "ship_hold");
    private static final NamespacedKey LOAD = new NamespacedKey("cyberente", "ship_load");

    private static final String WORKSHOP = "workshop";
    private static final String PAINT = "Fahrzeuge umlackieren";
    private static final long PRICE = 10;
    private static final int SLOT = 4;

    private static final List<Feature> NEEDED = List.of(
            Feature.SHOP,
            Feature.STATION_SHOPS,
            Feature.SUIT,
            Feature.SUIT_MODULES,
            Feature.GUNS,
            Feature.BATTERY,
            Feature.VEHICLE,
            Feature.SHIPS);

    private final SpaceServerTest server;
    private final World earth;
    private final int[] middle;
    private final TownVisitChecks visit;
    private final MoneyService money =
            JavaPlugin.getPlugin(CyberEnteCore.class).getMoney().orElseThrow();

    /** @param middle of the town, on its ground */
    TownWorkshopChecks(SpaceServerTest server, World earth, int[] middle) {
        this.server = server;
        this.earth = earth;
        this.middle = middle;
        this.visit = new TownVisitChecks(server, earth, middle);
    }

    @FunctionalInterface
    private interface Check {
        void run(TestPlayer guest) throws Exception;
    }

    void run() {
        this.server.check("the services of the workshop are switched on", () -> {
            for (Feature feature : NEEDED) this.server.space("enable " + feature.word());
            eventually(() -> BatteryChecks.give(LaserGun.ID) != null, "no gun");
        });
        with("a click on the bench in the workshop opens it", this::clicksBench);
        with("Professor Zahnrad opens the bench", guest -> {
            hasSuit(guest);
            choose(guest, "Upgrade-Bank");
            opened(guest, "Upgrade-Bank");
        });
        with("Professor Zahnrad repairs a device for coins", this::repairs);
        with("Professor Zahnrad builds an invention out of its parts", this::builds);
        with("a painted ship is paid once and keeps load and levels", this::paints);
        with("without enough money the ship stays as it is", this::isTooPoor);
        with("a painted ship finds its place in a full inventory", this::paintsInFullInventory);
        with("a paid ship waits until there is room for it", this::waits);
        with("in creative mode coins and items are free with their switches", this::isFree);
        this.server.check("the services of the workshop are switched off", () -> {
            for (Feature feature : NEEDED.reversed()) this.server.space("disable " + feature.word());
        });
    }

    private void with(String name, Check check) {
        this.server.check(name, () -> {
            try (TestPlayer guest = TestPlayer.joined(this.server, "Kundin")) {
                guest.act(() -> {
                    guest.player().setGameMode(GameMode.SURVIVAL);
                    guest.player().getInventory().clear();
                    MenuStyle.CHEST.save(guest.player());
                    return true;
                });
                check.run(guest);
            }
        });
    }

    // region Clicks
    private static String plain(ItemStack item) {
        return PlainTextComponentSerializer.plainText().serialize(item.effectiveName());
    }

    private static int find(Inventory window, String label) {
        for (int slot = 0; slot < window.getSize(); slot++) {
            ItemStack item = window.getItem(slot);
            if (item != null && plain(item).contains(label)) return slot;
        }
        return -1;
    }

    private static String title(TestPlayer guest) {
        return PlainTextComponentSerializer.plainText()
                .serialize(guest.player().getOpenInventory().title());
    }

    private void opened(TestPlayer guest, String title) throws Exception {
        eventually(() -> guest.act(() -> title(guest).contains(title)), "no window " + title);
    }

    /** From the menu of the professor on, one button after the other. */
    private void choose(TestPlayer guest, String... labels) throws Exception {
        this.visit.click(guest, WORKSHOP);
        for (String label : labels) click(guest, label);
    }

    private void click(TestPlayer guest, String label) throws Exception {
        eventually(() -> guest.act(() -> find(guest.window(), label) >= 0), "no button " + label);
        guest.act(() -> {
            guest.click(find(guest.window(), label));
            return true;
        });
    }
    // endregion

    // region Services
    /** Without anything to improve there is only a message. */
    private void hasSuit(TestPlayer guest) throws Exception {
        guest.act(() -> guest.player().getInventory().addItem(BatteryChecks.give("suit_chestplate")));
    }

    private void clicksBench(TestPlayer guest) throws Exception {
        hasSuit(guest);
        Block bench = null;
        for (Spot spot : TownBlueprint.benches()) {
            BlockPos feet = spot.feet();
            Block block = this.earth.getBlockAt(
                    this.middle[0] + feet.x(), this.middle[1] + feet.y(), this.middle[2] + feet.z());
            if (this.server.at(block.getLocation(), () -> BenchBlock.isBench(block))) bench = block;
        }
        isTrue(bench != null, "there is none");
        Block found = bench;
        guest.teleport(found.getLocation().add(0.5, 1, 0.5));
        guest.act(() -> {
            guest.rightClick(found);
            return true;
        });
        opened(guest, "Upgrade-Bank");
        this.server.space("disable suit_modules");
        guest.act(() -> {
            guest.player().closeInventory();
            guest.rightClick(found);
            return true;
        });
        Thread.sleep(500);
        isTrue(!guest.act(() -> title(guest)).contains("Upgrade-Bank"), "it opens although it is off");
        this.server.space("enable suit_modules");
        this.server.space("enable battery");
    }

    private void repairs(TestPlayer guest) throws Exception {
        has(guest, 100);
        String gun = guest.act(() -> {
            ItemStack item = BatteryChecks.give(LaserGun.ID);
            String name = plain(item);
            new Charge(0, 50).save(item, DeviceKind.LASER_GUN);
            guest.player().getInventory().setItem(SLOT, item);
            return name;
        });
        choose(guest, "Geräte reparieren", gun, "Coins");
        eventually(
                () -> guest.act(() -> Charge.of(guest.player().getInventory().getItem(SLOT), DeviceKind.LASER_GUN)
                                .worn()
                        == 0),
                "not repaired");
        isTrue(balance(guest) == 80, "half a repair for 40 coins leaves " + balance(guest));
    }

    private void builds(TestPlayer guest) throws Exception {
        has(guest, 50);
        guest.act(() -> {
            for (Invention.Ingredient part : Invention.QUACKOPHONE.ingredients()) {
                ItemStack item =
                        part.good() == null ? ItemStack.of(Objects.requireNonNull(part.material())) : good(part.good());
                item.setAmount(part.amount());
                guest.player().getInventory().addItem(item);
            }
            return true;
        });
        choose(guest, "Erfindungen bauen", "Quakophon", "Bauen lassen");
        eventually(
                () -> guest.act(
                        () -> InventionItems.of(items(guest).getFirst()).equals(Optional.of(Invention.QUACKOPHONE))),
                "nothing built");
        isTrue(guest.act(() -> items(guest).size()) == 1, "parts are left: " + guest.act(() -> items(guest)));
        click(guest, "Bauen lassen");
        Thread.sleep(500);
        isTrue(guest.act(() -> items(guest).size()) == 1, "built out of nothing: " + guest.act(() -> items(guest)));
        isTrue(balance(guest) == 50, "it costs money");
    }

    /** Neither coins nor parts: one after the other, each with its own switch. */
    private void isFree(TestPlayer guest) throws Exception {
        guest.act(() -> {
            guest.player().addAttachment(this.server, CreativeFree.PERMISSION, true);
            guest.player().setGameMode(GameMode.CREATIVE);
            return true;
        });
        has(guest, 0);
        String ship = put(guest, guest.act(this::ship));
        choose(guest, PAINT, ship, "Blau");
        Thread.sleep(1000);
        // He gets it back into any slot
        List<String> colors = guest.act(() -> items(guest).stream()
                .map(item -> color(item))
                .filter(Objects::nonNull)
                .toList());
        isTrue(colors.equals(List.of("white")), "free without the switch: " + colors);
        ship = put(guest, guest.act(() -> {
            guest.player().getInventory().clear();
            return ship();
        }));
        this.server.space("enable free_coins");
        choose(guest, PAINT, ship, "Blau");
        eventually(() -> guest.act(() -> "blue".equals(color(inSlot(guest)))), "not painted for nothing");
        choose(guest, "Erfindungen bauen", "Quakophon", "Bauen lassen");
        Thread.sleep(500);
        isTrue(guest.act(() -> items(guest).size()) == 1, "built although items are not free");
        this.server.space("enable free_items");
        click(guest, "Bauen lassen");
        eventually(() -> guest.act(() -> items(guest).size()) == 2, "not built for nothing");
        this.server.space("disable free_items");
        this.server.space("disable free_coins");
    }

    private static ItemStack good(TownGood good) {
        return Objects.requireNonNull(BatteryChecks.give(good.id()));
    }

    private static List<ItemStack> items(TestPlayer guest) {
        return Arrays.stream(guest.player().getInventory().getContents())
                .filter(item -> item != null && !item.isEmpty())
                .toList();
    }
    // endregion

    // region Painting
    private void has(TestPlayer guest, long coins) throws Exception {
        BedrockStationChecks.pay(guest, coins);
    }

    private long balance(TestPlayer guest) throws Exception {
        return await(this.money.balance(guest.id()));
    }

    /** A freighter with a load and levels that somebody has named. */
    private ItemStack ship() {
        ShipItems ships = new ShipItems(this.server.texts(), feature -> true);
        ItemStack ship = ships.withLevels(ships.create(ShipKind.FREIGHTER, "white"), Levels.single(1));
        ItemStack cargo = ItemStack.of(Material.DIAMOND, 17);
        ship.editPersistentDataContainer(data -> {
            data.set(HOLD, PersistentDataType.BYTE_ARRAY, ItemStack.serializeItemsAsBytes(List.of(cargo)));
            data.set(LOAD, PersistentDataType.INTEGER, 1);
        });
        return ship;
    }

    private String put(TestPlayer guest, ItemStack ship) throws Exception {
        return guest.act(() -> {
            guest.player().getInventory().setItem(SLOT, ship.clone());
            return plain(ship);
        });
    }

    private static @Nullable String color(@Nullable ItemStack ship) {
        return ship == null ? null : ship.getPersistentDataContainer().get(COLOR, PersistentDataType.STRING);
    }

    /** Everything but the colour, also what is in it. */
    private void isKept(ItemStack before, ItemStack after) {
        ShipItems ships = new ShipItems(this.server.texts(), feature -> true);
        isTrue(ships.levels(after).equals(Levels.single(1)), "other levels: " + ships.levels(after));
        for (NamespacedKey key : before.getPersistentDataContainer().getKeys()) {
            isTrue(after.getPersistentDataContainer().has(key), key + " is lost");
        }
        byte[] hold = after.getPersistentDataContainer().get(HOLD, PersistentDataType.BYTE_ARRAY);
        ItemStack cargo = ItemStack.deserializeItemsFromBytes(hold)[0];
        isTrue(cargo.equals(ItemStack.of(Material.DIAMOND, 17)), "the load is " + cargo);
        isTrue(after.getPersistentDataContainer().get(LOAD, PersistentDataType.INTEGER) == 1, "it counts as empty");
    }

    private static @Nullable ItemStack inSlot(TestPlayer guest) {
        return guest.player().getInventory().getItem(SLOT);
    }

    /** Only one ship, in the slot where it was. */
    private void isPainted(TestPlayer guest, ItemStack ship) throws Exception {
        eventually(() -> guest.act(() -> "blue".equals(color(inSlot(guest)))), "not blue");
        guest.act(() -> {
            isKept(ship, Objects.requireNonNull(inSlot(guest)));
            isTrue(items(guest).stream().filter(item -> color(item) != null).count() == 1, "there are more ships");
            return true;
        });
    }

    private void paints(TestPlayer guest) throws Exception {
        has(guest, 25);
        ItemStack ship = guest.act(this::ship);
        String name = put(guest, ship);
        choose(guest, PAINT, name, "Blau");
        isPainted(guest, ship);
        isTrue(balance(guest) == 25 - PRICE, "he has " + balance(guest));
        // The menu goes on with the painted one; the colour it has costs nothing
        opened(guest, PAINT);
        choose(guest, PAINT, name, "Blau");
        Thread.sleep(500);
        // Nothing of the order is left for the next join
        guest.quit();
        guest.join();
        Thread.sleep(1000);
        isPainted(guest, ship);
        isTrue(balance(guest) == 25 - PRICE, "paid again: " + balance(guest));
    }

    private void isTooPoor(TestPlayer guest) throws Exception {
        has(guest, PRICE - 1);
        ItemStack ship = guest.act(this::ship);
        String name = put(guest, ship);
        choose(guest, PAINT, name, "Blau");
        eventually(() -> guest.act(() -> guest.chat().contains("reicht dein Geld nicht")), "he is not told");
        isTrue(guest.act(() -> items(guest).equals(List.of(ship))), "he has " + guest.act(() -> items(guest)));
        isTrue(balance(guest) == PRICE - 1, "money is gone: " + balance(guest));
    }

    private static void fill(TestPlayer guest) {
        Inventory inventory = guest.player().getInventory();
        for (int slot = 0; slot < inventory.getStorageContents().length; slot++) {
            if (slot != SLOT) inventory.setItem(slot, ItemStack.of(Material.COBBLESTONE, 64));
        }
    }

    private void paintsInFullInventory(TestPlayer guest) throws Exception {
        has(guest, PRICE);
        ItemStack ship = guest.act(this::ship);
        String name = put(guest, ship);
        guest.act(() -> {
            fill(guest);
            return true;
        });
        choose(guest, PAINT, name, "Blau");
        isPainted(guest, ship);
        isTrue(balance(guest) == 0, "he has " + balance(guest));
    }

    /** Something else takes the only free slot while he pays. */
    private void waits(TestPlayer guest) throws Exception {
        has(guest, 2 * PRICE);
        ItemStack ship = guest.act(this::ship);
        String name = put(guest, ship);
        guest.act(() -> {
            fill(guest);
            return true;
        });
        choose(guest, PAINT, name);
        ScheduledTask filler = guest.player()
                .getScheduler()
                .runAtFixedRate(
                        this.server,
                        task -> {
                            if (inSlot(guest) != null) return;
                            guest.player().getInventory().setItem(SLOT, ItemStack.of(Material.DIRT, 64));
                            task.cancel();
                        },
                        null,
                        1,
                        1);
        try {
            click(guest, "Blau");
            eventually(() -> guest.act(() -> guest.chat().contains("Dein Inventar ist voll")), "he is not told");
        } finally {
            filler.cancel();
        }
        isTrue(guest.act(() -> items(guest).stream().noneMatch(item -> color(item) != null)), "a ship without room");
        isTrue(guest.act(() -> inSlot(guest).getType()) == Material.DIRT, "his dirt is gone");
        isTrue(balance(guest) == PRICE, "he has " + balance(guest));
        guest.act(() -> {
            guest.player().getInventory().setItem(SLOT, null);
            return true;
        });
        choose(guest, PAINT);
        isPainted(guest, ship);
        isTrue(balance(guest) == PRICE, "paid again: " + balance(guest));
    }
    // endregion
}
