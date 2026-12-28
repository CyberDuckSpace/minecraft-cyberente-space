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

import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerAnimationEvent;
import org.bukkit.event.player.PlayerAnimationType;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemHeldEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;

/**
 * The clicks and keys of the drivers of one fleet, see {@link VehicleTools}; everything else that happens to vehicles is in
 * {@link VehicleListener}. The jump key is no event, vehicles read it while they drive.
 */
final class DriverListener implements Listener {

    private final Fleet<?> fleet;

    DriverListener(Fleet<?> fleet) {
        this.fleet = fleet;
    }

    /** What the vehicle does with an input does nothing else. */
    private void press(Player player, VehicleKey key, Cancellable event) {
        Vehicle vehicle = this.fleet.drivenBy(player);
        if (vehicle != null && vehicle.tools().press(player, key)) event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onSwapHands(PlayerSwapHandItemsEvent event) {
        press(event.getPlayer(), VehicleKey.SWAP_HANDS, event);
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
        int slot = vehicle.tools().turn(player, event.getPreviousSlot(), event.getNewSlot());
        if (slot == event.getNewSlot()) return;
        event.setCancelled(true);
        player.getInventory().setHeldItemSlot(slot);
    }

    /** The driver clicks right with an empty hand (Java): see {@link ShipBody#grip}. */
    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onGrip(PlayerInteractEntityEvent event) {
        Vehicle vehicle = this.fleet.drivenBy(event.getPlayer());
        if (vehicle == null || !vehicle.isGrip(event.getRightClicked())) return;
        event.setCancelled(true);
        vehicle.tools().press(event.getPlayer(), VehicleKey.RIGHT_CLICK);
    }

    /** With something in the hand. A click into the air counts as cancelled from the start. */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onUse(PlayerInteractEvent event) {
        if (event.getAction().isRightClick()) press(event.getPlayer(), VehicleKey.RIGHT_CLICK, event);
    }

    /** The driver hits. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onSwing(PlayerAnimationEvent event) {
        if (event.getAnimationType() != PlayerAnimationType.ARM_SWING) return;
        Vehicle vehicle = this.fleet.drivenBy(event.getPlayer());
        if (vehicle != null) vehicle.tools().press(event.getPlayer(), VehicleKey.LEFT_CLICK);
    }
}
