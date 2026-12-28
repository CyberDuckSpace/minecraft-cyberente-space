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
package de.datenente.cyberente.space.suit.backpack;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryInteractEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;

/** What happens around an open backpack, and the shortcut that opens it. */
public final class BackpackListener implements Listener {

    private final Backpacks backpacks;

    public BackpackListener(Backpacks backpacks) {
        this.backpacks = backpacks;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onClick(InventoryClickEvent event) {
        refuseOutdated(event);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDrag(InventoryDragEvent event) {
        refuseOutdated(event);
    }

    /** The suit is gone, but the window is still open: nothing may be moved any more. */
    private void refuseOutdated(InventoryInteractEvent event) {
        if (!(event.getInventory().getHolder(false) instanceof BackpackView view)) return;
        boolean isCurrent = event.getWhoClicked() instanceof Player player && this.backpacks.isCurrent(player, view);
        if (!isCurrent) event.setCancelled(true);
    }

    /** Also when the player leaves, changes the world or is teleported. */
    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        if (event.getPlayer() instanceof Player player
                && event.getInventory().getHolder(false) instanceof BackpackView view) {
            this.backpacks.closed(player, view);
        }
    }

    /** Before others look at the drops. */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onDeath(PlayerDeathEvent event) {
        this.backpacks.died(event.getPlayer(), event.getKeepInventory() ? null : event.getDrops());
    }

    /** Sneaking and the key for the other hand, on Java. In vehicles that key belongs to them. */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onSwapHands(PlayerSwapHandItemsEvent event) {
        Player player = event.getPlayer();
        if (!player.isSneaking() || player.isInsideVehicle() || !this.backpacks.isEnabled()) return;
        if (!Backpacks.isWornBy(player)) return;
        event.setCancelled(true);
        this.backpacks.open(player);
    }
}
