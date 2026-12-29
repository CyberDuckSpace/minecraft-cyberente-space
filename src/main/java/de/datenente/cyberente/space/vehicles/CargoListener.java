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
package de.datenente.cyberente.space.vehicles;

import org.bukkit.event.Cancellable;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.ItemSpawnEvent;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryInteractEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.Nullable;

/** Watches over what the ships carry: in the {@link CargoHold}, and in packed ships that lie around. */
final class CargoListener implements Listener {

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onClick(InventoryClickEvent event) {
        CargoHold hold = holdOf(event.getInventory());
        if (hold == null || refuse(hold, event, event)) return;
        if (goesIn(event)) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDrag(InventoryDragEvent event) {
        CargoHold hold = holdOf(event.getInventory());
        if (hold == null || refuse(hold, event, event)) return;
        boolean inside = event.getRawSlots().stream()
                .anyMatch(slot -> slot < event.getInventory().getSize());
        if (inside && ShipItems.isLoaded(event.getOldCursor())) event.setCancelled(true);
    }

    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        CargoHold hold = holdOf(event.getInventory());
        if (hold != null) hold.closed(event.getPlayer());
    }

    private static @Nullable CargoHold holdOf(Inventory inventory) {
        return inventory.getHolder(false) instanceof CargoHold hold ? hold : null;
    }

    /** The ship is gone or too far away: nothing may be moved any more. */
    private static boolean refuse(CargoHold hold, InventoryInteractEvent event, Cancellable click) {
        if (hold.canReach(event.getWhoClicked())) return false;
        click.setCancelled(true);
        return true;
    }

    /** Whether this puts a loaded ship into the hold: ships in ships in ships would grow without end. */
    private static boolean goesIn(InventoryClickEvent event) {
        boolean inside = event.getClickedInventory() == event.getInventory();
        if (!inside) {
            return event.getAction() == InventoryAction.MOVE_TO_OTHER_INVENTORY
                    && ShipItems.isLoaded(event.getCurrentItem());
        }
        ItemStack swapped = null;
        if (event.getClick() == ClickType.NUMBER_KEY) {
            swapped = event.getWhoClicked().getInventory().getItem(event.getHotbarButton());
        } else if (event.getClick() == ClickType.SWAP_OFFHAND) {
            swapped = event.getWhoClicked().getInventory().getItemInOffHand();
        }
        return ShipItems.isLoaded(event.getCursor()) || ShipItems.isLoaded(swapped);
    }

    /** A packed ship with a load survives fire, explosions and a long time on the ground, also after a death. */
    @EventHandler(ignoreCancelled = true)
    public void onDrop(ItemSpawnEvent event) {
        if (!ShipItems.isLoaded(event.getEntity().getItemStack())) return;
        event.getEntity().setUnlimitedLifetime(true);
        event.getEntity().setInvulnerable(true);
    }
}
