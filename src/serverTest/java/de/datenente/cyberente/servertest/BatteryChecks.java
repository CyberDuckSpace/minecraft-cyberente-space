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

import de.datenente.cyberente.core.CyberEnteCore;
import de.datenente.cyberente.space.battery.Charge;
import de.datenente.cyberente.space.battery.DeviceKind;
import de.datenente.cyberente.space.battery.Durability;
import de.datenente.cyberente.space.features.Feature;
import de.datenente.cyberente.space.guns.LaserGun;
import de.datenente.cyberente.space.guns.LaserRifle;
import de.datenente.cyberente.space.mining.MiningDrill;
import de.datenente.cyberente.space.upgrades.Levels;
import io.papermc.paper.ServerBuildInfo;
import io.papermc.paper.datacomponent.DataComponentTypes;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.Callable;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;
import org.bukkit.entity.Zombie;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.AnvilInventory;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.MenuType;
import org.bukkit.plugin.java.JavaPlugin;

/** Battery and wear with a player who really uses the devices. Paper only, see {@link TestPlayer}. */
final class BatteryChecks {

    private static final List<Feature> NEEDED =
            List.of(Feature.SUIT, Feature.SUIT_MODULES, Feature.GUNS, Feature.COMBAT_GEAR, Feature.MINING_TOOLS);

    /** High above everything, on a floor of its own. */
    private static final int HEIGHT = 250;

    private final SpaceServerTest server;

    BatteryChecks(SpaceServerTest server) {
        this.server = server;
    }

    void run() {
        this.server.check("the battery file is written and has no mistakes", () -> {
            isTrue(Files.exists(Path.of("plugins/CyberEnte-Space/battery.json")), "battery.json is missing");
            isTrue(!Files.readString(Path.of("logs/latest.log")).contains("battery.json:"), "a bundled mistake");
        });
        if (ServerBuildInfo.buildInfo().isBrandCompatible(Key.key("papermc", "folia"))) return;
        this.server.check("the devices are switched on", () -> {
            for (Feature feature : NEEDED) this.server.space("enable " + feature.word());
            eventually(() -> give(LaserGun.ID) != null, "no gun");
        });
        with("without batteries nothing is used", this::nothingWhileOff);
        this.server.check("the batteries are switched on", () -> {
            this.server.space("enable battery");
            eventually(() -> this.server.answer("cyberente help suit").contains("Akku"), "no help");
        });
        with("a shot drains the gun, and an empty one stays silent", this::shoots);
        with("a drill wears while it mines", this::mines);
        with("an empty blade is weak, and a worn one does not break", this::strikes);
        with("a second device is not lost on the anvil", this::keepsOnAnvil);
        with("a battery is gone from the look when it is switched off", this::hides);
        this.server.check("the devices are switched off", () -> {
            for (Feature feature : NEEDED.reversed()) this.server.space("disable " + feature.word());
            eventually(() -> give(LaserGun.ID) == null, "still on");
        });
    }

    @FunctionalInterface
    private interface Check {
        void run(TestPlayer player) throws Exception;
    }

    private void with(String name, Check check) {
        this.server.check(name, () -> {
            try (TestPlayer player = TestPlayer.joined(this.server, "Akku")) {
                Location floor = this.server.onServer(() -> prepare(player.player()));
                player.teleport(floor);
                check.run(player);
            }
        });
    }

