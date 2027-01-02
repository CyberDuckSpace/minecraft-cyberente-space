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
import de.datenente.cyberente.items.ExtraItems;
import de.datenente.cyberente.space.combat.RegionRay;
import de.datenente.cyberente.space.features.Feature;
import de.datenente.cyberente.space.mining.MiningDrill;
import de.datenente.cyberente.space.mining.MiningLaser;
import de.datenente.cyberente.space.mining.MiningTool;
import de.datenente.cyberente.space.ores.DigSpeed;
import de.datenente.cyberente.space.upgrades.Levels;
import de.datenente.cyberente.space.upgrades.MiningPower;
import java.util.List;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.BlockData;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

/** Drill and mining laser as items, and what the beam finds. Mining itself needs a player. */
final class MiningChecks {

    private static final int HEIGHT = 230;

    private final SpaceServerTest server;

    MiningChecks(SpaceServerTest server) {
        this.server = server;
    }

    void run() {
        this.server.check("the mining tools are switched on and off", () -> {
            isTrue(items().create(MiningDrill.ID).isEmpty(), "they can be given while they are off");
            this.server.space("enable " + Feature.MINING_TOOLS.word());
            eventually(() -> items().create(MiningDrill.ID).isPresent(), "still off");
            isTrue(items().create(MiningLaser.ID).isPresent(), "no laser");
            this.server.space("disable " + Feature.MINING_TOOLS.word());
            eventually(() -> items().create(MiningLaser.ID).isEmpty(), "still on");
        });
        this.server.check("the mining tools are tools for the game", () -> this.server.onServer(this::tools));
        this.server.check("the beam finds the block and its side", this::aims);
    }

    private static ExtraItems items() {
        return JavaPlugin.getPlugin(CyberEnteCore.class).getExtraItems();
    }

    private boolean tools() {
        MiningDrill drill = new MiningDrill(this.server.texts());
        MiningLaser laser = new MiningLaser(this.server.texts());
        BlockData ore = Material.DEEPSLATE_IRON_ORE.createBlockData();
        BlockData obsidian = Material.OBSIDIAN.createBlockData();
        isTrue(ore.isPreferredTool(drill.create()) && ore.isPreferredTool(laser.create()), "no ore");
        isTrue(!obsidian.isPreferredTool(drill.create()), "the drill mines obsidian");
        isTrue(obsidian.isPreferredTool(laser.create()), "the laser does not mine obsidian");
        double iron = DigSpeed.of(ore, ItemStack.of(Material.IRON_PICKAXE));
        isTrue(Math.abs(DigSpeed.of(ore, drill.create()) - iron) < 1e-6, "not like an iron pickaxe");
        for (MiningTool tool : List.of(drill, laser)) {
            ItemStack plain = tool.create();
            isTrue(plain.getType().getMaxDurability() == 0, "it wears out");
            isTrue(plain.getEnchantments().isEmpty(), "enchanted " + plain.getEnchantments());
            ItemStack levels = tool.withLevels(plain, Levels.single(2));
            ItemStack better = ItemStack.deserializeBytes(
                    tool.fitted(levels, new MiningPower(3, 24, 9, 2)).serializeAsBytes());
            isTrue(tool.is(better) && tool.takesLevel(better), "no longer the same tool");
            isTrue(tool.levels(better).equals(tool.levels(levels)), "levels " + tool.levels(better));
            isTrue(better.getEnchantmentLevel(Enchantment.FORTUNE) == 2, "no luck");
            isTrue(
                    Math.abs(DigSpeed.of(ore, better) / DigSpeed.of(ore, plain) - 3) < 1e-4,
                    "speed " + DigSpeed.of(ore, better));
            // Switched off again
            isTrue(tool.fitted(better, MiningPower.USUAL).isSimilar(levels), "something stays");
        }
        return true;
    }

    private void aims() throws Exception {
        World world =
                this.server.onServer(() -> this.server.getServer().getWorlds().getFirst());
        Location eye = new Location(world, 98.5, HEIGHT, 104.5, -90, 0);
        // The beam ends where nothing is loaded
        await(world.getChunkAtAsync(eye));
        await(world.getChunkAtAsync(eye.clone().add(24, 0, 0)));
        this.server.at(eye, () -> {
            Block stone = eye.clone().add(10, 0, 0).getBlock();
            stone.setType(Material.STONE);
            try {
                RegionRay.Aim near = RegionRay.aim(eye, eye.getDirection(), 8);
                isTrue(near.block() == null && near.face() == null, "too far away, but found " + near.block());
                RegionRay.Aim aim = RegionRay.aim(eye, eye.getDirection(), 24);
                isTrue(stone.equals(aim.block()) && aim.face() == BlockFace.WEST, "found " + aim);
            } finally {
                stone.setType(Material.AIR);
            }
            return true;
        });
    }
}
