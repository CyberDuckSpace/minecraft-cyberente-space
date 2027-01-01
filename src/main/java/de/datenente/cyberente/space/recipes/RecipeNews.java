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

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.modes.MinigameMode;
import de.datenente.cyberente.space.worlds.WorldChangedEvent;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.CraftingInventory;
import org.bukkit.inventory.Inventory;

/** Tells every player once that the recipes are others now: at once if he is there, otherwise when he comes. */
final class RecipeNews implements Listener {

    private final RandomRecipes recipes;
    private final RecipeDiscoveries discoveries;
    private final MinigameMode mode;
    private final Messages messages;

    RecipeNews(RandomRecipes recipes, RecipeDiscoveries discoveries, MinigameMode mode, Messages messages) {
        this.recipes = recipes;
        this.discoveries = discoveries;
        this.mode = mode;
        this.messages = messages;
    }

    @EventHandler
    public void onChangedWorld(WorldChangedEvent event) {
        Player player = event.getPlayer();
        if (!this.mode.isIn(player.getWorld())) return;
        if (!this.mode.isIn(event.getFrom())) this.messages.send(player, "recipes.welcome");
        look(player);
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        look(event.getPlayer());
    }

    /** On the player's thread. */
    void look(Player player) {
        this.recipes.mapping(player.getWorld()).ifPresent(mapping -> {
            if (this.discoveries.begin(player, player.getWorld().getName(), mapping)) {
                this.messages.send(player, "recipes.new");
            }
        });
    }

    /** The recipes may have changed while he is crafting: what lies in the grid stays, the game asks again what comes out. */
    void changed(Player player) {
        look(player);
        Inventory open = player.getOpenInventory().getTopInventory();
        if (open instanceof CraftingInventory grid) grid.setMatrix(grid.getMatrix());
    }
}