    private static Location prepare(Player player) {
        player.setGameMode(GameMode.SURVIVAL);
        player.getInventory().clear();
        Block block = player.getWorld().getBlockAt(8, HEIGHT, 8);
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) block.getRelative(x, 0, z).setType(Material.OBSIDIAN);
        }
        return block.getLocation().add(0.5, 1, 0.5);
    }

    // region Items
    static ItemStack give(String id) {
        return JavaPlugin.getPlugin(CyberEnteCore.class)
                .getExtraItems()
                .create(id)
                .orElse(null);
    }

    static ItemStack held(TestPlayer player) {
        return player.player().getInventory().getItemInMainHand();
    }

    static boolean shows(ItemStack item, String text) {
        return Objects.requireNonNullElse(item.lore(), List.<Component>of()).stream()
                .map(PlainTextComponentSerializer.plainText()::serialize)
                .anyMatch(line -> line.contains(text));
    }

    /** Puts it into the hand as used as this. */
    private boolean hold(TestPlayer player, ItemStack item, DeviceKind kind, Charge charge) {
        charge.save(item, kind);
        player.player().getInventory().setItemInMainHand(item);
        return true;
    }

    private <T> T on(Callable<T> action) throws Exception {
        return this.server.onServer(action);
    }
    // endregion

    // region Checks
    private static boolean shoot(TestPlayer player) {
        Player shooter = player.player();
        ItemStack gun = shooter.getInventory().getItemInMainHand();
        shooter.setCooldown(gun, 0);
        new PlayerInteractEvent(shooter, Action.RIGHT_CLICK_AIR, gun, null, BlockFace.SELF, EquipmentSlot.HAND)
                .callEvent();
        return shooter.hasCooldown(gun);
    }

    private void nothingWhileOff(TestPlayer player) throws Exception {
        on(() -> {
            ItemStack gun = give(LaserGun.ID);
            player.player().getInventory().setItemInMainHand(gun);
            for (int shot = 0; shot < 5; shot++) isTrue(shoot(player), "no shot");
            isTrue(held(player).equals(gun), "changed: " + held(player));
            return true;
        });
    }

    private void shoots(TestPlayer player) throws Exception {
        LaserRifle rifle = new LaserRifle(this.server.texts());
        ItemStack better = on(() -> rifle.withLevels(give(LaserRifle.ID), Levels.single(2)));
        on(() -> hold(player, better, DeviceKind.LASER_RIFLE, new Charge(0, 0)));
        eventually(() -> on(() -> shows(held(player), "100 %")), "a full one shows nothing");
        on(() -> {
            // 60 shots with one charge
            for (int shot = 0; shot < 6; shot++) isTrue(shoot(player), "no shot");
            Charge charge = Charge.of(held(player), DeviceKind.LASER_RIFLE);
            isTrue(charge.equals(new Charge(10, 0)), "after six shots " + charge);
            isTrue(shows(held(player), "90 %"), "lore " + held(player).lore());
            isTrue(held(player).getData(DataComponentTypes.DAMAGE) == 10, "no bar");
            isTrue(rifle.levels(held(player)).equals(Levels.single(2)), "the levels are lost");
            return true;
        });
        on(() -> hold(player, better.clone(), DeviceKind.LASER_RIFLE, new Charge(100, 3)));
        on(() -> {
            isTrue(!shoot(player), "an empty one shoots");
            isTrue(rifle.levels(held(player)).equals(Levels.single(2)), "the levels are lost");
            return hold(player, better.clone(), DeviceKind.LASER_RIFLE, new Charge(0, 100));
        });
        on(() -> {
            isTrue(!shoot(player), "a worn one shoots");
            player.player().setGameMode(GameMode.CREATIVE);
            isTrue(shoot(player), "not even in creative mode");
            player.player().setGameMode(GameMode.SURVIVAL);
            ItemStack lent = rifle.lend("outside:test");
            player.player().getInventory().setItemInMainHand(lent);
            for (int shot = 0; shot < 6; shot++) isTrue(shoot(player), "a lent one does not shoot");
            isTrue(held(player).equals(lent), "a lent one is used: " + held(player));
            return true;
        });
    }

    private void mines(TestPlayer player) throws Exception {
        on(() -> hold(player, give(MiningDrill.ID), DeviceKind.MINING_DRILL, new Charge(99, 7)));
        on(() -> {
            Block stone = player.player().getLocation().getBlock().getRelative(1, 0, 0);
            int broken = 0;
            // 800 blocks with one charge: with the last percent about eight
            for (int block = 0; block < 12; block++) {
                stone.setType(Material.STONE);
                if (player.player().breakBlock(stone)) broken++;
            }
            isTrue(broken == 8, "blocks with the last percent: " + broken);
            isTrue(Charge.of(held(player), DeviceKind.MINING_DRILL).equals(new Charge(100, 7)), "" + held(player));
            return true;
        });
    }

    private void strikes(TestPlayer player) throws Exception {
        double full = hit(player, new Charge(0, 0));
        double empty = hit(player, new Charge(100, 0));
        isTrue(full > 4 && empty <= 1 && empty > 0, "damage " + full + ", empty " + empty);
        on(() -> {
            ItemStack blade = held(player);
            int most = blade.getData(DataComponentTypes.MAX_DAMAGE);
            blade.setData(DataComponentTypes.DAMAGE, most - 3);
            for (int hit = 0; hit < 9; hit++) player.player().damageItemStack(EquipmentSlot.HAND, 1);
            isTrue(Durability.spare(held(player)) == 0, "broken or not worn: " + held(player));
            isTrue(Charge.of(held(player), DeviceKind.ENERGY_BLADE).isWornOut(), "still works");
            return true;
        });
    }

    private double hit(TestPlayer player, Charge charge) throws Exception {
        on(() -> hold(player, give("energy_blade"), DeviceKind.ENERGY_BLADE, charge));
        return on(() -> {
            Player attacker = player.player();
            Zombie zombie = attacker.getWorld().spawn(attacker.getLocation().add(1, 0, 0), Zombie.class, one -> {
                one.setAI(false);
                one.getEquipment().clear();
            });
            double before = zombie.getHealth();
            // His attack never gets its full strength: nothing ticks him
            zombie.damage(7, attacker);
            double damage = before - zombie.getHealth();
            zombie.remove();
            return damage;
        });
    }

    private void keepsOnAnvil(TestPlayer player) throws Exception {
        on(() -> {
            hold(player, give(LaserGun.ID), DeviceKind.LASER_GUN, new Charge(50, 0));
            return true;
        });
        eventually(() -> on(() -> shows(held(player), "50 %")), "no bar");
        on(() -> {
            var view = MenuType.ANVIL.create(player.player(), Component.text("anvil"));
            player.player().openInventory(view);
            AnvilInventory anvil = (AnvilInventory) view.getTopInventory();
            anvil.setFirstItem(held(player).clone());
            anvil.setSecondItem(held(player).clone());
            return true;
        });
        // The game looks at it in the same tick
        on(() -> {
            AnvilInventory anvil = (AnvilInventory) player.window();
            isTrue(anvil.getResult() == null || anvil.getResult().isEmpty(), "two became " + anvil.getResult());
            anvil.clear();
            return true;
        });
    }

    private void hides(TestPlayer player) throws Exception {
        ItemStack plain = on(() -> give(LaserGun.ID));
        on(() -> hold(player, plain.clone(), DeviceKind.LASER_GUN, new Charge(0, 0)));
        eventually(() -> on(() -> shows(held(player), "Akku")), "it never came");
        this.server.space("disable battery");
        eventually(() -> on(() -> held(player).equals(plain)), "not as before");
    }
    // endregion
}
