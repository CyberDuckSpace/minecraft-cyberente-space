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

import com.destroystokyo.paper.event.player.PlayerPostRespawnEvent;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerJoinEvent;

/**
 * Clicks in the {@link BenchWindow}. Minecraft itself moves nothing into it or out of it; in the inventory below the player
 * can do what he likes.
 */
final class BenchWindowListener implements Listener {

    private final BenchDesk desk;

    BenchWindowListener(BenchDesk desk) {
        this.desk = desk;
    }

    @EventHandler(priority = EventPriority.LOW)
    public void onClick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder(false) instanceof BenchWindow window)) return;
        if (!(event.getWhoClicked() instanceof Player player)) return;
        boolean isInWindow = event.getRawSlot() >= 0 && event.getRawSlot() < BenchWindow.SIZE;
        // A double click collects the same items from everywhere
        boolean movesMore = event.isShiftClick() || event.getAction() == InventoryAction.COLLECT_TO_CURSOR;
        if (isInWindow || movesMore) event.setCancelled(true);
        if (isInWindow) {
            if (event.getClick() == ClickType.LEFT || event.getClick() == ClickType.RIGHT) {
                this.desk.clicked(player, window, event.getRawSlot(), event.isRightClick());
            }
        } else if (event.isShiftClick() && event.getClickedInventory() != null) {
            this.desk.moved(player, window, event.getSlot());
        }
    }

    @EventHandler(priority = EventPriority.LOW)
    public void onDrag(InventoryDragEvent event) {
        if (!(event.getInventory().getHolder(false) instanceof BenchWindow)) return;
        if (event.getRawSlots().stream().anyMatch(slot -> slot < BenchWindow.SIZE)) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOW)
    public void onClose(InventoryCloseEvent event) {
        if (event.getPlayer() instanceof Player player
                && event.getInventory().getHolder(false) instanceof BenchWindow window) {
            this.desk.closed(player, window, event.getReason());
        }
    }

    /** Before others look at the drops, for example for the head of the dead. */
    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onDeath(PlayerDeathEvent event) {
        this.desk.died(event.getPlayer(), event.getKeepInventory(), event.getDrops());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void afterDeath(PlayerDeathEvent event) {
        this.desk.survived(event.getPlayer(), event.isCancelled());
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        this.desk.welcome(event.getPlayer());
    }

    @EventHandler
    public void onRespawn(PlayerPostRespawnEvent event) {
        this.desk.welcome(event.getPlayer());
    }
}
