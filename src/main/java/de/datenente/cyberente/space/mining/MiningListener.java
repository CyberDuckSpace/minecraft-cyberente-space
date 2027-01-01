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
package de.datenente.cyberente.space.mining;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.tools.HandMotion;
import java.util.Arrays;
import java.util.function.BooleanSupplier;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockDamageAbortEvent;
import org.bukkit.event.inventory.PrepareGrindstoneEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.jspecify.annotations.Nullable;

/** Mining by hand with one of the {@link MiningTools}, and what breaks together with a block. */
final class MiningListener implements Listener {

    private final MiningTools tools;
    private final BlockMiner miner;
    private final HandMotion motion;
    private final Messages messages;
    private final BooleanSupplier enabled;

    /** @param motion of the drill; the laser has its own button for that */
    MiningListener(MiningTools tools, BlockMiner miner, HandMotion motion, Messages messages, BooleanSupplier enabled) {
        this.tools = tools;
        this.miner = miner;
        this.motion = motion;
        this.messages = messages;
        this.enabled = enabled;
    }

    /** Every block starts with this click, also while the button is held. */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onStart(PlayerInteractEvent event) {
        Block block = event.getClickedBlock();
        if (event.getAction() != Action.LEFT_CLICK_BLOCK || event.getHand() != EquipmentSlot.HAND || block == null) {
            return;
        }
        Player player = event.getPlayer();
        if (!this.tools.isHeldBy(player)) return;
        String problem = problem(block);
        if (problem != null) {
            event.setCancelled(true);
            player.sendActionBar(this.messages.text(problem));
            return;
        }
        if (!this.tools.checkBattery(player)) {
            event.setCancelled(true);
            return;
        }
        this.tools.fit(player);
        this.miner.aim(player, block, event.getBlockFace());
        if (this.tools.drill().isHeldBy(player)) this.motion.works(player);
    }

    /** The button is up, or the player looks at another block. */
    @EventHandler
    public void onStop(BlockDamageAbortEvent event) {
        if (this.tools.drill().is(event.getItemInHand())) this.motion.pauses(event.getPlayer());
    }

    private @Nullable String problem(Block block) {
        if (!this.enabled.getAsBoolean()) return "mining.off";
        return MiningRules.allows(block) ? null : "mining.refused";
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        Player player = event.getPlayer();
        if (!this.tools.isHeldBy(player)) return;
        if (problem(event.getBlock()) != null || !this.tools.checkBattery(player)) event.setCancelled(true);
    }

    /** Nobody was against it. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBroken(BlockBreakEvent event) {
        Player player = event.getPlayer();
        if (!this.tools.isHeldBy(player) || this.miner.isTakingAlong(player)) return;
        this.miner.takeAlong(player, event.getBlock(), this.tools.power(player).blocks());
        this.tools.drain(player);
        if (this.tools.drill().isHeldBy(player)) this.motion.worksOnce(player);
    }

    /** The client does not say that the button is up if it happens before the next block. */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onRefused(BlockBreakEvent event) {
        Player player = event.getPlayer();
        if (event.isCancelled() && this.tools.drill().isHeldBy(player) && !this.miner.isTakingAlong(player)) {
            this.motion.pauses(player);
        }
    }

    /** It would take the luck away and give experience for it, and the tool gets it back with the next click. */
    @EventHandler
    public void onGrindstone(PrepareGrindstoneEvent event) {
        boolean isMine = Arrays.stream(event.getInventory().getContents())
                .anyMatch(item -> this.tools.of(item).isPresent());
        if (isMine) event.setResult(null);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        this.miner.forget(event.getPlayer());
        this.motion.forget(event.getPlayer());
    }
}
