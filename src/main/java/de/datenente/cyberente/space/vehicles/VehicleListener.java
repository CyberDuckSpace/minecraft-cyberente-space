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

import de.datenente.cyberente.space.vehicles.model.CarViewers;
import io.papermc.paper.event.player.PrePlayerAttackEntityEvent;
import org.bukkit.FluidCollisionMode;
import org.bukkit.GameMode;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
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
import org.bukkit.util.RayTraceResult;
import org.jspecify.annotations.Nullable;

/**
 * What happens to vehicles of one kind in the world; the {@link Fleet} does the work.
 *
 * @param <V> the kind of vehicle
 */
public final class VehicleListener<V extends Vehicle> implements Listener {

    /** How far players reach if they have no value for it (blocks). */
    private static final double DEFAULT_REACH = 4.5;

    private final Fleet<V> fleet;
    private final VehicleDye dye;

    VehicleListener(Fleet<V> fleet, VehicleDye dye) {
        this.fleet = fleet;
        this.dye = dye;
    }

    // region Loading and looks
    /** The entities of a chunk are there: the vehicles get their bodies. */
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

    /** With the resource pack the player sees the vehicles as models, without it as blocks. */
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
    /** Boats: the water the player looks at is no clicked block, the event names the ground below it or nothing. */
    private @Nullable Block clickedWater(PlayerInteractEvent event) {
        if (!this.fleet.floats(event.getItem())) return null;
        Player player = event.getPlayer();
        // The client reports a click on the ground below the water twice, as a click on the block and in the air
        boolean isEcho =
                event.getAction() == Action.RIGHT_CLICK_AIR && target(player, FluidCollisionMode.NEVER) != null;
        Block water = target(player, FluidCollisionMode.ALWAYS);
        return isEcho || water == null || !water.isLiquid() ? null : water;
    }

    private static @Nullable Block target(Player player, FluidCollisionMode fluids) {
        AttributeInstance reach = player.getAttribute(Attribute.BLOCK_INTERACTION_RANGE);
        RayTraceResult hit = player.rayTraceBlocks(reach == null ? DEFAULT_REACH : reach.getValue(), fluids);
        return hit == null ? null : hit.getHitBlock();
    }

    /** Using the item on a block places the vehicle. */
    @EventHandler(priority = EventPriority.HIGH)
    public void onUse(PlayerInteractEvent event) {
        if (!event.getAction().isRightClick() || event.useItemInHand() == Event.Result.DENY) return;
        Player player = event.getPlayer();
        Block clicked = event.getClickedBlock();
        // A click in the air has no block and counts as denied
        if (clicked != null && event.useInteractedBlock() == Event.Result.DENY) return;
        Block water = clickedWater(event);
        if (water != null) {
            place(event, player, water);
            return;
        }
        if (clicked == null) return;
        // Chests and doors open as with any other item
        if (clicked.getType().isInteractable() && !player.isSneaking()) return;
        place(event, player, clicked.getRelative(event.getBlockFace()));
    }

    private void place(PlayerInteractEvent event, Player player, Block spot) {
        EquipmentSlot hand = event.getHand();
        if (hand == null) return;
        this.fleet.readItem(event.getItem()).ifPresent(placement -> {
            event.setCancelled(true);
            boolean isUsedUp = player.getGameMode() != GameMode.CREATIVE || this.fleet.isLoaded(event.getItem());
            if (isUsedUp) this.fleet.placeFrom(player, hand, spot, placement);
            else this.fleet.place(player, spot, placement);
        });
    }

    /** Hitting a vehicle takes it apart. */
    @EventHandler(ignoreCancelled = true)
    public void onAttack(PrePlayerAttackEntityEvent event) {
        V vehicle = this.fleet.of(event.getAttacked());
        if (vehicle == null) return;
        event.setCancelled(true);
        if (event.getPlayer().getGameMode() != GameMode.SPECTATOR) this.fleet.hit(event.getPlayer(), vehicle);
    }
    // endregion

    // region Getting in and out
    /**
     * A right click on a vehicle (a hitbox, a seat, or somebody in it) lets the player in; sneaking, they get its menu. On
     * the clicker's thread; the vehicle is next to them, so on Folia in the same region.
     */
    @EventHandler(ignoreCancelled = true)
    public void onInteract(PlayerInteractEntityEvent event) {
        Entity clicked = event.getRightClicked();
        V vehicle = this.fleet.of(clicked);
        if (vehicle == null && clicked instanceof Player rider && rider.getVehicle() != null) {
            vehicle = this.fleet.of(rider.getVehicle());
        }
        if (vehicle == null) return;
        // The seats must not be leashed or otherwise used
        event.setCancelled(true);
        Player player = event.getPlayer();
        if (event.getHand() != EquipmentSlot.HAND || player.getGameMode() == GameMode.SPECTATOR) return;
        if (player.isSneaking()) this.fleet.clickSneaking(player, vehicle);
        else if (!this.dye.use(player, vehicle)) this.fleet.enter(player, vehicle);
    }

    /** Somebody got out (shift, teleport, death ...): the vehicle stays. */
    @EventHandler
    public void onDismount(EntityDismountEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        V vehicle = this.fleet.of(event.getDismounted());
        if (vehicle == null) return;
        this.fleet.owners.left(player, vehicle);
        this.fleet.left(player, vehicle, event.getDismounted());
    }

    /** The dead stay on their seat until they respawn, and a dead driver would drive on. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDeath(PlayerDeathEvent event) {
        leaveVehicle(event.getPlayer());
    }

    /** Before the player is saved and removed: Minecraft would take the vehicle along. */
    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        leaveVehicle(event.getPlayer());
    }

    private void leaveVehicle(Player player) {
        if (isVehicle(player.getVehicle())) player.leaveVehicle();
    }

    /** Nobody else may get into it (the seats are vehicles). */
    @EventHandler(ignoreCancelled = true)
    public void onEnter(VehicleEnterEvent event) {
        V vehicle = this.fleet.of(event.getVehicle());
        if (vehicle == null || this.fleet.boarding.isBoarding(event.getEntered())) return;
        // The stand-in for Bedrock players rides along
        if (this.fleet.of(event.getEntered()) != vehicle) event.setCancelled(true);
    }
    // endregion

    // region Protection
    private boolean isVehicle(@Nullable Entity entity) {
        return entity != null && this.fleet.of(entity) != null;
    }

    /** Bedrock players see the armor stand with its model: they must not take the model off. */
    @EventHandler(ignoreCancelled = true)
    public void onStandInManipulate(PlayerArmorStandManipulateEvent event) {
        if (isVehicle(event.getRightClicked())) event.setCancelled(true);
    }

    /** Not the hitboxes: they take no damage, and without this event there would be no {@link #onAttack}. */
    @EventHandler(ignoreCancelled = true)
    public void onDamage(EntityDamageEvent event) {
        if (isVehicle(event.getEntity()) && !(event.getEntity() instanceof Interaction)) event.setCancelled(true);
    }

    /** The seat is a pig: lightning would turn it into a piglin. */
    @EventHandler(ignoreCancelled = true)
    public void onZap(PigZapEvent event) {
        if (isVehicle(event.getEntity())) event.setCancelled(true);
    }

    /** The root would stay behind. */
    @EventHandler(ignoreCancelled = true)
    public void onPortal(EntityPortalEvent event) {
        if (isVehicle(event.getEntity())) event.setCancelled(true);
    }
    // endregion
}
