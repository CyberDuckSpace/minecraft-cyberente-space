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

import de.datenente.cyberente.space.vehicles.controls.DriverGrip;
import de.datenente.cyberente.space.vehicles.controls.PacketBar;
import de.datenente.cyberente.space.vehicles.controls.VehicleBar;
import de.datenente.cyberente.space.vehicles.controls.VehicleInput;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerAnimationEvent;
import org.bukkit.event.player.PlayerAnimationType;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemHeldEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.inventory.InventoryView;
import org.bukkit.inventory.PlayerInventory;

/**
 * The clicks and keys of the drivers of one fleet, see {@link VehicleTools}; everything else that happens to vehicles is in
 * {@link VehicleListener}. The jump key is no event, vehicles read it while they drive.
 */
final class DriverListener implements Listener {

    /** The server sends the real item right after a cancelled click, before the next tick. */
    private static final long AFTER_CLICK_TICKS = 1L;

    /** After a click in the inventory some items are only sent in the next tick. */
    private static final long AFTER_INVENTORY_TICKS = 2L;

    private final Fleet<?> fleet;

    DriverListener(Fleet<?> fleet) {
        this.fleet = fleet;
    }

    /** What the vehicle does with an input does nothing else. */
    private void press(Player player, VehicleInput key, Cancellable event) {
        Vehicle vehicle = this.fleet.drivenBy(player);
        if (vehicle == null || !vehicle.tools().press(player, key)) return;
        event.setCancelled(true);
        refreshLater(player, AFTER_CLICK_TICKS);
    }

    @EventHandler(ignoreCancelled = true)
    public void onSwapHands(PlayerSwapHandItemsEvent event) {
        press(event.getPlayer(), VehicleInput.SWAP_HANDS, event);
    }

    /**
     * Mouse wheel and number keys choose the tool, a tap on Bedrock uses it. Only the client causes this event, not a change
     * by the server.
     */
    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onSlot(PlayerItemHeldEvent event) {
        Player player = event.getPlayer();
        Vehicle vehicle = this.fleet.drivenBy(player);
        if (vehicle == null) return;
        int slot = vehicle.tools().turn(player, event.getNewSlot());
        if (slot == event.getNewSlot()) return;
        event.setCancelled(true);
        player.getInventory().setHeldItemSlot(slot);
    }

    /** The driver clicks right with an empty hand (Java): see {@link DriverGrip}. */
    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onGrip(PlayerInteractEntityEvent event) {
        Vehicle vehicle = this.fleet.drivenBy(event.getPlayer());
        if (vehicle == null || !vehicle.isGrip(event.getRightClicked())) return;
        event.setCancelled(true);
        vehicle.tools().press(event.getPlayer(), VehicleInput.RIGHT_CLICK);
        refreshLater(event.getPlayer(), AFTER_CLICK_TICKS);
    }

    /** With something in the hand. A click into the air counts as cancelled from the start. */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onUse(PlayerInteractEvent event) {
        if (event.getAction().isRightClick()) press(event.getPlayer(), VehicleInput.RIGHT_CLICK, event);
    }

    /** The driver only sees pictures: nothing leaves the inventory because of a click on one. */
    @EventHandler(ignoreCancelled = true)
    public void onDrop(PlayerDropItemEvent event) {
        Vehicle vehicle = this.fleet.drivenBy(event.getPlayer());
        // With a window open the driver sees their own items
        if (vehicle == null || vehicle.tools().isOwnItemInHand() || hasWindow(event.getPlayer())) return;
        event.setCancelled(true);
        refreshLater(event.getPlayer(), AFTER_INVENTORY_TICKS);
    }

    @EventHandler(ignoreCancelled = true)
    public void onClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player) || hasWindow(player)) return;
        if (this.fleet.drivenBy(player) == null) return;
        boolean onPicture = event.getClickedInventory() instanceof PlayerInventory && isPicture(event.getSlot());
        if (onPicture || isPicture(event.getHotbarButton())) event.setCancelled(true);
        refreshLater(player, AFTER_INVENTORY_TICKS);
    }

    @EventHandler(ignoreCancelled = true)
    public void onDrag(InventoryDragEvent event) {
        if (!(event.getWhoClicked() instanceof Player player) || hasWindow(player)) return;
        if (this.fleet.drivenBy(player) == null) return;
        InventoryView view = event.getView();
        boolean onPicture = event.getRawSlots().stream()
                .anyMatch(slot ->
                        view.getInventory(slot) instanceof PlayerInventory && isPicture(view.convertSlot(slot)));
        if (onPicture) event.setCancelled(true);
        refreshLater(player, AFTER_INVENTORY_TICKS);
    }

    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        if (event.getPlayer() instanceof Player player && this.fleet.drivenBy(player) != null)
            refreshLater(player, AFTER_INVENTORY_TICKS);
    }

    private static boolean hasWindow(Player player) {
        return !PacketBar.isOwn(player.getOpenInventory().getType());
    }

    /** @param slot of the inventory of the player, -1 for none */
    private static boolean isPicture(int slot) {
        return slot >= 0 && slot < VehicleBar.SLOTS;
    }

    /** The pictures again, after the server has sent the real items. */
    private void refreshLater(Player player, long ticks) {
        this.fleet.scheduler.runOnLater(
                player,
                () -> {
                    Vehicle vehicle = this.fleet.drivenBy(player);
                    if (vehicle != null) vehicle.tools().refresh();
                },
                null,
                ticks);
    }

    /** The driver hits. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onSwing(PlayerAnimationEvent event) {
        if (event.getAnimationType() != PlayerAnimationType.ARM_SWING) return;
        Vehicle vehicle = this.fleet.drivenBy(event.getPlayer());
        if (vehicle != null) vehicle.tools().press(event.getPlayer(), VehicleInput.LEFT_CLICK);
    }
}
