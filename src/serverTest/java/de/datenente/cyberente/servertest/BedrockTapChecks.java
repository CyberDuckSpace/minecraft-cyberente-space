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

import de.datenente.cyberente.space.battery.Charge;
import de.datenente.cyberente.space.battery.DeviceKind;
import de.datenente.cyberente.space.battery.charging.EnergyCell;
import de.datenente.cyberente.space.features.Feature;
import de.datenente.cyberente.space.gravity.GravityLaser;
import de.datenente.cyberente.space.guns.LaserGun;
import de.datenente.cyberente.space.mining.MiningLaser;
import java.util.List;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Cow;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Husk;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.inventory.ItemStack;

/** On a phone there is no right click into the air: a tap uses what one holds, and a slot of the hotbar is a button. */
final class BedrockTapChecks {

    private static final List<Feature> NEEDED = List.of(
            Feature.SUIT,
            Feature.SUIT_MODULES,
            Feature.GUNS,
            Feature.MINING_TOOLS,
            Feature.BATTERY,
            Feature.MISSIONS,
            Feature.GRAVITY_LASER,
            Feature.VEHICLE,
            Feature.CARS,
            Feature.FLAGS);

    /** Longer than the pause of a gun or a cell, and than getting into a car. */
    private static final long PAUSE_MILLIS = 3000;

    private static final int PLACE = 72;
    private static final int HEIGHT = 230;
    private static final int SIZE = 5;

    private final SpaceServerTest server;

    BedrockTapChecks(SpaceServerTest server) {
        this.server = server;
    }

    private interface Scene {
        void play(BedrockPlayer player, Location floor) throws Exception;
    }

    void run() {
        this.server.check("Bedrock: devices, cars and flags are switched on", () -> {
            for (Feature feature : NEEDED) this.server.space("enable " + feature.word());
            eventually(
                    () -> give(EnergyCell.ID) != null && give(LaserGun.ID) != null && give("vehicle") != null,
                    "no items");
        });
        check("a tap uses up one energy cell", "Cell", this::charges);
        check("a tap shoots, also at somebody", "Gun", this::shoots);
        check("a tap switches the mining laser on and off", "Laser", this::mines);
        check("a tap takes a monster with the gravity laser, the next one throws it", "Heavy", this::throwsMonster);
        check("a car is driven with taps on the hotbar and never lost", "Car", this::drives);
        if (ServerTestPlugin.DATABASE) check("he sees the flag his client can draw", "Flag", this::seesFlag);
        this.server.check("Bedrock: devices, cars and flags are switched off", () -> {
            for (Feature feature : NEEDED.reversed()) this.server.space("disable " + feature.word());
        });
    }

    private void check(String name, String player, Scene scene) {
        this.server.check("Bedrock: " + name, () -> {
            try (BedrockPlayer bedrock = BedrockPlayer.joined(this.server, "Bed" + player)) {
                Location floor = this.server.onServer(() -> prepare(bedrock.player()));
                floor.setYaw(-90);
                floor.setPitch(0);
                bedrock.client().teleport(floor);
                scene.play(bedrock, floor);
            }
        });
    }

    /** Far from the spawn, which is protected, with a floor to stand on. */
    private static Location prepare(Player player) {
        player.setGameMode(GameMode.SURVIVAL);
        player.getInventory().clear();
        Block middle = player.getServer().getWorlds().getFirst().getBlockAt(PLACE, HEIGHT, PLACE);
        for (int x = -SIZE; x <= SIZE; x++) {
            for (int z = -SIZE; z <= SIZE; z++) middle.getRelative(x, 0, z).setType(Material.OBSIDIAN);
        }
        return middle.getLocation().add(0.5, 1, 0.5);
    }

    private void tap(BedrockPlayer player) throws Exception {
        this.server.onServer(() -> {
            player.tap();
            return true;
        });
    }

    private static ItemStack held(BedrockPlayer player) {
        return player.player().getInventory().getItemInMainHand();
    }

    // region Devices
    private void charges(BedrockPlayer player, Location floor) throws Exception {
        this.server.onServer(() -> {
            ItemStack gun = give(LaserGun.ID);
            new Charge(100, 7).save(gun, DeviceKind.LASER_GUN);
            player.player().getInventory().setItem(5, gun);
            player.player().getInventory().setItemInMainHand(give(EnergyCell.ID).asQuantity(3));
            player.tap();
            // Everything a phone sends for one tap on a block
            player.tap(floor.getBlock().getRelative(0, -1, 0));
            return true;
        });
        this.server.onServer(() -> {
            Charge charge = Charge.of(player.player().getInventory().getItem(5), DeviceKind.LASER_GUN);
            isTrue(charge.equals(new Charge(0, 7)), "the gun has " + charge);
            isTrue(held(player).getAmount() == 2, "cells left: " + held(player).getAmount());
            return true;
        });
        Thread.sleep(PAUSE_MILLIS);
        tap(player);
        int left = this.server.onServer(() -> held(player).getAmount());
        isTrue(left == 2, "used for nothing: " + left);
    }

