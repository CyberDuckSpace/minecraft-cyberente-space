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
package de.datenente.cyberente.space.missions.gear;

import de.datenente.cyberente.space.waiting.ThingsBackEvent;
import java.util.Arrays;
import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.block.Block;
import org.bukkit.block.Container;
import org.bukkit.entity.Allay;
import org.bukkit.entity.Breedable;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Hanging;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.CrafterCraftEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.inventory.PrepareInventoryResultEvent;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.event.player.PlayerArmorStandManipulateEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

/** Tells the {@link GearKeeper} what happens, and keeps {@link Gear} from being used for anything but its mission. */
public final class GearListener implements Listener {

    private final GearKeeper keeper;

    public GearListener(GearKeeper keeper) {
        this.keeper = keeper;
    }

    // region Going away
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onOpen(InventoryOpenEvent event) {
        if (event.getPlayer() instanceof Player player) this.keeper.open(player, event.getInventory());
    }

    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        if (event.getPlayer() instanceof Player player) this.keeper.close(player);
    }

    /** A mission may be over since he has put them away. */
    @EventHandler
    public void onThingsBack(ThingsBackEvent event) {
        this.keeper.clean(event.getPlayer().getUniqueId());
    }

    /** Before the death skull of CyberEnte takes the drops, after Core has locked the inventory of somebody who is moved. */
    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onDeath(PlayerDeathEvent event) {
        this.keeper.die(event.getPlayer(), event.getDrops());
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDrop(PlayerDropItemEvent event) {
        Item dropped = event.getItemDrop();
        ItemStack before = dropped.getItemStack();
        if (this.keeper.keeps(event.getPlayer(), before)) {
            event.setCancelled(true);
            return;
        }
        ItemStack rest = this.keeper.drop(event.getPlayer(), before);
        if (rest == null) dropped.remove();
        else if (rest != before) dropped.setItemStack(rest);
    }
    // endregion

    // region Only for the mission
    @EventHandler
    public void onCraft(PrepareItemCraftEvent event) {
        if (holdsGear(event.getInventory())) event.getInventory().setResult(null);
    }

    /** Anvil, grindstone, cartography table and so on. */
    @EventHandler
    public void onPrepare(PrepareInventoryResultEvent event) {
        if (holdsGear(event.getInventory())) event.setResult(null);
    }

    @EventHandler(ignoreCancelled = true)
    public void onCrafter(CrafterCraftEvent event) {
        if (event.getBlock().getState(false) instanceof Container crafter && holdsGear(crafter.getInventory())) {
            event.setCancelled(true);
        }
    }

    private static boolean holdsGear(Inventory inventory) {
        return Arrays.stream(inventory.getContents()).anyMatch(Gear::isGear);
    }

    /** Blocks that take what is in the hand. */
    @EventHandler(ignoreCancelled = true)
    public void onUse(PlayerInteractEvent event) {
        Block block = event.getClickedBlock();
        if (block != null
                && event.getAction() == Action.RIGHT_CLICK_BLOCK
                && takesItems(block.getType())
                && Gear.isGear(event.getItem())) {
            event.setUseInteractedBlock(Event.Result.DENY);
        }
    }

    private static boolean takesItems(Material block) {
        return block == Material.COMPOSTER
                || block == Material.DECORATED_POT
                || block == Material.LODESTONE
                || Tag.WOODEN_SHELVES.isTagged(block);
    }

    /** Animals are only led with it, not fed; frames and allays do not get it. */
    @EventHandler(ignoreCancelled = true)
    public void onUseOn(PlayerInteractEntityEvent event) {
        Entity entity = event.getRightClicked();
        if ((entity instanceof Breedable || entity instanceof Hanging || entity instanceof Allay)
                && Gear.isGear(event.getPlayer().getInventory().getItem(event.getHand()))) {
            event.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onArmorStand(PlayerArmorStandManipulateEvent event) {
        if (Gear.isGear(event.getPlayerItem())) event.setCancelled(true);
    }
    // endregion
}
