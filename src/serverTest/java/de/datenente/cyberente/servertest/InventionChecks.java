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

import static de.datenente.cyberente.servertest.ServerTestPlugin.eventually;
import static de.datenente.cyberente.servertest.ServerTestPlugin.isTrue;

import de.datenente.cyberente.CyberEnte;
import de.datenente.cyberente.core.CyberEnteCore;
import de.datenente.cyberente.preferences.SettingStore;
import de.datenente.cyberente.space.sounds.Loudness;
import de.datenente.cyberente.space.sounds.SoundGroup;
import de.datenente.cyberente.space.town.inventions.Invention;
import de.datenente.cyberente.space.town.inventions.InventionItems;
import de.datenente.cyberente.space.town.inventions.QuackophoneLevels;
import de.datenente.cyberente.space.upgrades.Levels;
import de.datenente.cyberente.space.upgrades.QuackPower;
import de.datenente.cyberente.space.vehicles.VehiclePaint;
import de.datenente.cyberente.space.vehicles.car.CarItem;
import de.datenente.cyberente.space.vehicles.car.CarTag;
import de.datenente.cyberente.space.vehicles.model.CarModels;
import de.datenente.cyberente.space.vehicles.ship.ShipItems;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Chicken;
import org.bukkit.entity.Player;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffectType;

/** The inventions of Professor Zahnrad with players who really use them. */
final class InventionChecks {

    /** High above everything, on a floor of its own. */
    private static final int HEIGHT = 240;

    static final int LENGTH = 24;

    /** Nobody hears or sees from one floor what happens on the next. */
    private static final int APART = 256;

    private final SpaceServerTest server;
    private final int row;

    InventionChecks(SpaceServerTest server) {
        this(server, 0);
    }

    /** @param row of checks at the same time, each has its own floor */
    private InventionChecks(SpaceServerTest server, int row) {
        this.server = server;
        this.row = row;
    }

    void run() {
        this.server.check(
                "packed vehicles get another colour and stay what they are", () -> this.server.onServer(this::paints));
        this.server.check("without Quakenburg there are no inventions", () -> {
            for (Invention invention : Invention.values()) {
                isTrue(BatteryChecks.give(invention.id()) == null, invention + " can be given");
            }
        });
        this.server.check("the inventions come with Quakenburg", () -> {
            this.server.space("enable earth");
            this.server.space("enable duck_town");
            eventually(() -> BatteryChecks.give(Invention.POND_BOOTS.id()) != null, "no boots");
            this.server.onServer(InventionChecks::looks);
        });
        with("an umbrella lets somebody fall slowly as long as he holds it", this::floats);
        BootsChecks boots = new BootsChecks(this.server);
        with("the boots wear while somebody swims", boots::wears);
        with("the boots are fast only while they are worn and allowed", boots::speeds);
        with("in a race the boots are not fast", boots::races);
        with("neither death nor quit leaves the speed on a player", boots::ends);
        this.server.check("on Bedrock the boots have the enchantment as long as they work", boots::bedrock);
        with("a better quackophone quacks sooner again", this::quacksFaster);
        // None of these switches anything
        InventionGuardChecks guard = new InventionGuardChecks(this.server);
        InventionChecks beside = new InventionChecks(this.server, 1);
        this.server.together(List.of(
                () -> {
                    with("a duckling follows its owner, only one and only while he is there", this::follows);
                    with("a duckling gives no invisible player away", this::hides);
                    with("the quackophone quacks for everybody near, with a pause", this::quacks);
                    with("pond biscuits can be eaten, also those from before", this::eats);
                    with("no invention is used up on the crafting table", guard::crafts);
                    with("the anvil takes no invention, but repairs the boots", guard::forges);
                    with("the grindstone takes no invention", guard::grinds);
                    with("a crafter takes no invention", guard::automates);
                },
                () -> beside.with("a brewing stand takes no invention", guard::brews)));
        this.server.check("Quakenburg is switched off again", () -> {
            this.server.space("disable duck_town");
            this.server.space("disable earth");
            eventually(() -> BatteryChecks.give(Invention.POND_BOOTS.id()) == null, "still on");
        });
    }

    @FunctionalInterface
    private interface Check {
        void run(TestPlayer player, Location place) throws Exception;
    }

