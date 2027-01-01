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
package de.datenente.cyberente.space.tools;

import java.util.Arrays;
import java.util.List;
import java.util.function.Predicate;
import org.bukkit.block.Container;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.CrafterCraftEvent;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.Nullable;

/** Our items are no ingredients for the recipes of what they are made of, neither by hand nor in a crafter. */
public final class CraftingGuard implements Listener {

    private final List<Predicate<@Nullable ItemStack>> ours;

    /** @param ours each finds some of the items; empty slots are null */
    public CraftingGuard(List<Predicate<@Nullable ItemStack>> ours) {
        this.ours = List.copyOf(ours);
    }

    @EventHandler
    public void onCraft(PrepareItemCraftEvent event) {
        if (holdsOurs(event.getInventory().getMatrix())) event.getInventory().setResult(null);
    }

    @EventHandler(ignoreCancelled = true)
    public void onCrafter(CrafterCraftEvent event) {
        if (event.getBlock().getState(false) instanceof Container crafter
                && holdsOurs(crafter.getInventory().getContents())) {
            event.setCancelled(true);
        }
    }

    private boolean holdsOurs(@Nullable ItemStack[] grid) {
        return Arrays.stream(grid).anyMatch(item -> this.ours.stream().anyMatch(rule -> rule.test(item)));
    }
}
