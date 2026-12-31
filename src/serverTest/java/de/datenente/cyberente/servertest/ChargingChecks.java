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

import static de.datenente.cyberente.servertest.BatteryChecks.give;
import static de.datenente.cyberente.servertest.ServerTestPlugin.eventually;
import static de.datenente.cyberente.servertest.ServerTestPlugin.isTrue;

import de.datenente.cyberente.space.battery.BatteryConfig;
import de.datenente.cyberente.space.battery.Charge;
import de.datenente.cyberente.space.battery.ChargeLook;
import de.datenente.cyberente.space.battery.ChargeText;
import de.datenente.cyberente.space.battery.DeviceKind;
import de.datenente.cyberente.space.battery.charging.ChargingPad;
import de.datenente.cyberente.space.battery.charging.EnergyCell;
import de.datenente.cyberente.space.battery.gear.Devices;
import de.datenente.cyberente.space.battery.gear.Repairs;
import de.datenente.cyberente.space.battery.gear.Repairs.Paid;
import de.datenente.cyberente.space.features.Feature;
import de.datenente.cyberente.space.guns.LaserGun;
import de.datenente.cyberente.space.guns.LaserRifle;
import de.datenente.cyberente.space.ores.OreItem;
import de.datenente.cyberente.space.ores.PlanetOre;
import io.papermc.paper.ServerBuildInfo;
import io.papermc.paper.datacomponent.DataComponentTypes;
import java.nio.file.Path;
import java.util.List;
import net.kyori.adventure.key.Key;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.MultipleFacing;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BlockDataMeta;

/** What charges and repairs devices: pads, cells and the bench. */
final class ChargingChecks {

    private static final List<Feature> NEEDED =
            List.of(Feature.SUIT, Feature.SUIT_MODULES, Feature.GUNS, Feature.COMBAT_GEAR, Feature.BATTERY);

    private final SpaceServerTest server;

    ChargingChecks(SpaceServerTest server) {
        this.server = server;
    }

    void run() {
        if (ServerBuildInfo.buildInfo().isBrandCompatible(Key.key("papermc", "folia"))) return;
        this.server.check(
                "without batteries there are no pads and cells",
                () -> isTrue(give(ChargingPad.ID) == null && give(EnergyCell.ID) == null, "can be given"));
        this.server.check("pads and cells are switched on", () -> {
            for (Feature feature : NEEDED) this.server.space("enable " + feature.word());
            eventually(() -> give(ChargingPad.ID) != null && give(EnergyCell.ID) != null, "none");
        });
        this.server.check("pads and cells are crafted", () -> this.server.onServer(this::crafts));
        this.server.check(
                "a pad charges everything, also what is worn, and comes back when it is broken", this::charges);
        this.server.check("a cell charges the emptiest device and is used up", this::usesCell);
        this.server.check("a repair takes away the wear and nothing else", () -> this.server.onServer(this::repairs));
        this.server.check("pads and cells are switched off", () -> {
            for (Feature feature : NEEDED.reversed()) this.server.space("disable " + feature.word());
            eventually(() -> give(ChargingPad.ID) == null, "still on");
        });
    }

    private boolean crafts() {
        // Not from the extra items, there it needs its own feature
        ItemStack crystal = new OreItem(this.server.texts(), PlanetOre.MOON_CRYSTAL, () -> true).create(1);
        ItemStack copper = ItemStack.of(Material.COPPER_INGOT);
        ItemStack dust = ItemStack.of(Material.REDSTONE);
        ItemStack cells = craft(copper, dust, copper, dust, crystal, dust, copper, dust, copper);
        isTrue(cells.equals(give(EnergyCell.ID).asQuantity(2)), "crafted " + cells);
        ItemStack glass = ItemStack.of(Material.GLASS);
        ItemStack iron = ItemStack.of(Material.IRON_BLOCK);
        ItemStack diamond = ItemStack.of(Material.DIAMOND);
        ItemStack redstone = ItemStack.of(Material.REDSTONE_BLOCK);
        ItemStack pad = craft(glass, glass, glass, crystal, diamond, crystal, iron, redstone, iron);
        isTrue(pad.equals(give(ChargingPad.ID)), "crafted " + pad);
        return true;
    }

    private ItemStack craft(ItemStack... grid) {
        return this.server
                .getServer()
                .craftItem(grid, this.server.getServer().getWorlds().getFirst());
    }

    // region Pads
    private void charges() throws Exception {
        try (TestPlayer player = TestPlayer.joined(this.server, "Akku")) {
            Location floor = this.server.onServer(() -> BatteryChecks.prepare(player.player()));
            Block pad = floor.getBlock().getRelative(BlockFace.DOWN);
            this.server.onServer(() -> place(player.player(), pad));
            player.teleport(floor);
            this.server.onServer(() -> {
                carry(player.player(), 0, LaserGun.ID, DeviceKind.LASER_GUN, new Charge(6, 30));
                carry(player.player(), 20, LaserRifle.ID, DeviceKind.LASER_RIFLE, new Charge(4, 0));
                return true;
            });
            eventually(
                    () -> this.server.onServer(() -> isAt(player.player(), 0, DeviceKind.LASER_GUN, new Charge(0, 30))
                            && isAt(player.player(), 20, DeviceKind.LASER_RIFLE, new Charge(0, 0))),
                    "not charged");
            this.server.onServer(() -> breaks(player.player(), pad));
        }
    }

