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
package de.datenente.cyberente.space.build;

import de.datenente.cyberente.space.waiting.PutAway;
import de.datenente.cyberente.space.waiting.PutAway.Reason;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.player.PlayerArmorStandManipulateEvent;
import org.bukkit.event.player.PlayerInteractAtEntityEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * Lets admins use the {@link AdminItems}. They never get into another block or onto an entity, and for everybody else they do
 * nothing and are gone with the first use.
 */
public final class AdminItemListener implements Listener {

    private final BuildMode mode;
    private final AdminItems items;

    public AdminItemListener(BuildMode mode, AdminItems items) {
        this.mode = mode;
        this.items = items;
    }

    /** Before everything that opens on a click. */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onClick(PlayerInteractEvent event) {
        ItemStack item = event.getItem();
        if (!AdminItems.isOne(item)) return;
        Player player = event.getPlayer();
        AdminItem kind = usable(item, player);
        Block block = event.getClickedBlock();
        if (kind == null || block == null) {
            event.setCancelled(true);
            if (!PutAway.isOn(player, Reason.BUILD)) remove(player, event.getHand());
            return;
        }
        if (event.getHand() != EquipmentSlot.HAND) {
            event.setCancelled(true);
            return;
        }
        boolean isLeft = event.getAction() == Action.LEFT_CLICK_BLOCK;
        boolean isDone = kind.onClick(player, new AdminItem.Click(block, event.getBlockFace(), isLeft));
        // With such an item in the hand nobody breaks blocks by mistake
        if (isDone || isLeft || isOpening(player, block)) event.setCancelled(true);
        else event.setUseItemInHand(Event.Result.ALLOW);
    }

    /** Chests, shelves and pots would take it. Denying only the block does not help: then Paper places nothing either. */
    private static boolean isOpening(Player player, Block block) {
        return !player.isSneaking() && block.getType().isInteractable();
    }

    private @Nullable AdminItem usable(ItemStack item, Player player) {
        return this.mode.isOn(player) && PutAway.isOn(player, Reason.BUILD)
                ? this.items.of(item, player).orElse(null)
                : null;
    }

    private static void remove(Player player, @Nullable EquipmentSlot hand) {
        if (hand != null) player.getInventory().setItem(hand, null);
    }

    /** After the guards of zones and worlds. */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPlacing(BlockPlaceEvent event) {
        if (!AdminItems.isOne(event.getItemInHand())) return;
        Player player = event.getPlayer();
        AdminItem kind = usable(event.getItemInHand(), player);
        if (kind == null || !kind.canPlace(player, event.getBlockPlaced())) event.setCancelled(true);
    }

    /** After the listeners of the block itself. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlaced(BlockPlaceEvent event) {
        AdminItem kind = usable(event.getItemInHand(), event.getPlayer());
        if (kind != null) kind.onPlace(event.getPlayer(), event.getBlockPlaced());
    }

    // region Entities
    @EventHandler(priority = EventPriority.LOWEST)
    public void onEntity(PlayerInteractEntityEvent event) {
        if (AdminItems.isOne(event.getPlayer().getInventory().getItem(event.getHand()))) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onEntity(PlayerInteractAtEntityEvent event) {
        if (AdminItems.isOne(event.getPlayer().getInventory().getItem(event.getHand()))) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onArmorStand(PlayerArmorStandManipulateEvent event) {
        if (AdminItems.isOne(event.getPlayerItem())) event.setCancelled(true);
    }
    // endregion
}
