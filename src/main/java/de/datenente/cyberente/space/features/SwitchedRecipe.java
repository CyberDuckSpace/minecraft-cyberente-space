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
package de.datenente.cyberente.space.features;

import java.util.function.BooleanSupplier;
import java.util.function.Predicate;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.CrafterCraftEvent;
import org.bukkit.event.inventory.CraftItemEvent;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.inventory.Recipe;
import org.jspecify.annotations.Nullable;

/**
 * An item that can only be crafted while its feature is on. The recipe itself stays registered: adding or removing one
 * while the server runs reloads the recipes and advancements of all players.
 */
public final class SwitchedRecipe implements Listener {

    private final Predicate<Recipe> recipe;
    private final BooleanSupplier enabled;

    /** @param recipe whether it is the recipe of this item */
    public SwitchedRecipe(Predicate<Recipe> recipe, BooleanSupplier enabled) {
        this.recipe = recipe;
        this.enabled = enabled;
    }

    boolean isBlocked(@Nullable Recipe used) {
        return used != null && !this.enabled.getAsBoolean() && this.recipe.test(used);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPrepare(PrepareItemCraftEvent event) {
        if (isBlocked(event.getRecipe())) event.getInventory().setResult(null);
    }

    /** The item was already in the grid when the feature was switched off. */
    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onCraft(CraftItemEvent event) {
        if (isBlocked(event.getRecipe())) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onCrafter(CrafterCraftEvent event) {
        if (isBlocked(event.getRecipe())) event.setCancelled(true);
    }
}
