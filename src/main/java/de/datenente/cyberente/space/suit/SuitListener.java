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
package de.datenente.cyberente.space.suit;

import de.datenente.cyberente.scheduler.TaskScheduler;
import io.papermc.paper.event.player.PlayerInventorySlotChangeEvent;
import java.util.function.Predicate;
import org.bukkit.Bukkit;
import org.bukkit.block.Crafter;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.CrafterCraftEvent;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerResourcePackStatusEvent;
import org.bukkit.inventory.CraftingInventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

/** Crafting space suits, and their look for the player who carries them. */
public final class SuitListener implements Listener {

    private final SuitItems items;
    private final TaskScheduler scheduler;
    private final Predicate<Player> hasPack;

    public SuitListener(SuitItems items, TaskScheduler scheduler, Predicate<Player> hasPack) {
        this.items = items;
        this.scheduler = scheduler;
        this.hasPack = hasPack;
    }

    // region Crafting
    /** The recipe alone would lose the enchantments; two parts repaired in the grid would become plain netherite. */
    @EventHandler
    public void onPrepare(PrepareItemCraftEvent event) {
        CraftingInventory grid = event.getInventory();
        if (event.isRepair()) {
            for (ItemStack ingredient : grid.getMatrix()) {
                if (SuitItems.isSuit(ingredient)) grid.setResult(null);
            }
            return;
        }
        ItemStack result = grid.getResult();
        if (SuitItems.isSuit(result)) grid.setResult(this.items.craft(result, grid.getMatrix()));
    }

    @EventHandler(ignoreCancelled = true)
    public void onCrafter(CrafterCraftEvent event) {
        if (!SuitItems.isSuit(event.getResult())) return;
        if (!(event.getBlock().getState(false) instanceof Crafter crafter)) return;
        ItemStack suit =
                this.items.craft(event.getResult(), crafter.getInventory().getContents());
        if (suit == null) event.setCancelled(true);
        else event.setResult(suit);
    }
    // endregion

    // region Look
    /** Crafted, picked up or given by somebody with another look. */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onSlotChange(PlayerInventorySlotChangeEvent event) {
        dress(event.getPlayer(), event.getSlot());
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        dressAll(event.getPlayer());
    }

    /** In the next tick: by then the core knows about the pack too. */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onResourcePackStatus(PlayerResourcePackStatusEvent event) {
        Player player = event.getPlayer();
        this.scheduler.runOn(player, () -> dressAll(player), null);
    }

    /** The combat suits were switched on or off. */
    void dressEverybody() {
        for (Player player : Bukkit.getOnlinePlayers()) this.scheduler.runOn(player, () -> dressAll(player), null);
    }

    private void dressAll(Player player) {
        for (int slot = 0; slot < player.getInventory().getSize(); slot++) dress(player, slot);
    }

    private void dress(Player player, int slot) {
        PlayerInventory inventory = player.getInventory();
        // The crafting grid is not part of it
        if (slot < 0 || slot >= inventory.getSize()) return;
        ItemStack item = inventory.getItem(slot);
        if (!SuitItems.isSuit(item)) return;
        // A copy: if the item itself changes during the slot event, the client gets the old look and never the new one
        boolean isOutdated = this.items.isOutdated(item);
        ItemStack dressed = isOutdated ? this.items.upToDate(item) : item.clone();
        if (SuitItems.dress(dressed, this.hasPack.test(player)) || isOutdated) inventory.setItem(slot, dressed);
    }
    // endregion
}