    private void with(String name, Check check) {
        this.server.check(name, () -> {
            try (TestPlayer player = TestPlayer.joined(this.server, "Erfinder" + this.row)) {
                Location place = floor(player);
                player.teleport(place);
                Runnable life = live(this.server, player);
                try {
                    check.run(player, place);
                } finally {
                    life.run();
                }
            }
        });
    }

    /** His body has a life until this runs. On Folia it has one anyway, as his region looks after his connection. */
    static Runnable live(SpaceServerTest server, TestPlayer player) {
        if (SpaceServerTest.FOLIA) return () -> {};
        ScheduledTask life =
                server.getServer().getGlobalRegionScheduler().runAtFixedRate(server, task -> tick(player), 1, 1);
        return life::cancel;
    }

    private static void tick(TestPlayer player) {
        if (Bukkit.getPlayer(player.id()) == null) return;
        try {
            player.tick();
        } catch (ReflectiveOperationException failure) {
            throw new IllegalStateException(failure);
        }
    }

    /** Also far away from where he joins. */
    private Location floor(TestPlayer player) throws Exception {
        World world = this.server.getServer().getWorlds().getFirst();
        Location place = new Location(world, 0.5, HEIGHT + 1, 0.5 + this.row * APART);
        this.server.at(place, () -> {
            layFloor(place);
            return true;
        });
        player.act(() -> {
            getReady(player.player());
            return true;
        });
        return place;
    }

    static Location prepare(Player player) {
        getReady(player);
        Location place = new Location(player.getWorld(), 0.5, HEIGHT + 1, 0.5);
        layFloor(place);
        return place;
    }

    private static void getReady(Player player) {
        player.setGameMode(GameMode.SURVIVAL);
        player.getInventory().clear();
    }

    private static void layFloor(Location place) {
        Block below = place.getBlock().getRelative(BlockFace.DOWN);
        for (int x = -2; x <= LENGTH; x++) {
            for (int z = -2; z <= 2; z++) below.getRelative(x, 0, z).setType(Material.OBSIDIAN);
        }
    }

    private static boolean hold(TestPlayer player, Invention invention) {
        player.player().getInventory().setItemInMainHand(BatteryChecks.give(invention.id()));
        return true;
    }

    /** A click into the air, which the game calls cancelled. */
    private static boolean use(TestPlayer player) {
        Player user = player.player();
        ItemStack item = user.getInventory().getItemInMainHand();
        new PlayerInteractEvent(user, Action.RIGHT_CLICK_AIR, item, null, BlockFace.SELF, EquipmentSlot.HAND)
                .callEvent();
        return true;
    }

    // region Items
    private boolean paints() {
        CarItem cars = new CarItem(this.server.texts(), new CarTag(CarModels.bundled(this.server.getLogger())));
        ShipItems ships = new ShipItems(this.server.texts(), feature -> true);
        VehiclePaint paint = new VehiclePaint(this.server.texts(), cars, ships, feature -> true);
        ItemStack car = cars.create(CarModels.bundled(this.server.getLogger()).orDefault("sports"));
        ItemStack blue = paint.painted(car, "blue");
        isTrue(paint.takes(car) && paint.color(car).equals(Optional.of("red")), "no red car: " + car);
        isTrue(paint.color(blue).equals(Optional.of("blue")), "not blue: " + blue);
        isTrue(blue.equals(cars.create(cars.read(car).orElseThrow().withColor("blue"))), "no usual blue car: " + blue);
        ItemStack named = car.clone();
        named.editMeta(meta -> meta.displayName(Component.text("Flitzer")));
        isTrue(
                Component.text("Flitzer")
                        .equals(paint.painted(named, "lime").getItemMeta().displayName()),
                "the name is lost");
        isTrue(!paint.takes(ItemStack.of(Material.NETHER_STAR)), "a star");
        for (String kind : List.of("ufo", "freighter")) {
            ItemStack ship = BatteryChecks.give(kind);
            if (ship == null) continue;
            isTrue(paint.color(paint.painted(ship, "pink")).equals(Optional.of("pink")), kind + " is not pink");
        }
        return true;
    }

