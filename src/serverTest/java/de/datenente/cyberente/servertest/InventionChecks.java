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
import de.datenente.cyberente.space.town.inventions.Invention;
import de.datenente.cyberente.space.town.inventions.InventionItems;
import de.datenente.cyberente.space.vehicles.CarItem;
import de.datenente.cyberente.space.vehicles.CarModels;
import de.datenente.cyberente.space.vehicles.CarTag;
import de.datenente.cyberente.space.vehicles.ShipItems;
import de.datenente.cyberente.space.vehicles.VehiclePaint;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.Callable;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.BlockFace;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Chicken;
import org.bukkit.entity.Player;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffectType;

/** The inventions of Professor Zahnrad with players who really use them. Paper only, see {@link TestPlayer}. */
final class InventionChecks {

    /** High above everything, on a floor of its own. */
    private static final int HEIGHT = 240;

    private static final int LENGTH = 24;

    private final SpaceServerTest server;

    InventionChecks(SpaceServerTest server) {
        this.server = server;
    }

    void run() {
        this.server.check("packed vehicles get another colour and stay what they are", () -> on(this::paints));
        if (SpaceServerTest.FOLIA) return;
        this.server.check("without Quakenburg there are no inventions", () -> {
            for (Invention invention : Invention.values()) {
                isTrue(BatteryChecks.give(invention.id()) == null, invention + " can be given");
            }
        });
        this.server.check("the inventions come with Quakenburg", () -> {
            this.server.space("enable earth");
            this.server.space("enable duck_town");
            eventually(() -> BatteryChecks.give(Invention.POND_BOOTS.id()) != null, "no boots");
            on(InventionChecks::looks);
        });
        with("an umbrella lets somebody fall slowly as long as he holds it", this::floats);
        with("the boots wear while somebody swims", this::wears);
        with("a duckling follows its owner, only one and only while he is there", this::follows);
        with("a duckling gives no invisible player away", this::hides);
        with("the quackophone quacks for everybody near, with a pause", this::quacks);
        with("no invention is used up as something else", this::guards);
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
            try (TestPlayer player = TestPlayer.joined(this.server, "Erfinder")) {
                Location place = on(() -> prepare(player.player()));
                player.teleport(place);
                ScheduledTask life = this.server
                        .getServer()
                        .getGlobalRegionScheduler()
                        .runAtFixedRate(this.server, task -> tick(player), 1, 1);
                try {
                    check.run(player, place);
                } finally {
                    life.cancel();
                }
            }
        });
    }

    private static void tick(TestPlayer player) {
        if (Bukkit.getPlayer(player.id()) == null) return;
        try {
            player.tick();
        } catch (ReflectiveOperationException failure) {
            throw new IllegalStateException(failure);
        }
    }

    private <T> T on(Callable<T> action) throws Exception {
        return this.server.onServer(action);
    }

    private static Location prepare(Player player) {
        player.setGameMode(GameMode.SURVIVAL);
        player.getInventory().clear();
        World world = player.getWorld();
        for (int x = -2; x <= LENGTH; x++) {
            for (int z = -2; z <= 2; z++) world.getBlockAt(x, HEIGHT, z).setType(Material.OBSIDIAN);
        }
        return new Location(world, 0.5, HEIGHT + 1, 0.5);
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
        isTrue(boots.getEnchantmentLevel(Enchantment.DEPTH_STRIDER) == 3, "slow boots: " + boots);
        ItemStack horn = BatteryChecks.give(Invention.QUACKOPHONE.id());
        isTrue(!horn.hasData(DataComponentTypes.INSTRUMENT), "it blows like a horn");
        return true;
    }

    private void guards(TestPlayer player, Location place) throws Exception {
        on(() -> {
            ItemStack duckling = BatteryChecks.give(Invention.WIND_UP_DUCKLING.id());
            ItemStack[] arrow = new ItemStack[9];
            arrow[0] = ItemStack.of(Material.FLINT);
            arrow[3] = ItemStack.of(Material.STICK);
            arrow[6] = duckling;
            ItemStack made = this.server.getServer().craftItem(arrow, place.getWorld(), player.player());
            isTrue(made.isEmpty(), "crafted " + made);
            arrow[6] = ItemStack.of(Material.FEATHER);
            made = this.server.getServer().craftItem(arrow, place.getWorld(), player.player());
            isTrue(made.getType() == Material.ARROW, "no arrows: " + made);
            return true;
        });
    }
    // endregion

    // region What they do
    private static boolean isSlow(TestPlayer player) {
        return player.player().hasPotionEffect(PotionEffectType.SLOW_FALLING);
    }

    private void floats(TestPlayer player, Location place) throws Exception {
        on(() -> hold(player, Invention.FEATHER_UMBRELLA));
        eventually(() -> on(() -> isSlow(player)), "it does nothing");
        Thread.sleep(1500);
        isTrue(on(() -> isSlow(player)), "it ends too early");
        on(() -> {
            player.player()
                    .getInventory()
                    .setItemInOffHand(player.player().getInventory().getItemInMainHand());
            player.player().getInventory().setItemInMainHand(null);
            return true;
        });
        eventually(() -> !on(() -> isSlow(player)), "it does not end");
        // Another time, also after a new start
        on(() -> hold(player, Invention.FEATHER_UMBRELLA));
        eventually(() -> on(() -> isSlow(player)), "only once");
        player.quit();
        player.join();
        Thread.sleep(1500);
        isTrue(on(() -> isSlow(player)), "not after the join");
    }

    private void wears(TestPlayer player, Location place) throws Exception {
        Location far = place.clone().add(LENGTH - 2, 0, 0);
        on(() -> {
            for (Location end : List.of(place, far)) end.getBlock().setType(Material.WATER, false);
            player.player().getInventory().setBoots(BatteryChecks.give(Invention.POND_BOOTS.id()));
            return true;
        });
        Thread.sleep(2000);
        player.teleport(far);
        eventually(
                () -> on(() -> player.player().getInventory().getBoots().getData(DataComponentTypes.DAMAGE) == 1),
                "they do not wear");
        on(() -> {
            for (Location end : List.of(place, far)) end.getBlock().setType(Material.AIR);
            return true;
        });
    }

    /** What the player sees: he has no pack, so it is a chick. */
    private static List<Chicken> chicks(TestPlayer player) {
        return player.player().getWorld().getEntitiesByClass(Chicken.class).stream()
                .filter(chick -> !chick.isAdult() && chick.getLocation().getY() > HEIGHT)
                .filter(chick -> player.player().canSee(chick))
                .toList();
    }

    private int count(TestPlayer player) throws Exception {
        return on(() -> chicks(player).size());
    }

    /** Clicks can only follow each other after a short pause. */
    private void wind(TestPlayer player) throws Exception {
        Thread.sleep(1200);
        on(() -> use(player));
    }

    private void follows(TestPlayer player, Location place) throws Exception {
        on(() -> hold(player, Invention.WIND_UP_DUCKLING));
        wind(player);
        eventually(() -> count(player) == 1, "no duckling");
        isTrue(on(() -> !chicks(player).getFirst().isPersistent()), "it would be saved");
        Location away = place.clone().add(9, 0, 0);
        player.teleport(away);
        eventually(
                () -> on(() -> chicks(player).getFirst().getLocation().distance(away) < 4), "it does not walk along");
        Location far = place.clone().add(LENGTH - 1, 0, 0);
        player.teleport(place);
        Thread.sleep(500);
        player.teleport(far);
        eventually(() -> on(() -> chicks(player).getFirst().getLocation().distance(far) < 4), "it stays behind");
        wind(player);
        eventually(() -> count(player) == 0, "the second click does nothing");
        wind(player);
        eventually(() -> count(player) == 1, "it does not come back");
        on(() -> {
            player.player().getInventory().clear();
            return true;
        });
        eventually(() -> count(player) == 0, "it stays without the item");
        on(() -> hold(player, Invention.WIND_UP_DUCKLING));
        wind(player);
        eventually(() -> count(player) == 1, "no other one");
        World world = place.getWorld();
        player.quit();
        eventually(
                () -> on(() -> world.getEntitiesByClass(Chicken.class).stream()
                        .noneMatch(chick -> chick.getLocation().getY() > HEIGHT)),
                "it stays when he leaves");
    }

    private void hides(TestPlayer player, Location place) throws Exception {
        on(() -> hold(player, Invention.WIND_UP_DUCKLING));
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
        on(() -> JavaPlugin.getPlugin(CyberEnte.class).getServices().getVanish().toggle(player.player()));
    }

    /** Without the pack it is the chicken of the game. */
    private long quacks(TestPlayer player) throws Exception {
        return on(() -> player.sounds().stream()
                .filter(sound -> sound.contains("entity.chicken.ambient"))
                .count());
    }

    private void quacks(TestPlayer player, Location place) throws Exception {
        try (TestPlayer other = TestPlayer.joined(this.server, "Zuhoerer")) {
            other.teleport(place.clone().add(5, 0, 0));
            on(() -> hold(player, Invention.QUACKOPHONE));
            Thread.sleep(500);
            on(() -> {
                player.forgetPackets();
                other.forgetPackets();
                return use(player) && use(player);
            });
            isTrue(quacks(player) == 1, "he hears " + quacks(player));
            isTrue(quacks(other) == 1, "the other one hears " + quacks(other));
            toggleVanish(player);
            on(() -> {
                player.player().setCooldown(player.player().getInventory().getItemInMainHand(), 0);
                return use(player);
            });
            isTrue(quacks(player) == 2, "invisible he does not hear himself");
            isTrue(quacks(other) == 1, "it gives him away");
            toggleVanish(player);
        }
    }
    // endregion
}
