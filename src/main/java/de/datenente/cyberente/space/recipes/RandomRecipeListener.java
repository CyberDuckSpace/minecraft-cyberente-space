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
package de.datenente.cyberente.space.recipes;

import io.papermc.paper.event.inventory.ItemCraftedEvent;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.CrafterCraftEvent;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.inventory.ComplexRecipe;
import org.bukkit.inventory.CraftingInventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.Recipe;

/**
 * Swaps the results of crafting tables, the inventory grid and crafters in random recipe worlds. All events come on the thread of
 * the player or block.
 */
public final class RandomRecipeListener implements Listener {

    private final RandomRecipes recipes;
    private final RecipeDiscoveries discoveries;
    private final RecipeNews news;
    private final RecipeRounds rounds;

    RandomRecipeListener(RandomRecipes recipes, RecipeDiscoveries discoveries, RecipeNews news, RecipeRounds rounds) {
        this.recipes = recipes;
        this.discoveries = discoveries;
        this.news = news;
        this.rounds = rounds;
    }

    /** Shows the swapped result. The game hands out what is shown, also with a shift click. */
    @EventHandler(priority = EventPriority.HIGH)
    public void onPrepare(PrepareItemCraftEvent event) {
        CraftingInventory inventory = event.getInventory();
        Recipe recipe = event.getRecipe();
        ItemStack result = inventory.getResult();
        if (recipe == null || result == null || result.isEmpty()) return;
        World world = event.getView().getPlayer().getWorld();
        this.recipes.replace(world, recipe, result).ifPresent(inventory::setResult);
    }

    /**
     * Remembers what came out. The game calls this only for what the player really got, for each round of a shift click and
     * before it takes the ingredients; it asks {@link #onPrepare} again before the next round.
     */
    @EventHandler
    public void onCrafted(ItemCraftedEvent event) {
        Player player = event.getPlayer();
        World world = player.getWorld();
        RandomRecipeMapping mapping = this.recipes.mapping(world).orElse(null);
        if (mapping == null) return;
        if (!(player.getOpenInventory().getTopInventory() instanceof CraftingInventory grid)) return;
        Recipe recipe = grid.getRecipe();
        if (recipe == null || recipe instanceof ComplexRecipe) return;
        // They can have changed a moment ago
        this.news.look(player);
        RecipeDiscoveries.Discovery discovery = new RecipeDiscoveries.Discovery(
                world.getName(),
                recipe.getResult().getType(),
                event.getCraftedItem().getType());
        if (!discovery.fits(mapping)) return;
        boolean isNew = this.discoveries.add(player, discovery, mapping);
        this.rounds.crafted(player, discovery.result(), isNew);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onCrafter(CrafterCraftEvent event) {
        World world = event.getBlock().getWorld();
        this.recipes.replace(world, event.getRecipe(), event.getResult()).ifPresent(event::setResult);
    }
}
