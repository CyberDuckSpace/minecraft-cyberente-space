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
package de.datenente.cyberente.space.suit.bench;

import java.util.function.BiConsumer;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.Event.Result;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;

/** A click on a suit bench in a station opens its menu. */
final class BenchListener implements Listener {

    private final BiConsumer<Player, Block> bench;
    private final Predicate<Block> inStation;
    private final BooleanSupplier enabled;

    /**
     * @param bench opens it
     * @param inStation outside of it the same block is only a block
     */
    BenchListener(BiConsumer<Player, Block> bench, Predicate<Block> inStation, BooleanSupplier enabled) {
        this.bench = bench;
        this.inStation = inStation;
        this.enabled = enabled;
    }

    /** Before the protection of the station, which lets nobody use a sign. */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onClick(PlayerInteractEvent event) {
        Block block = event.getClickedBlock();
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK || block == null || !this.enabled.getAsBoolean()) return;
        if (event.useInteractedBlock() == Result.DENY) return;
        if (!BenchBlock.isBenchOrSign(block) || !this.inStation.test(block)) return;
        // Both hands: the other one must not place a block
        event.setCancelled(true);
        if (event.getHand() == EquipmentSlot.HAND) this.bench.accept(event.getPlayer(), block);
    }
}
