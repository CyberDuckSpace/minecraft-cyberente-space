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
package de.datenente.cyberente.space.storage;

import de.datenente.cyberente.messages.Messages;
import java.util.function.BooleanSupplier;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerInteractEvent;

/** The chests and ender chests of the stations open the storage. While it is off, they are what they look like. */
final class StorageListener implements Listener {

    private static final String OLD_CONTENT = "storage.old-content";

    private final Messages messages;
    private final ChestClicks clicks;
    private final StorageMenu menu;
    private final StorageDesk desk;
    private final BooleanSupplier enabled;

    StorageListener(
            Messages messages, ChestClicks clicks, StorageMenu menu, StorageDesk desk, BooleanSupplier enabled) {
        this.messages = messages;
        this.clicks = clicks;
        this.menu = menu;
        this.desk = desk;
        this.enabled = enabled;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onUse(PlayerInteractEvent event) {
        if (!this.enabled.getAsBoolean()) return;
        this.clicks
                .on(event, Material.CHEST, OLD_CONTENT)
                .ifPresent(click -> this.menu.open(click.player(), click.base(), click.place()));
        this.clicks
                .on(event, Material.ENDER_CHEST, OLD_CONTENT)
                .ifPresent(click -> this.menu.openAll(click.player(), click.place()));
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)
                || !(event.getInventory().getHolder(false) instanceof StorageView view)) return;
        if (event.getRawSlot() >= 0 && view.isFixed(event.getRawSlot())) {
            event.setCancelled(true);
            this.desk.click(player, view, event.getRawSlot());
        } else if (!IncomingItems.of(event).stream().allMatch(view::accepts)) {
            refuse(player, event);
        }
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onDrag(InventoryDragEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)
                || !(event.getInventory().getHolder(false) instanceof StorageView view)) return;
        if (event.getRawSlots().stream().anyMatch(view::isFixed)) {
            event.setCancelled(true);
        } else if (event.getRawSlots().stream()
                        .anyMatch(slot -> slot < view.getInventory().getSize())
                && !view.accepts(event.getOldCursor())) {
            refuse(player, event);
        }
    }

    private void refuse(Player player, Cancellable event) {
        event.setCancelled(true);
        this.messages.send(player, "storage.not-inside");
    }

    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        if (event.getPlayer() instanceof Player player
                && event.getInventory().getHolder(false) instanceof StorageView view) {
            this.desk.closed(player, view, event.getReason());
            ChestSound.at(view.place()).close(player);
        }
    }
}
