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
import de.datenente.cyberente.space.features.Feature;
import de.datenente.cyberente.space.guns.LaserGun;
import de.datenente.cyberente.space.mining.MiningDrill;
import de.datenente.cyberente.space.mining.MiningLaser;
import java.util.List;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockDamageAbortEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * What others are told about a device in the hand of a player: recoil and work for the resource pack, and in the end the item
 * itself. Paper only, as Folia has no real players without a client.
 */
final class HandMotionChecks {

    private static final List<Feature> NEEDED = List.of(Feature.GUNS, Feature.MINING_TOOLS);

    private final SpaceServerTest server;

    HandMotionChecks(SpaceServerTest server) {
        this.server = server;
    }

    void run() {
        if (JavaPlugin.getPlugin(CyberEnteCore.class).getPlatform().isFolia()) return;
        this.server.check("others see how the devices move", () -> {
            for (Feature feature : NEEDED) this.server.space("enable " + feature.word());
            try (TestPlayer player = TestPlayer.joined(this.server, "Shooter");
                    TestPlayer other = TestPlayer.joined(this.server, "Watcher")) {
                Location floor = this.server.onServer(() -> BatteryChecks.prepare(player.player()));
                player.teleport(floor);
                other.teleport(floor.clone().add(1, 0, 1));
                eventually(
                        () -> this.server.onServer(
                                () -> player.player().getTrackedBy().contains(other.player())),
                        "nobody sees the player");
                shoots(player, other);
                drills(player, other);
                beams(player, other);
            } finally {
                for (Feature feature : NEEDED) this.server.space("disable " + feature.word());
            }
        });
    }

    /** What the game of a Bedrock player is told about the own device, and what it shows of the others. */
    void bedrock() {
        if (JavaPlugin.getPlugin(CyberEnteCore.class).getPlatform().isFolia()) return;
        this.server.check("Bedrock is told how the devices move", () -> {
            for (Feature feature : NEEDED) this.server.space("enable " + feature.word());
            try (TestPlayer player = TestPlayer.onBedrock(this.server, "BedrockShooter");
                    TestPlayer other = TestPlayer.onBedrock(this.server, "BedrockWatcher");
                    TestPlayer java = TestPlayer.joined(this.server, "JavaShooter")) {
                Location floor = this.server.onServer(() -> BatteryChecks.prepare(player.player()));
                player.teleport(floor);
                other.teleport(floor.clone().add(1, 0, 1));
                java.teleport(floor.clone().add(-1, 0, -1));
                eventually(
                        () -> this.server.onServer(
                                () -> player.player().getTrackedBy().contains(other.player())
                                        && java.player().getTrackedBy().contains(other.player())),
                        "nobody sees the player");
                hold(player, other, LaserGun.ID);
                isTrue(shot(player, other).equals(List.of(1f, 0f)), "seen " + numbers(seen(player, other)));
                isTrue(cooldown(player, "laser_gun") == 15, "its own pause: " + cooldowns(player));
                isTrue(cooldown(player, "laser_gun_charge") == 30, "how long it is: " + cooldowns(player));
                hold(java, other, LaserGun.ID);
                shot(java, other);
                isTrue(!cooldowns(java).contains("_charge"), "Java is told too: " + cooldowns(java));
                glows(player, other);
            } finally {
                for (Feature feature : NEEDED) this.server.space("disable " + feature.word());
            }
        });
    }

    private List<Float> shot(TestPlayer player, TestPlayer other) throws Exception {
        this.server.onServer(() -> {
            click(player.player(), Action.RIGHT_CLICK_AIR, null);
            return true;
        });
        Thread.sleep(1200);
        // The item itself comes as well if its battery has changed
        List<Float> numbers = numbers(seen(player, other));
        return numbers.subList(Math.max(0, numbers.indexOf(1f)), numbers.size());
    }

    private void glows(TestPlayer player, TestPlayer other) throws Exception {
        ItemStack laser = hold(player, other, MiningLaser.ID);
        this.server.onServer(() -> {
            click(player.player(), Action.RIGHT_CLICK_AIR, null);
            return true;
        });
        isTrue(cooldown(player, "works") > 100, "it does not glow: " + cooldowns(player));
        eventually(() -> numbers(seen(player, other)).contains(1f), "others do not see it");
        eventually(() -> laser.equals(last(player, other)), "it glows for ever");
        isTrue(cooldown(player, "works") <= 1, "it glows for ever in the own hand: " + cooldowns(player));
    }

    private String cooldowns(TestPlayer player) throws Exception {
        return this.server.onServer(() -> player.content("ClientboundCooldownPacket"));
    }

    /** What is left of it in the game of the player, the last time the server said something; -1 if it never did. */
    private int cooldown(TestPlayer player, String name) throws Exception {
        return this.server.onServer(() -> {
            int found = -1;
            for (Object sent : player.packets().toList()) {
                if (!sent.getClass().getSimpleName().equals("ClientboundCooldownPacket")) continue;
                int ticks = (int) TestPlayer.call(sent, "duration");
                boolean isIt = TestPlayer.call(sent, "cooldownGroup").toString().equals("cyberente:" + name);
                // At the end there is another one with 0
                if (isIt && (ticks > 0 || found < 0 || name.equals("works"))) found = ticks;
            }
            return found;
        });
    }

    /** With a fresh device in the hand, which others have seen already. */
    private ItemStack hold(TestPlayer player, TestPlayer other, String id) throws Exception {
        eventually(() -> BatteryChecks.give(id) != null, "no " + id);
        ItemStack item = BatteryChecks.give(id);
        this.server.onServer(() -> {
            player.player().getInventory().setItemInMainHand(item);
            player.tick();
            return true;
        });
        eventually(() -> item.equals(last(player, other)), "others do not see " + id);
        forget(player, other);
        return item;
    }