    private static boolean place(Player player, Block pad) {
        ItemStack item = give(ChargingPad.ID);
        // What the game does with a click, without the click
        pad.setBlockData(
                item.getItemMeta() instanceof BlockDataMeta meta
                        ? meta.getBlockData(ChargingPad.MATERIAL)
                        : ChargingPad.MATERIAL.createBlockData());
        isTrue(!ChargingPad.isPad(pad), "a mushroom is a pad");
        new BlockPlaceEvent(
                        pad, pad.getState(), pad.getRelative(BlockFace.DOWN), item, player, true, EquipmentSlot.HAND)
                .callEvent();
        isTrue(ChargingPad.isPad(pad), "no pad");
        var bark = ((MultipleFacing) pad.getBlockData()).getFaces();
        isTrue(bark.size() == 2 && bark.contains(BlockFace.UP) && bark.contains(BlockFace.DOWN), "bark on " + bark);
        return true;
    }

    private static boolean breaks(Player player, Block pad) {
        isTrue(player.breakBlock(pad), "it stays");
        isTrue(!ChargingPad.isPad(pad) && pad.isEmpty(), "still there");
        List<Item> dropped = pad.getWorld().getNearbyEntitiesByType(Item.class, pad.getLocation(), 3).stream()
                // Something else may lie around from the checks before
                .filter(item -> item.getItemStack().getType().name().contains("MUSHROOM"))
                .toList();
        isTrue(
                dropped.size() == 1 && dropped.getFirst().getItemStack().equals(give(ChargingPad.ID)),
                "dropped " + dropped.stream().map(Item::getItemStack).toList());
        dropped.forEach(Item::remove);
        pad.setType(ChargingPad.MATERIAL);
        isTrue(!ChargingPad.isPad(pad), "the mark stays");
        return true;
    }

    private static void carry(Player player, int slot, String id, DeviceKind kind, Charge charge) {
        ItemStack item = give(id);
        charge.save(item, kind);
        player.getInventory().setItem(slot, item);
    }

    private static boolean isAt(Player player, int slot, DeviceKind kind, Charge charge) {
        return Charge.of(player.getInventory().getItem(slot), kind).equals(charge);
    }
    // endregion

    private void usesCell() throws Exception {
        try (TestPlayer player = TestPlayer.joined(this.server, "Akku")) {
            player.teleport(this.server.onServer(() -> BatteryChecks.prepare(player.player())));
            this.server.onServer(() -> {
                Player user = player.player();
                user.getInventory().setItemInMainHand(give(EnergyCell.ID).asQuantity(3));
                click(user);
                isTrue(cells(user) == 3, "used for nothing");
                carry(user, 5, LaserGun.ID, DeviceKind.LASER_GUN, new Charge(50, 0));
                carry(user, 6, LaserRifle.ID, DeviceKind.LASER_RIFLE, new Charge(100, 7));
                click(user);
                isTrue(isAt(user, 6, DeviceKind.LASER_RIFLE, new Charge(0, 7)), "the emptiest stays empty");
                isTrue(isAt(user, 5, DeviceKind.LASER_GUN, new Charge(50, 0)), "both are charged");
                isTrue(cells(user) == 2, "left: " + cells(user));
                // One click can arrive twice
                click(user, false);
                isTrue(cells(user) == 2, "one click takes two");
                user.setGameMode(GameMode.CREATIVE);
                click(user);
                isTrue(cells(user) == 2 && isAt(user, 5, DeviceKind.LASER_GUN, new Charge(0, 0)), "creative");
                user.setGameMode(GameMode.SURVIVAL);
                return true;
            });
        }
    }

    private static int cells(Player player) {
        return player.getInventory().getItemInMainHand().getAmount();
    }

    private static void click(Player player) {
        click(player, true);
    }

    private static void click(Player player, boolean isLater) {
        ItemStack cell = player.getInventory().getItemInMainHand();
        if (isLater) player.setCooldown(cell, 0);
        new PlayerInteractEvent(player, Action.RIGHT_CLICK_AIR, cell, null, BlockFace.SELF, EquipmentSlot.HAND)
                .callEvent();
    }

    private boolean repairs() throws Exception {
        Path folder = Path.of("plugins/CyberEnte-Space");
        BatteryConfig config = BatteryConfig.load(folder, this.server.getLogger());
        ChargeLook look = new ChargeLook(new ChargeText(this.server.texts(), config.warnBelow()));
        Devices devices = new Devices(this.server.texts());
        Repairs repairs = new Repairs(devices, config, look, this.server.texts(), () -> true);

        ItemStack gun = give(LaserGun.ID);
        new Charge(80, 60).save(gun, DeviceKind.LASER_GUN);
        isTrue(repairs.worn(gun) == 60, "worn " + repairs.worn(gun));
        ItemStack better = repairs.repaired(gun, new Paid(DeviceKind.LASER_GUN, 60));
        isTrue(Charge.of(better, DeviceKind.LASER_GUN).equals(new Charge(80, 0)), "" + better);
        isTrue(repairs.worn(gun) == 60, "the old one has changed");

        ItemStack blade = give("energy_blade");
        int most = blade.getData(DataComponentTypes.MAX_DAMAGE);
        blade.setData(DataComponentTypes.DAMAGE, most - 1);
        ItemStack sharp = repairs.repaired(blade, new Paid(DeviceKind.ENERGY_BLADE, repairs.worn(blade)));
        isTrue(sharp.getData(DataComponentTypes.DAMAGE) == 0, "left: " + sharp.getData(DataComponentTypes.DAMAGE));

        Paid paid = new Paid(DeviceKind.JETPACK, 35);
        ItemStack kit = ItemStack.deserializeBytes(repairs.kit(paid).serializeAsBytes());
        isTrue(Repairs.paid(kit).filter(paid::equals).isPresent(), "a kit forgets: " + kit);
        isTrue(Repairs.paid(give(EnergyCell.ID)).isEmpty(), "a cell is a repair");
        return true;
    }
}