    private static boolean looks() {
        for (Invention invention : Invention.values()) {
            ItemStack item = BatteryChecks.give(invention.id());
            isTrue(InventionItems.of(item).equals(Optional.of(invention)), invention + " is " + item);
            isTrue(item.getMaxStackSize() == 1, invention + " stacks");
            List<String> look =
                    item.getData(DataComponentTypes.CUSTOM_MODEL_DATA).strings();
            isTrue(look.equals(List.of("cyberente:" + invention.id())), invention + " looks like " + look);
        }
        ItemStack boots = BatteryChecks.give(Invention.POND_BOOTS.id());
        isTrue(boots.getEnchantments().isEmpty(), "enchanted boots: " + boots);
        ItemStack horn = BatteryChecks.give(Invention.QUACKOPHONE.id());
        isTrue(!horn.hasData(DataComponentTypes.INSTRUMENT), "it blows like a horn");
        return true;
    }
    // endregion

    // region What they do
    private static boolean isSlow(TestPlayer player) {
        return player.player().hasPotionEffect(PotionEffectType.SLOW_FALLING);
    }

    private void floats(TestPlayer player, Location place) throws Exception {
        player.act(() -> hold(player, Invention.FEATHER_UMBRELLA));
        eventually(() -> player.act(() -> isSlow(player)), "it does nothing");
        Thread.sleep(1500);
        isTrue(player.act(() -> isSlow(player)), "it ends too early");
        player.act(() -> {
            player.player()
                    .getInventory()
                    .setItemInOffHand(player.player().getInventory().getItemInMainHand());
            player.player().getInventory().setItemInMainHand(null);
            return true;
        });
        eventually(() -> !player.act(() -> isSlow(player)), "it does not end");
        // Another time, also after a new start
        player.act(() -> hold(player, Invention.FEATHER_UMBRELLA));
        eventually(() -> player.act(() -> isSlow(player)), "only once");
        player.quit();
        player.join();
        Thread.sleep(1500);
        isTrue(player.act(() -> isSlow(player)), "not after the join");
    }

    /** On the floor of the checks, wherever somebody stands on it. */
    private static Stream<Chicken> chickens(Location place) {
        return place.getWorld().getNearbyEntitiesByType(Chicken.class, place, 2 * LENGTH, 10).stream();
    }

    /** What the player sees: he has no pack, so it is a chick. */
    private static List<Chicken> chicks(TestPlayer player) {
        return chickens(player.player().getLocation())
                .filter(chick -> !chick.isAdult())
                .filter(chick -> player.player().canSee(chick))
                .toList();
    }

    private int count(TestPlayer player) throws Exception {
        return player.act(() -> chicks(player).size());
    }

    /** Clicks can only follow each other after a short pause, which is longer on a slow server. */
    private void wind(TestPlayer player) throws Exception {
        eventually(
                () -> player.act(() -> !player.player()
                        .hasCooldown(player.player().getInventory().getItemInMainHand())),
                "the pause does not end");
        player.act(() -> use(player));
    }

    private void follows(TestPlayer player, Location place) throws Exception {
        player.act(() -> hold(player, Invention.WIND_UP_DUCKLING));
        wind(player);
        eventually(() -> count(player) == 1, "no duckling");
        isTrue(player.act(() -> !chicks(player).getFirst().isPersistent()), "it would be saved");
        Location away = place.clone().add(9, 0, 0);
        player.teleport(away);
        eventually(
                () -> player.act(() -> chicks(player).getFirst().getLocation().distance(away) < 4),
                "it does not walk along");
        Location far = place.clone().add(LENGTH - 1, 0, 0);
        player.teleport(place);
        Thread.sleep(500);
        player.teleport(far);
        eventually(
                () -> player.act(() -> chicks(player).getFirst().getLocation().distance(far) < 4), "it stays behind");
        wind(player);
        eventually(() -> count(player) == 0, "the second click does nothing");
        wind(player);
        eventually(() -> count(player) == 1, "it does not come back");
        player.act(() -> {
            player.player().getInventory().clear();
            return true;
        });
        eventually(() -> count(player) == 0, "it stays without the item");
        player.act(() -> hold(player, Invention.WIND_UP_DUCKLING));
        wind(player);
        eventually(() -> count(player) == 1, "no other one");
        player.quit();
        eventually(
                () -> this.server.onRegion(
                        place, () -> chickens(place).findAny().isEmpty()),
                "it stays when he leaves");
    }

