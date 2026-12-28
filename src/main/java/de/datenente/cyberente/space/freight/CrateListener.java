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
package de.datenente.cyberente.space.freight;

import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityChangeBlockEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.inventory.InventoryMoveItemEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.PlayerInventory;

/**
 * Loading crates as blocks. Nothing but {@link CrateYard} takes them away, and the barrel never opens: also while the orders
 * are switched off.
 */
final class CrateListener implements Listener {

    private final CrateItem item;
    private final CrateYard yard;
    private final CrateMenu menu;

    CrateListener(CrateItem item, CrateYard yard, CrateMenu menu) {
        this.item = item;
        this.yard = yard;
        this.menu = menu;
    }

    // region Players
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        if (this.item.isCrate(event.getItemInHand()) && !this.yard.canPlace(event.getPlayer(), event.getBlock())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlaced(BlockPlaceEvent event) {
        if (this.item.isCrate(event.getItemInHand())) this.yard.placed(event.getPlayer(), event.getBlock());
    }

    /** The crate stays until the database has let go of it. */
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        CrateItem.read(event.getBlock()).ifPresent(crate -> {
            event.setCancelled(true);
            this.yard.dismantle(event.getPlayer(), crate);
        });
    }

    /** Placing blocks against it (sneaking) stays possible. */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onUse(PlayerInteractEvent event) {
        Block block = event.getClickedBlock();
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK || block == null) return;
        Player player = event.getPlayer();
        if (player.getGameMode() == GameMode.SPECTATOR || wantsToPlace(player)) return;
        CrateItem.read(block).ifPresent(crate -> {
            event.setCancelled(true);
            if (event.getHand() == EquipmentSlot.HAND) this.menu.open(player, crate);
        });
    }

    private static boolean wantsToPlace(Player player) {
        PlayerInventory items = player.getInventory();
        return player.isSneaking()
                && !(items.getItemInMainHand().isEmpty()
                        && items.getItemInOffHand().isEmpty());
    }
    // endregion

    // region World
    @EventHandler(ignoreCancelled = true)
    public void onExplode(EntityExplodeEvent event) {
        event.blockList().removeIf(CrateItem::isCrate);
    }

    @EventHandler(ignoreCancelled = true)
    public void onExplode(BlockExplodeEvent event) {
        event.blockList().removeIf(CrateItem::isCrate);
    }

    /** For example the wither. */
    @EventHandler(ignoreCancelled = true)
    public void onChange(EntityChangeBlockEvent event) {
        if (CrateItem.isCrate(event.getBlock())) event.setCancelled(true);
    }

    /** Hoppers do this all the time: the type first, that is only a field. */
    @EventHandler(ignoreCancelled = true)
    public void onMove(InventoryMoveItemEvent event) {
        if (isCrate(event.getDestination()) || isCrate(event.getSource())) event.setCancelled(true);
    }

    /** Both blocks touch each other, so they are in the same region (Folia). */
    private static boolean isCrate(Inventory inventory) {
        if (inventory.getType() != InventoryType.BARREL) return false;
        Location place = inventory.getLocation();
        return place != null && CrateItem.isCrate(place.getBlock());
    }
    // endregion
}
