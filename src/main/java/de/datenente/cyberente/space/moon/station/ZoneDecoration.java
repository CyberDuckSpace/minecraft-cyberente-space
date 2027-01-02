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
package de.datenente.cyberente.space.moon.station;

import com.destroystokyo.paper.MaterialTags;
import io.papermc.paper.event.player.PlayerFlowerPotManipulateEvent;
import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.block.Block;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.EnderCrystal;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Hanging;
import org.bukkit.entity.ItemFrame;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityPlaceEvent;
import org.bukkit.event.hanging.HangingBreakByEntityEvent;
import org.bukkit.event.hanging.HangingBreakEvent;
import org.bukkit.event.hanging.HangingPlaceEvent;
import org.bukkit.event.player.PlayerArmorStandManipulateEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.Nullable;

/** What hangs and stands in a {@link StationZone} besides its blocks: pictures, item frames, armor stands and signs. */
public final class ZoneDecoration implements Listener {

    private final StationZone zone;

    public ZoneDecoration(StationZone zone) {
        this.zone = zone;
    }

    private void protect(Cancellable event, Entity decoration, @Nullable Entity cause) {
        Block block = decoration.getLocation().getBlock();
        this.zone.protect(event, block, cause);
    }

    @EventHandler(ignoreCancelled = true)
    public void onHangingPlace(HangingPlaceEvent event) {
        protect(event, event.getEntity(), event.getPlayer());
    }

    /** Also by explosions; without the block behind it a picture falls anyway. */
    @EventHandler(ignoreCancelled = true)
    public void onHangingBreak(HangingBreakEvent event) {
        if (event.getCause() == HangingBreakEvent.RemoveCause.PHYSICS) return;
        Entity remover = event instanceof HangingBreakByEntityEvent byEntity ? byEntity.getRemover() : null;
        protect(event, event.getEntity(), remover);
    }

    /** Boats and minecarts are no decoration. */
    @EventHandler(ignoreCancelled = true)
    public void onPlace(EntityPlaceEvent event) {
        if (isDecoration(event.getEntity())) protect(event, event.getEntity(), event.getPlayer());
    }

    /** The first hit takes the item out of its frame. */
    @EventHandler(ignoreCancelled = true)
    public void onHit(EntityDamageByEntityEvent event) {
        if (isDecoration(event.getEntity())) protect(event, event.getEntity(), event.getDamager());
    }

    @EventHandler(ignoreCancelled = true)
    public void onFrame(PlayerInteractEntityEvent event) {
        if (event.getRightClicked() instanceof ItemFrame frame) protect(event, frame, event.getPlayer());
    }

    @EventHandler(ignoreCancelled = true)
    public void onArmorStand(PlayerArmorStandManipulateEvent event) {
        protect(event, event.getRightClicked(), event.getPlayer());
    }

    @EventHandler(ignoreCancelled = true)
    public void onFlowerPot(PlayerFlowerPotManipulateEvent event) {
        this.zone.protect(event, event.getFlowerpot(), event.getPlayer());
    }

    /** Text, color and wax. */
    @EventHandler(priority = EventPriority.LOW)
    public void onSign(PlayerInteractEvent event) {
        Block block = event.getClickedBlock();
        if (block == null || !event.getAction().isRightClick() || !Tag.ALL_SIGNS.isTagged(block.getType())) return;
        if (event.useInteractedBlock() == Event.Result.DENY) return;
        if (changesSigns(event.getItem())) this.zone.protect(event, block, event.getPlayer());
        else this.zone.protectQuietly(event, block, event.getPlayer());
    }

    /** With anything else a click only opens the text, and whoever does that mostly wants to read it. */
    static boolean changesSigns(@Nullable ItemStack item) {
        if (item == null) return false;
        Material type = item.getType();
        return MaterialTags.DYES.isTagged(type)
                || type == Material.INK_SAC
                || type == Material.GLOW_INK_SAC
                || type == Material.HONEYCOMB;
    }

    private static boolean isDecoration(Entity entity) {
        return entity instanceof Hanging || entity instanceof ArmorStand || entity instanceof EnderCrystal;
    }
}
