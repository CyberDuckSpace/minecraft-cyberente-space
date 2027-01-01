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
package de.datenente.cyberente.space.town.inventions;

import java.util.Arrays;
import java.util.function.Predicate;
import org.bukkit.block.Container;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.CrafterCraftEvent;
import org.bukkit.event.inventory.BrewEvent;
import org.bukkit.event.inventory.PrepareAnvilEvent;
import org.bukkit.event.inventory.PrepareGrindstoneEvent;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.Nullable;

/** No invention gets used up as what it is made of: feather, membrane, boots and horn all have a use in the game. */
final class InventionGuard implements Listener {

    private static boolean isInvention(@Nullable ItemStack item) {
        return InventionItems.of(item).isPresent();
    }

    private static boolean isIn(@Nullable ItemStack[] items) {
        return Arrays.stream(items).anyMatch((Predicate<@Nullable ItemStack>) InventionGuard::isInvention);
    }

    @EventHandler
    public void onCraft(PrepareItemCraftEvent event) {
        if (isIn(event.getInventory().getMatrix())) event.getInventory().setResult(null);
    }

    @EventHandler(ignoreCancelled = true)
    public void onCrafter(CrafterCraftEvent event) {
        if (event.getBlock().getState(false) instanceof Container crafter
                && isIn(crafter.getInventory().getContents())) {
            event.setCancelled(true);
        }
    }

    /** The boots can be repaired and enchanted like others, everything can get a name. */
    @EventHandler
    public void onAnvil(PrepareAnvilEvent event) {
        ItemStack first = event.getInventory().getFirstItem();
        ItemStack second = event.getInventory().getSecondItem();
        boolean isBoots = InventionItems.is(first, Invention.POND_BOOTS);
        boolean isUsedUp = isInvention(second) && !(isBoots && InventionItems.is(second, Invention.POND_BOOTS));
        boolean changes = isInvention(first) && !isBoots && second != null && !second.isEmpty();
        // Straight from the feet into the anvil: the lent enchantment would become a real one
        boolean isLent = WaterSpeed.isLent(first) || WaterSpeed.isLent(second);
        if (isUsedUp || changes || isLent) event.setResult(null);
    }

    /** On Bedrock the boots can be thrown away straight from the feet. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDrop(PlayerDropItemEvent event) {
        ItemStack item = event.getItemDrop().getItemStack();
        if (!WaterSpeed.isLent(item)) return;
        WaterSpeed.clean(item);
        event.getItemDrop().setItemStack(item);
    }

    /** It makes a new item of two boots, without what is special about them. */
    @EventHandler
    public void onGrindstone(PrepareGrindstoneEvent event) {
        if (isIn(event.getInventory().getContents())) event.setResult(null);
    }

    @EventHandler(ignoreCancelled = true)
    public void onBrew(BrewEvent event) {
        if (isInvention(event.getContents().getIngredient())) event.setCancelled(true);
    }
}
