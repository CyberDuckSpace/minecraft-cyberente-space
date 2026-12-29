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
package de.datenente.cyberente.space.stationchest;

import com.destroystokyo.paper.event.player.PlayerPostRespawnEvent;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.storage.ChestClicks;
import java.util.function.BooleanSupplier;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;

/** The trapped chests the stations were built with, and the clicks in their windows. */
final class ChestListener implements Listener {

    private final TaskScheduler scheduler;
    private final ChestClicks clicks;
    private final ChestMenu menu;
    private final ChestDesk desk;
    private final BooleanSupplier enabled;

    ChestListener(
            TaskScheduler scheduler, ChestClicks clicks, ChestMenu menu, ChestDesk desk, BooleanSupplier enabled) {
        this.scheduler = scheduler;
        this.clicks = clicks;
        this.menu = menu;
        this.desk = desk;
        this.enabled = enabled;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onUse(PlayerInteractEvent event) {
        if (!this.enabled.getAsBoolean()) return;
        this.clicks
                .on(event, Material.TRAPPED_CHEST, "station-chest.old-content")
                .ifPresent(click -> this.menu.open(click.player(), click.base(), click.place()));
    }

    // region Window
    /** After all others, so nobody allows it again: what lies there are only copies. */
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onClick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder(false) instanceof ChestWindow window)) return;
        boolean isAllowed = !event.isCancelled();
        event.setCancelled(true);
        if (!isAllowed || event.getClickedInventory() == null || !(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        boolean isPart;
        switch (event.getClick()) {
            case LEFT, SHIFT_LEFT, SHIFT_RIGHT -> isPart = false;
            case RIGHT -> isPart = true;
            default -> {
                return;
            }
        }
        boolean isOwn = event.getClickedInventory().equals(player.getInventory());
        int slot = event.getSlot();
        // The game puts the slots back first
        this.scheduler.runOn(player, () -> this.desk.click(player, window, slot, isOwn, isPart), null);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onDrag(InventoryDragEvent event) {
        if (event.getInventory().getHolder(false) instanceof ChestWindow) event.setCancelled(true);
    }

    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        if (event.getPlayer() instanceof Player player
                && event.getInventory().getHolder(false) instanceof ChestWindow window) {
            this.desk.closed(player, window);
        }
    }
    // endregion

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        this.desk.welcome(event.getPlayer());
    }

    @EventHandler
    public void onRespawn(PlayerPostRespawnEvent event) {
        this.desk.welcome(event.getPlayer());
    }
}