    private void shoots(BedrockPlayer player, Location floor) throws Exception {
        Cow cow = this.server.onServer(() -> {
            player.player().getInventory().setItemInMainHand(give(LaserGun.ID));
            player.tap();
            return floor.getWorld()
                    .spawn(floor.clone().add(2, 0, 0), Cow.class, CreatureSpawnEvent.SpawnReason.CUSTOM, spawned -> {
                        spawned.setAI(false);
                        spawned.setSilent(true);
                    });
        });
        try {
            isTrue(shots(player) == 1, "shots of a tap into the air: " + shots(player));
            // At the middle of the cow
            floor.setPitch(25);
            player.client().teleport(floor);
            // Nobody counts the pauses of a player without a client
            this.server.onServer(() -> {
                isTrue(player.player().hasCooldown(held(player)), "no pause");
                player.player().setCooldown(held(player), 0);
                return true;
            });
            double health = this.server.onServer(cow::getHealth);
            this.server.onServer(() -> {
                player.tap(cow);
                return true;
            });
            isTrue(shots(player) == 2, "shots after a tap on a cow: " + shots(player) + "; " + player.chat());
            eventually(() -> this.server.onServer(cow::getHealth) < health, "the shot does not hit");
        } finally {
            this.server.onServer(() -> {
                cow.remove();
                return true;
            });
        }
        try (TestPlayer java = TestPlayer.joined(this.server, "JavaGun")) {
            java.teleport(floor);
            this.server.onServer(() -> {
                java.player().getInventory().setItemInMainHand(give(LaserGun.ID));
                TestPlayer.call(
                        java.listener(),
                        "handleAnimate",
                        TestPlayer.create(
                                "net.minecraft.network.protocol.game.ServerboundSwingPacket",
                                TestPlayer.constant("net.minecraft.world.InteractionHand", "MAIN_HAND")));
                ItemStack gun = java.player().getInventory().getItemInMainHand();
                isTrue(!java.player().hasCooldown(gun), "a left click shoots on Java");
                return true;
            });
        }
    }

    /** Since he came; each has a sound. */
    private int shots(BedrockPlayer player) throws Exception {
        return this.server.onServer(() -> {
            int found = 0;
            for (Object sent : player.client().packets().toList()) {
                if (!sent.getClass().getSimpleName().equals("ClientboundSoundPacket")) continue;
                if (TestPlayer.call(sent, "getSound").toString().contains("blaze.shoot")) found++;
            }
            return found;
        });
    }

    private void mines(BedrockPlayer player, Location floor) throws Exception {
        Block near = floor.getBlock().getRelative(3, 1, 0);
        this.server.onServer(() -> {
            near.setType(Material.STONE);
            player.player().getInventory().setItemInMainHand(give(MiningLaser.ID));
            player.tap(near);
            return true;
        });
        eventually(() -> this.server.onServer(near::isEmpty), "the beam mines nothing");
        // A held finger or a second event of the same tap must not switch it off at once
        Thread.sleep(PAUSE_MILLIS);
        tap(player);
        Thread.sleep(PAUSE_MILLIS);
        this.server.onServer(() -> {
            near.setType(Material.STONE);
            return true;
        });
        Thread.sleep(2 * PAUSE_MILLIS);
        boolean isThere = this.server.onServer(() -> near.getType() == Material.STONE);
        this.server.onServer(() -> {
            near.setType(Material.AIR);
            return true;
        });
        isTrue(isThere, "the beam goes on after the second tap");
    }

    private void throwsMonster(BedrockPlayer player, Location floor) throws Exception {
        Husk husk = this.server.onServer(() -> {
            player.player().getInventory().setItemInMainHand(give(GravityLaser.ID));
            return floor.getWorld()
                    .spawn(floor.clone().add(4, 0, 0), Husk.class, CreatureSpawnEvent.SpawnReason.CUSTOM, spawned -> {
                        spawned.setSilent(true);
                        spawned.setAdult();
                    });
        });
        try {
            player.forget();
            this.server.onServer(() -> {
                player.tap(husk);
                return true;
            });
            player.reads("Tippen wegschleudern");
            Thread.sleep(PAUSE_MILLIS);
            double before = this.server.onServer(() -> husk.getLocation().distance(floor));
            isTrue(before < 8, "not held, but far away: " + before);
            tap(player);
            eventually(
                    () -> this.server.onServer(
                            () -> !husk.isValid() || husk.getLocation().distance(floor) > before + 4),
                    "not thrown");
        } finally {
            this.server.onServer(() -> {
                husk.remove();
                return true;
            });
        }
    }
    // endregion

