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
package de.datenente.cyberente.servertest;

import static de.datenente.cyberente.servertest.ServerTestPlugin.eventually;
import static de.datenente.cyberente.servertest.ServerTestPlugin.isTrue;

import de.datenente.cyberente.space.features.Feature;
import de.datenente.cyberente.space.guns.LaserRifle;
import de.datenente.cyberente.space.guns.LaserSmg;
import de.datenente.cyberente.space.mining.MiningDrill;
import de.datenente.cyberente.space.mining.MiningLaser;
import java.util.Iterator;
import java.util.List;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.Recipe;
import org.bukkit.inventory.RecipeChoice;
import org.bukkit.inventory.ShapedRecipe;

/** Rifle, drill and mining laser at a crafting table: they come out of it and are no ingredient themselves. */
final class ToolRecipeChecks {

    private static final List<Feature> FEATURES = List.of(Feature.GUNS, Feature.MINING_TOOLS);

    private final SpaceServerTest server;

    ToolRecipeChecks(SpaceServerTest server) {
        this.server = server;
    }

    void run() {
        this.server.check("rifle, drill and mining laser can be crafted", () -> {
            for (Feature feature : FEATURES) this.server.space("enable " + feature.word());
            try (TestPlayer player = TestPlayer.joined(this.server, "Schmied")) {
                for (String id : List.of(LaserRifle.ID, LaserSmg.ID, MiningDrill.ID, MiningLaser.ID)) {
                    eventually(() -> SpaceServerTest.extraItems().create(id).isPresent(), id + " is still off");
                    player.act(() -> crafts(player, id));
                }
            } finally {
                for (Feature feature : FEATURES) this.server.space("disable " + feature.word());
            }
        });
    }

    private boolean crafts(TestPlayer player, String id) {
        ItemStack tool = SpaceServerTest.extraItems().create(id).orElseThrow();
        ItemStack[] grid = grid(recipe(tool));
        ItemStack made = craft(player, grid);
        isTrue(made.isSimilar(tool), id + " crafted: " + made);
        for (int slot = 0; slot < grid.length; slot++) {
            if (grid[slot] != null) grid[slot] = tool;
        }
        made = craft(player, grid);
        isTrue(made.isEmpty(), "crafted of " + id + ": " + made);
        return true;
    }

    private ShapedRecipe recipe(ItemStack tool) {
        for (Iterator<Recipe> all = this.server.getServer().recipeIterator(); all.hasNext(); ) {
            if (all.next() instanceof ShapedRecipe recipe && recipe.getResult().isSimilar(tool)) return recipe;
        }
        throw new AssertionError("no recipe for " + tool);
    }

    private static ItemStack[] grid(ShapedRecipe recipe) {
        ItemStack[] grid = new ItemStack[9];
        String[] shape = recipe.getShape();
        for (int row = 0; row < shape.length; row++) {
            for (int column = 0; column < shape[row].length(); column++) {
                RecipeChoice choice = recipe.getChoiceMap().get(shape[row].charAt(column));
                if (choice != null) grid[row * 3 + column] = choice.getItemStack();
            }
        }
        return grid;
    }

    /** With a player, because what guards the table hears only of those. */
    private ItemStack craft(TestPlayer player, ItemStack[] grid) {
        return this.server.getServer().craftItem(grid.clone(), player.player().getWorld(), player.player());
    }
}
