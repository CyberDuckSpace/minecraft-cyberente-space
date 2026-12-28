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
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.event.player.PlayerAnimationEvent;
import org.bukkit.event.player.PlayerAnimationType;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemHeldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffectType;

/** What only UFOs do; everything they share with cars is in {@link VehicleListener}. */
public final class UfoListener implements Listener {

    private final UfoFleet fleet;
    private final UfoItem item;

    public UfoListener(UfoFleet fleet, UfoItem item) {
        this.fleet = fleet;
        this.item = item;
    }

    /** The item is a nether star: it must not become a beacon. */
    @EventHandler
    public void onCraft(PrepareItemCraftEvent event) {
        for (ItemStack ingredient : event.getInventory().getMatrix()) {
            if (this.item.isUfo(ingredient)) {
                event.getInventory().setResult(null);
                return;
            }
        }
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        this.fleet.giveBackOwed(event.getPlayer());
        this.item.renew(event.getPlayer().getInventory());
        // Left the server on the way down
        if (event.getPlayer().hasPotionEffect(PotionEffectType.SLOW_FALLING)) this.fleet.fallSafely(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onOpen(InventoryOpenEvent event) {
        this.item.renew(event.getInventory());
        this.item.renew(event.getPlayer().getInventory());
    }

    /** The key for swapping hands shows where the UFO can fly, or calls the start off. */
    @EventHandler(ignoreCancelled = true)
    public void onSwapHands(PlayerSwapHandItemsEvent event) {
        Player player = event.getPlayer();
        Ufo ufo = this.fleet.drivenBy(player);
        if (ufo == null) return;
        event.setCancelled(true);
        ufo.chooseOrCallOff(player);
    }

    /** The pilot clicks right with an empty hand (Java): see {@link UfoBody#grip}. */
    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onGrip(PlayerInteractEntityEvent event) {
        Ufo ufo = this.fleet.drivenBy(event.getPlayer());
        if (ufo == null || !ufo.isGrip(event.getRightClicked())) return;
        event.setCancelled(true);
        ufo.switchBeam();
    }

    /** With something in the hand. A click into the air counts as cancelled from the start. */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onUse(PlayerInteractEvent event) {
        if (!event.getAction().isRightClick()) return;
        Ufo ufo = this.fleet.drivenBy(event.getPlayer());
        if (ufo == null) return;
        event.setCancelled(true);
        ufo.switchBeam();
    }

    /** Bedrock: see {@link UfoSlot}. Only the client causes this event, the pilot stays at the old place. */
    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onSlot(PlayerItemHeldEvent event) {
        Player player = event.getPlayer();
        UfoSlot slot = UfoSlot.of(event.getNewSlot());
        if (slot == UfoSlot.NONE || !this.fleet.isBedrock(player)) return;
        Ufo ufo = this.fleet.drivenBy(player);
        if (ufo == null) return;
        event.setCancelled(true);
        if (slot == UfoSlot.BEAM) ufo.switchBeam();
        else ufo.strike(player);
    }

    /** The pilot hits: see {@link UfoBeam}. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onSwing(PlayerAnimationEvent event) {
        if (event.getAnimationType() != PlayerAnimationType.ARM_SWING) return;
        Ufo ufo = this.fleet.drivenBy(event.getPlayer());
        if (ufo != null) ufo.strike(event.getPlayer());
    }
}
