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

import io.papermc.paper.event.player.PrePlayerAttackEntityEvent;
import org.bukkit.GameMode;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDismountEvent;
import org.bukkit.event.entity.EntityPortalEvent;
import org.bukkit.event.entity.PigZapEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerArmorStandManipulateEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRegisterChannelEvent;
import org.bukkit.event.player.PlayerResourcePackStatusEvent;
import org.bukkit.event.vehicle.VehicleEnterEvent;
import org.bukkit.event.world.EntitiesLoadEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.jspecify.annotations.Nullable;

/** What happens to cars in the world; the {@link CarFleet} does the work. */
public final class VehicleListener implements Listener {

    private final CarFleet fleet;
    private final CarItem item;

    public VehicleListener(CarFleet fleet, CarItem item) {
        this.fleet = fleet;
        this.item = item;
    }

    // region Loading and looks
    /** The entities of a chunk are there: the cars get their bodies. */
    @EventHandler
    public void onEntitiesLoad(EntitiesLoadEvent event) {
        for (Entity entity : event.getEntities()) {
            if (this.fleet.isRoot(entity)) this.fleet.loadLater(entity);
        }
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        this.fleet.showTo(event.getPlayer());
    }

    /** With the resource pack the player sees the cars as models, without it as blocks. */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onResourcePackStatus(PlayerResourcePackStatusEvent event) {
        switch (event.getStatus()) {
            case SUCCESSFULLY_LOADED, DECLINED, FAILED_DOWNLOAD, FAILED_RELOAD, INVALID_URL, DISCARDED ->
                this.fleet.showTo(event.getPlayer());
            default -> {
                // Still on the way
            }
        }
    }

    /** The client has a mod that draws cars. */
    @EventHandler
    public void onChannel(PlayerRegisterChannelEvent event) {
        if (event.getChannel().equals(CarViewers.MOD_CHANNEL)) this.fleet.showTo(event.getPlayer());
    }
    // endregion

    // region Item
    /** Using the item on a block places the car. */
    @EventHandler(priority = EventPriority.HIGH)
    public void onUse(PlayerInteractEvent event) {
        Block clicked = event.getClickedBlock();
        EquipmentSlot hand = event.getHand();
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK || clicked == null || hand == null) return;
        if (event.useItemInHand() == Event.Result.DENY || event.useInteractedBlock() == Event.Result.DENY) return;
        Player player = event.getPlayer();
        // Chests and doors open as with any other item
        if (clicked.getType().isInteractable() && !player.isSneaking()) return;
        this.item.read(event.getItem()).ifPresent(car -> {
            event.setCancelled(true);
            if (!this.fleet.place(player, clicked.getRelative(event.getBlockFace()), car)) return;
            if (player.getGameMode() != GameMode.CREATIVE) {
                player.getInventory().getItem(hand).subtract();
            }
        });
    }

    /** Hitting a car takes it apart. */
    @EventHandler(ignoreCancelled = true)
    public void onAttack(PrePlayerAttackEntityEvent event) {
        Car car = this.fleet.of(event.getAttacked());
        if (car == null) return;
        event.setCancelled(true);
        if (event.getPlayer().getGameMode() != GameMode.SPECTATOR) this.fleet.hit(event.getPlayer(), car);
    }
    // endregion

    // region Getting in and out
    /**
     * A right click on a car (a hitbox, a seat, or somebody in it) lets the player in; sneaking, they pick it up. On
     * the clicker's thread; the car is next to them, so on Folia in the same region.
     */
    @EventHandler(ignoreCancelled = true)
    public void onInteract(PlayerInteractEntityEvent event) {
        Entity clicked = event.getRightClicked();
        Car car = this.fleet.of(clicked);
        if (car == null && clicked instanceof Player rider && rider.getVehicle() != null) {
            car = this.fleet.of(rider.getVehicle());
        }
        if (car == null) return;
        // The seats must not be leashed or otherwise used
        event.setCancelled(true);
        Player player = event.getPlayer();
        if (event.getHand() != EquipmentSlot.HAND || player.getGameMode() == GameMode.SPECTATOR) return;
        if (player.isSneaking()) this.fleet.pickUp(player, car);
        else this.fleet.enter(player, car);
    }

    /** Somebody got out (shift, teleport, death ...): the car stays. */
    @EventHandler
    public void onDismount(EntityDismountEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        Car car = this.fleet.of(event.getDismounted());
        if (car != null) this.fleet.left(player, car, event.getDismounted());
    }

    /** The dead stay on their seat until they respawn, and a dead driver would drive on. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDeath(PlayerDeathEvent event) {
        leaveCar(event.getPlayer());
    }

    /** Before the player is saved and removed: Minecraft would take the car along. */
    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        leaveCar(event.getPlayer());
    }

    private void leaveCar(Player player) {
        if (isCar(player.getVehicle())) player.leaveVehicle();
    }

    /** Nobody else may get into the car (the seats are vehicles). */
    @EventHandler(ignoreCancelled = true)
    public void onEnter(VehicleEnterEvent event) {
        Car car = this.fleet.of(event.getVehicle());
        if (car == null || this.fleet.isBoarding(event.getEntered())) return;
        // The stand-in for Bedrock players rides along
        if (this.fleet.of(event.getEntered()) != car) event.setCancelled(true);
    }
    // endregion

    // region Protection
    private boolean isCar(@Nullable Entity entity) {
        return entity != null && this.fleet.of(entity) != null;
    }

    /** Bedrock players see the armor stand with the car model: they must not take the model off. */
    @EventHandler(ignoreCancelled = true)
    public void onStandInManipulate(PlayerArmorStandManipulateEvent event) {
        if (isCar(event.getRightClicked())) event.setCancelled(true);
    }

    /** Not the hitboxes: they take no damage, and without this event there would be no {@link #onAttack}. */
    @EventHandler(ignoreCancelled = true)
    public void onDamage(EntityDamageEvent event) {
        if (isCar(event.getEntity()) && !(event.getEntity() instanceof Interaction)) event.setCancelled(true);
    }

    /** The seat is a pig: lightning would turn it into a piglin. */
    @EventHandler(ignoreCancelled = true)
    public void onZap(PigZapEvent event) {
        if (isCar(event.getEntity())) event.setCancelled(true);
    }

    /** The root would stay behind. */
    @EventHandler(ignoreCancelled = true)
    public void onPortal(EntityPortalEvent event) {
        if (isCar(event.getEntity())) event.setCancelled(true);
    }
    // endregion
}
