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
package de.datenente.cyberente.space.moon.crystal;

import de.datenente.cyberente.space.SpaceKeys;
import de.datenente.cyberente.space.moon.MoonRules;
import java.util.concurrent.ThreadLocalRandom;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockDamageAbortEvent;
import org.bukkit.event.block.BlockDamageEvent;
import org.bukkit.inventory.ItemStack;

/** Mining moon crystals: as slow as iron ore and with the same tools, although the block is a soft mushroom stem. */
public final class CrystalListener implements Listener {

    private static final int MIN_EXPERIENCE = 2;
    private static final int MAX_EXPERIENCE = 5;

    private final CrystalItem item;
    private final NamespacedKey speedKey;

    /** Decides about tools and speed. */
    private final BlockData likeOre;

    public CrystalListener(CrystalItem item) {
        this.item = item;
        this.speedKey = SpaceKeys.of("moon_crystal_speed");
        this.likeOre = Material.DEEPSLATE_IRON_ORE.createBlockData();
    }

    private static boolean isOnMoon(Block block) {
        return CrystalOre.isOre(block) && MoonRules.isMoon(block.getWorld());
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        Player player = event.getPlayer();
        normalSpeed(player);
        Block block = event.getBlock();
        if (!isOnMoon(block)) return;
        event.setDropItems(false);
        event.setExpToDrop(0);
        if (player.getGameMode() == GameMode.CREATIVE) return;
        if (!this.likeOre.isPreferredTool(player.getInventory().getItemInMainHand())) return;
        event.setExpToDrop(ThreadLocalRandom.current().nextInt(MIN_EXPERIENCE, MAX_EXPERIENCE + 1));
        block.getWorld().dropItemNaturally(block.getLocation(), this.item.create(1));
        block.getWorld()
                .playSound(
                        block.getLocation().toCenterLocation(),
                        Sound.BLOCK_AMETHYST_CLUSTER_BREAK,
                        SoundCategory.BLOCKS,
                        1f,
                        1f);
    }

    // region Speed
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onStart(BlockDamageEvent event) {
        Player player = event.getPlayer();
        normalSpeed(player);
        if (!isOnMoon(event.getBlock())) return;
        AttributeInstance speed = player.getAttribute(Attribute.BLOCK_BREAK_SPEED);
        if (speed == null) return;
        ItemStack tool = event.getItemInHand();
        double factor = progress(this.likeOre, tool) / progress(event.getBlock().getBlockData(), tool);
        speed.addTransientModifier(
                new AttributeModifier(this.speedKey, factor - 1, AttributeModifier.Operation.MULTIPLY_SCALAR_1));
    }

    @EventHandler
    public void onStop(BlockDamageAbortEvent event) {
        normalSpeed(event.getPlayer());
    }

    private void normalSpeed(Player player) {
        AttributeInstance speed = player.getAttribute(Attribute.BLOCK_BREAK_SPEED);
        if (speed != null) speed.removeModifier(this.speedKey);
    }

    private static double progress(BlockData block, ItemStack tool) {
        boolean harvests = !block.requiresCorrectToolForDrops() || block.isPreferredTool(tool);
        return progress(block.getDestroySpeed(tool, true), block.getMaterial().getHardness(), harvests);
    }

    /** How much of a block breaks per tick, as the game calculates it. */
    static double progress(double toolSpeed, double hardness, boolean harvests) {
        return toolSpeed / hardness / (harvests ? 30 : 100);
    }
    // endregion
}