    private void hides(TestPlayer player, Location place) throws Exception {
        player.act(() -> hold(player, Invention.WIND_UP_DUCKLING));
        wind(player);
        eventually(() -> count(player) == 1, "no duckling");
        toggleVanish(player);
        eventually(() -> count(player) == 0, "it stays");
        wind(player);
        Thread.sleep(1000);
        isTrue(count(player) == 0, "it comes to somebody invisible");
        toggleVanish(player);
    }

    private void toggleVanish(TestPlayer player) throws Exception {
        player.act(() ->
                JavaPlugin.getPlugin(CyberEnte.class).getServices().getVanish().toggle(player.player()));
    }

    /** Without the pack it is the chicken of the game. */
    /** The bench itself is checked with the other devices. */
    private void quacksFaster(TestPlayer player, Location place) throws Exception {
        QuackophoneLevels levels = new QuackophoneLevels(this.server.texts());
        this.server.space("enable suit");
        this.server.space("enable suit_modules");
        this.server.space("enable upgrades");
        try {
            int pause = player.act(() -> {
                ItemStack item = levels.withLevels(
                        BatteryChecks.give(Invention.QUACKOPHONE.id()),
                        Levels.NONE.with(QuackPower.DEVICE.values().getFirst(), 3));
                isTrue(!levels.levels(item.clone()).isNone(), "the level is not saved");
                player.player().getInventory().setItemInMainHand(item);
                use(player);
                return player.player().getCooldown(item);
            });
            isTrue(pause == 20, "the pause is " + pause + " ticks");
        } finally {
            this.server.space("disable upgrades");
            this.server.space("disable suit_modules");
            this.server.space("disable suit");
        }
    }

    private void eats(TestPlayer player, Location place) throws Exception {
        ItemStack old = BatteryChecks.give("pond_biscuits");
        old.resetData(DataComponentTypes.FOOD);
        old.resetData(DataComponentTypes.CONSUMABLE);
        player.act(() -> {
            player.player().setFoodLevel(10);
            player.player().getInventory().setItemInMainHand(old.asQuantity(3));
            use(player);
            player.player().startUsingItem(EquipmentSlot.HAND);
            return true;
        });
        eventually(
                () -> player.act(
                        () -> player.player().getInventory().getItemInMainHand().getAmount() == 2
                                && player.player().getFoodLevel() == 12),
                "not eaten");
    }

    private long quacks(TestPlayer player) throws Exception {
        return player.act(() -> player.sounds().stream()
                .filter(sound -> sound.contains("entity.chicken.ambient"))
                .count());
    }

    private void quacks(TestPlayer player, Location place) throws Exception {
        try (TestPlayer other = TestPlayer.joined(this.server, "Zuhoerer")) {
            other.teleport(place.clone().add(5, 0, 0));
            player.act(() -> hold(player, Invention.QUACKOPHONE));
            Thread.sleep(500);
            player.act(() -> {
                player.forgetPackets();
                other.forgetPackets();
                return use(player) && use(player);
            });
            isTrue(quacks(player) == 1, "he hears " + quacks(player));
            isTrue(quacks(other) == 1, "the other one hears " + quacks(other));
            quiet(player, other);
            toggleVanish(player);
            player.act(() -> {
                player.player().setCooldown(player.player().getInventory().getItemInMainHand(), 0);
                return use(player);
            });
            isTrue(quacks(player) == 2, "invisible he does not hear himself");
            isTrue(quacks(other) == 1, "it gives him away");
            toggleVanish(player);
        }
    }

    /** The other one does not want to hear it, and then only a little. */
    private void quiet(TestPlayer player, TestPlayer other) throws Exception {
        SettingStore store = JavaPlugin.getPlugin(CyberEnteCore.class).getSettingStore();
        for (Loudness wanted : List.of(Loudness.OFF, Loudness.QUIET)) {
            other.act(() -> {
                store.choose(other.player(), SoundGroup.QUACKS.setting(), wanted);
                other.forgetPackets();
                return true;
            });
            player.act(() -> {
                player.player().setCooldown(player.player().getInventory().getItemInMainHand(), 0);
                player.forgetPackets();
                return use(player);
            });
            isTrue(quacks(player) == 1, "the player does not hear himself");
            isTrue(quacks(other) == (wanted == Loudness.OFF ? 0 : 1), wanted + ": hears " + quacks(other));
        }
    }
    // endregion
}
