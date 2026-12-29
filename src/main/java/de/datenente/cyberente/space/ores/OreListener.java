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
package de.datenente.cyberente.space.ores;

import de.datenente.cyberente.space.SpaceKeys;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.ToIntFunction;
import java.util.random.RandomGenerator;
import org.bukkit.GameMode;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockDamageAbortEvent;
import org.bukkit.event.block.BlockDamageEvent;
import org.bukkit.inventory.ItemStack;

/** Mining the ores of the planets: as slow as iron ore and with the same tools, although the blocks are soft mushrooms. */
public final class OreListener implements Listener {

    private static final int MIN_EXPERIENCE = 2;
    private static final int MAX_EXPERIENCE = 5;

    private final Map<PlanetOre, OreItem> items;
    private final NamespacedKey speedKey;

    /** How much more a tool finds, like the enchantment. */
    private final ToIntFunction<ItemStack> luck;

    /** @param luck of the tool; the enchantment itself does not count for these ores */
    public OreListener(Map<PlanetOre, OreItem> items, ToIntFunction<ItemStack> luck) {
        this.items = items;
        this.luck = luck;
        this.speedKey = SpaceKeys.of("ore_speed");
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        Player player = event.getPlayer();
        normalSpeed(player);
        Block block = event.getBlock();
        OreItem item = PlanetOre.at(block).map(this.items::get).orElse(null);
        if (item == null) return;
        event.setDropItems(false);
        event.setExpToDrop(0);
        if (player.getGameMode() == GameMode.CREATIVE) return;
        ItemStack tool = player.getInventory().getItemInMainHand();
        if (!PlanetOre.mined(block).isPreferredTool(tool)) return;
        ThreadLocalRandom random = ThreadLocalRandom.current();
        event.setExpToDrop(random.nextInt(MIN_EXPERIENCE, MAX_EXPERIENCE + 1));
        block.getWorld()
                .dropItemNaturally(block.getLocation(), item.create(amount(this.luck.applyAsInt(tool), random)));
        block.getWorld()
                .playSound(
                        block.getLocation().toCenterLocation(),
                        Sound.BLOCK_AMETHYST_CLUSTER_BREAK,
                        SoundCategory.BLOCKS,
                        1f,
                        1f);
    }

    /** As the game does it for its own ores: at least one, with luck now and then more. */
    static int amount(int luck, RandomGenerator random) {
        return Math.max(1, random.nextInt(luck + 2));
    }

    // region Speed
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onStart(BlockDamageEvent event) {
        Player player = event.getPlayer();
        normalSpeed(player);
        if (PlanetOre.at(event.getBlock()).isEmpty()) return;
        AttributeInstance speed = player.getAttribute(Attribute.BLOCK_BREAK_SPEED);
        if (speed == null) return;
        ItemStack tool = event.getItemInHand();
        double factor = DigSpeed.of(PlanetOre.mined(event.getBlock()), tool)
                / DigSpeed.of(event.getBlock().getBlockData(), tool);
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
    // endregion
}
