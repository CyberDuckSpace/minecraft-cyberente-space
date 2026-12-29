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
package de.datenente.cyberente.space.combat.gear;

import java.util.Arrays;
import org.bukkit.block.Crafter;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.CrafterCraftEvent;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.inventory.CraftingInventory;
import org.bukkit.inventory.ItemStack;

/** The recipes alone would lose the enchantments, and take a finished blade as if it were a normal sword. */
final class CombatCraftListener implements Listener {

    private final CombatItems items;

    CombatCraftListener(CombatItems items) {
        this.items = items;
    }

    @EventHandler
    public void onPrepare(PrepareItemCraftEvent event) {
        CraftingInventory grid = event.getInventory();
        if (event.isRepair()) {
            // Two of them would become a normal one
            if (Arrays.stream(grid.getMatrix())
                    .anyMatch(item -> CombatItem.of(item).isPresent())) grid.setResult(null);
            return;
        }
        ItemStack result = grid.getResult();
        if (CombatItem.of(result).isPresent()) grid.setResult(this.items.craft(result, grid.getMatrix()));
    }

    @EventHandler(ignoreCancelled = true)
    public void onCrafter(CrafterCraftEvent event) {
        if (CombatItem.of(event.getResult()).isEmpty()) return;
        if (!(event.getBlock().getState(false) instanceof Crafter crafter)) return;
        ItemStack made =
                this.items.craft(event.getResult(), crafter.getInventory().getContents());
        if (made == null) event.setCancelled(true);
        else event.setResult(made);
    }
}
