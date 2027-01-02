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
package de.datenente.cyberente.space.auction;

import de.datenente.cyberente.scheduler.TaskScheduler;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;

/** Clicks in the {@link SellWindow} and in the inventory below it. Minecraft moves nothing while it is open. */
final class SellListener implements Listener {

    private final TaskScheduler scheduler;
    private final SellCounter counter;

    SellListener(TaskScheduler scheduler, SellCounter counter) {
        this.scheduler = scheduler;
        this.counter = counter;
    }

    /** After all others, so nobody allows it again: what lies there are only copies. */
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onClick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder(false) instanceof SellWindow window)) return;
        boolean isAllowed = !event.isCancelled();
        event.setCancelled(true);
        if (!isAllowed || event.getClickedInventory() == null) return;
        if (!(event.getWhoClicked() instanceof Player player)) return;
        // Not a double click: its first one has done it
        switch (event.getClick()) {
            case LEFT, RIGHT, SHIFT_LEFT, SHIFT_RIGHT -> {}
            default -> {
                return;
            }
        }
        boolean isOwn = event.getClickedInventory().equals(player.getInventory());
        int slot = event.getSlot();
        // The game puts the slots back first
        this.scheduler.runOn(
                player,
                () -> {
                    if (isOwn) this.counter.choose(player, window, slot);
                    else this.counter.click(player, window, slot);
                },
                null);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onDrag(InventoryDragEvent event) {
        if (event.getInventory().getHolder(false) instanceof SellWindow) event.setCancelled(true);
    }

    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        if (event.getPlayer() instanceof Player player
                && event.getInventory().getHolder(false) instanceof SellWindow window) {
            this.counter.closed(player, window);
        }
    }
}