    // region Car
    private void drives(BedrockPlayer player, Location floor) throws Exception {
        Block ground = floor.getBlock().getRelative(0, -1, 0);
        this.server.onServer(() -> {
            player.player().getInventory().setItem(4, give("vehicle"));
            player.player().getInventory().setItem(0, ItemStack.of(Material.DIAMOND, 3));
            player.tapSlot(4);
            player.tap(ground.getRelative(3, 0, 0));
            return true;
        });
        eventually(() -> this.server.roots(floor) == 1, "no car");
        isTrue(this.server.onServer(() -> held(player).isEmpty()), "the item is still there");
        Thread.sleep(500);
        this.server.onServer(() -> {
            player.client().rightClick(hitbox(floor));
            return true;
        });
        eventually(() -> this.server.onServer(() -> player.player().isInsideVehicle()), "not in the car");
        isTrue(slot(player) == 0, "rests on " + slot(player));
        Thread.sleep(PAUSE_MILLIS);
        opensBoard(player);
        // Shift gets out
        this.server.onServer(() -> {
            player.sneak(true);
            return true;
        });
        eventually(() -> !this.server.onServer(() -> player.player().isInsideVehicle()), "still in the car");
        this.server.onServer(() -> {
            player.sneak(false);
            return true;
        });
        isTrue(slot(player) == 4, "not the slot from before: " + slot(player));
        int diamonds = this.server.onServer(() -> player.client().count(ItemStack.of(Material.DIAMOND)));
        isTrue(diamonds == 3, "the real items are gone: " + diamonds);
        packs(player, floor);
    }

    /** One of the slots is the menu; whichever is tapped, he rests on the first one again. */
    private void opensBoard(BedrockPlayer player) throws Exception {
        for (int slot = 1; slot < 8; slot++) {
            player.forget();
            int tapped = slot;
            this.server.onServer(() -> {
                player.tapSlot(tapped);
                return true;
            });
            isTrue(slot(player) == 0, "stays on " + slot);
            BedrockForm board = player.newest();
            if (board == null) continue;
            List<String> problems = board.problems();
            isTrue(problems.isEmpty(), problems + " in " + board.all(" | "));
            board.close();
            player.noForm();
            return;
        }
        throw new AssertionError("no slot opens the menu");
    }

    /** On foot with the menu; an old form does not give a second one. */
    private void packs(BedrockPlayer player, Location floor) throws Exception {
        player.forget();
        this.server.onServer(() -> {
            player.useSneaking(hitbox(floor));
            return true;
        });
        BedrockForm menu = player.form("Einpacken");
        menu.press("Einpacken");
        eventually(() -> this.server.roots(floor) == 0, "still there");
        menu.press("Einpacken");
        Thread.sleep(500);
        int items = this.server.onServer(() -> {
            int found = 0;
            for (ItemStack item : player.player().getInventory().getContents()) {
                if (item != null && item.getType() != Material.DIAMOND) found += item.getAmount();
            }
            return found;
        });
        isTrue(items == 1, "cars in the inventory: " + items);
    }

    private int slot(BedrockPlayer player) throws Exception {
        return this.server.onServer(() -> player.player().getInventory().getHeldItemSlot());
    }

    private static Entity hitbox(Location floor) {
        return floor.getNearbyEntitiesByType(Interaction.class, 6).stream()
                .findFirst()
                .orElseThrow(() -> new AssertionError("nothing to click"));
    }
    // endregion

    private void seesFlag(BedrockPlayer player, Location floor) throws Exception {
        World world = floor.getWorld();
        // High enough for the cloth
        Block mast = floor.getBlock().getRelative(2, 4, 2);
        try (TestPlayer java = TestPlayer.joined(this.server, "JavaFlag")) {
            java.teleport(floor);
            try {
                eventually(
                        () -> this.server.onServer(() -> {
                            mast.setType(Material.OAK_FENCE);
                            player.player().getInventory().setItemInMainHand(FlagChecks.item());
                            player.tap(mast);
                            return !flags(world, mast, player.player()).isEmpty();
                        }),
                        "");
            } catch (AssertionError none) {
                List<Entity> around =
                        this.server.onServer(() -> List.copyOf(world.getNearbyEntities(mast.getLocation(), 4, 4, 4)));
                throw new AssertionError("no flag for Bedrock, but " + around + "; chat: " + player.chat());
            }
            this.server.onServer(() -> {
                isTrue(flags(world, mast, java.player()).isEmpty(), "Java sees both");
                return true;
            });
        } finally {
            this.server.onServer(() -> {
                player.player().setGameMode(GameMode.CREATIVE);
                return player.player().breakBlock(mast);
            });
        }
    }

    /** Stands with a flag that this player gets. */
    private static List<ArmorStand> flags(World world, Block mast, Player player) {
        return world.getNearbyEntitiesByType(ArmorStand.class, mast.getLocation(), 3).stream()
                .filter(stand -> stand.getEquipment().getHelmet().getType() == Material.PAPER)
                .filter(player::canSee)
                .toList();
    }
}