    private void forget(TestPlayer player, TestPlayer other) throws Exception {
        this.server.onServer(() -> {
            player.forgetPackets();
            other.forgetPackets();
            return true;
        });
    }

    private List<ItemStack> seen(TestPlayer player, TestPlayer other) throws Exception {
        return this.server.onServer(() -> other.handsOf(player.player()));
    }

    private ItemStack last(TestPlayer player, TestPlayer other) throws Exception {
        List<ItemStack> seen = seen(player, other);
        return seen.isEmpty() ? null : seen.getLast();
    }

    private static List<Float> numbers(List<ItemStack> items) {
        return items.stream()
                .map(item -> item.getItemMeta().getCustomModelDataComponent().getFloats())
                .map(floats -> floats.isEmpty() ? 0f : floats.getFirst())
                .toList();
    }

    private static void click(Player player, Action action, Block block) {
        ItemStack item = player.getInventory().getItemInMainHand();
        BlockFace face = block == null ? BlockFace.SELF : BlockFace.UP;
        new PlayerInteractEvent(player, action, item, block, face, EquipmentSlot.HAND).callEvent();
    }

    /** The item changes with the shot, as a battery does. */
    private void shoots(TestPlayer player, TestPlayer other) throws Exception {
        ItemStack gun = hold(player, other, LaserGun.ID);
        ItemStack used = gun.clone();
        used.editMeta(meta -> meta.lore(List.of(Component.text("99 %"))));
        this.server.onServer(() -> {
            click(player.player(), Action.RIGHT_CLICK_AIR, null);
            isTrue(player.player().hasCooldown(gun), "no shot");
            player.player().getInventory().setItemInMainHand(used);
            player.tick();
            return true;
        });
        Thread.sleep(1500);
        List<ItemStack> seen = seen(player, other);
        List<Float> numbers = numbers(seen);
        // First the one that has changed, then the shot
        isTrue(seen.size() == 6 && numbers.getFirst() == 0 && numbers.get(1) == 1, "seen " + numbers);
        isTrue(
                numbers.subList(1, 6)
                        .equals(numbers.subList(1, 6).stream()
                                .sorted((a, b) -> Float.compare(b, a))
                                .toList()),
                "order " + numbers);
        isTrue(seen.getLast().equals(used), "in the end " + seen.getLast());
        List<String> look = gun.getItemMeta().getCustomModelDataComponent().getStrings();
        for (ItemStack item : seen) {
            isTrue(item.getType() == gun.getType(), "another item: " + item);
            isTrue(item.getItemMeta().getCustomModelDataComponent().getStrings().equals(look), "another look: " + item);
        }
        this.server.onServer(() -> {
            isTrue(player.player().getInventory().getItemInMainHand().equals(used), "the item has changed");
            isTrue(player.handsOf(player.player()).isEmpty(), "the shooter got it, too");
            return true;
        });
    }

    private void drills(TestPlayer player, TestPlayer other) throws Exception {
        ItemStack drill = hold(player, other, MiningDrill.ID);
        Block floor = this.server.onServer(
                () -> player.player().getLocation().getBlock().getRelative(BlockFace.DOWN));
        this.server.onServer(() -> {
            floor.setType(Material.STONE);
            click(player.player(), Action.LEFT_CLICK_BLOCK, floor);
            return true;
        });
        Thread.sleep(1000);
        List<ItemStack> seen = seen(player, other);
        isTrue(numbers(seen).equals(List.of(1f)), "it does not turn: " + numbers(seen));
        isTrue(
                seen.getFirst().getItemMeta().getItemModel().equals(Material.IRON_PICKAXE.getKey()),
                "without the pack it is no pickaxe: " + seen);
        // The next block follows, so it goes on
        this.server.onServer(() -> {
            isTrue(player.player().breakBlock(floor), "not mined");
            return true;
        });
        Thread.sleep(250);
        this.server.onServer(() -> {
            floor.setType(Material.STONE);
            click(player.player(), Action.LEFT_CLICK_BLOCK, floor);
            return true;
        });
        Thread.sleep(1000);
        isTrue(numbers(seen(player, other)).stream().allMatch(number -> number == 1), "it stops in between");
        this.server.onServer(() -> new BlockDamageAbortEvent(player.player(), floor, drill).callEvent());
        eventually(() -> drill.equals(last(player, other)), "it does not stop");
        // Somebody is against it, and the button goes up before the next block
        forget(player, other);
        this.server.onServer(() -> {
            click(player.player(), Action.LEFT_CLICK_BLOCK, floor);
            return true;
        });
        eventually(() -> numbers(seen(player, other)).contains(1f), "it does not turn again");
        this.server.onServer(() -> {
            BlockBreakEvent refused = new BlockBreakEvent(floor, player.player());
            refused.setCancelled(true);
            return refused.callEvent();
        });
        eventually(() -> drill.equals(last(player, other)), "it turns for ever after a refused block");
        this.server.onServer(() -> {
            floor.setType(Material.OBSIDIAN);
            return true;
        });
    }

    private void beams(TestPlayer player, TestPlayer other) throws Exception {
        ItemStack laser = hold(player, other, MiningLaser.ID);
        this.server.onServer(() -> {
            click(player.player(), Action.RIGHT_CLICK_AIR, null);
            return true;
        });
        eventually(() -> numbers(seen(player, other)).contains(1f), "it does not glow");
        // Nobody holds the button
        eventually(() -> laser.equals(last(player, other)), "it glows for ever");
    }
}
