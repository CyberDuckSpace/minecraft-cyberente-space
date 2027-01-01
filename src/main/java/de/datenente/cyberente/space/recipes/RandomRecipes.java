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

import de.datenente.cyberente.configuration.WorldsConfig;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;
import java.util.logging.Logger;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.inventory.ComplexRecipe;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.Recipe;

/**
 * The random recipe worlds ({@code randomRecipes} in the {@code worlds.json} of Core): crafting gives another item there, fixed for
 * a week per world and seed. Thread-safe (Folia: worlds craft on different threads).
 */
public final class RandomRecipes {

    /** Spreads the weeks over all seeds. */
    private static final long WEEK_STEP = 0x9E3779B97F4A7C15L;

    /** A mapping belongs to a world and its seed, so a new seed needs no clearing of the cache. */
    private record Key(String world, long seed) {}

    private final Logger logger;
    private final WorldsConfig worldsConfig;
    private final Predicate<String> isSeparate;
    private final RecipeCalendar calendar;
    private final BooleanSupplier enabled;
    private final Map<Key, RandomRecipeMapping> mappings = new ConcurrentHashMap<>();

    /** The results of all recipes; empty until {@link #load}. */
    private volatile Set<Material> pool = Set.of();

    /**
     * @param isSeparate whether the items of this world stay there; without that the recipes are normal, or cheap items would
     *     become valuable ones for everywhere
     * @param enabled while false, every world has normal recipes; its setting stays
     */
    RandomRecipes(
            Logger logger,
            WorldsConfig worldsConfig,
            Predicate<String> isSeparate,
            RecipeCalendar calendar,
            BooleanSupplier enabled) {
        this.logger = logger;
        this.worldsConfig = worldsConfig;
        this.isSeparate = isSeparate;
        this.calendar = calendar;
        this.enabled = enabled;
    }

    /** Collects the results of all recipes, once all plugins have added theirs. */
    void load(Iterator<Recipe> recipes) {
        Set<Material> results = ConcurrentHashMap.newKeySet();
        recipes.forEachRemaining(recipe -> {
            Material material = recipe.getResult().getType();
            if (!material.isAir()) results.add(material);
        });
        this.pool = Set.copyOf(results);
        this.mappings.clear();
        for (String world : this.worldsConfig.getWorlds().keySet()) {
            if (!this.worldsConfig.hasRandomRecipes(world)) continue;
            this.logger.info("World " + world + " has random recipes (" + results.size() + " items), of the week from "
                    + this.calendar.monday());
            if (!this.isSeparate.test(world)) {
                this.logger.warning(
                        "World " + world + " has normal recipes until it is in the mode of the random recipes");
            }
        }
    }

    boolean isEnabled() {
        return this.enabled.getAsBoolean();
    }

    /** Whether the recipes of this world are swapped right now. */
    boolean isRandom(String world) {
        return isEnabled() && this.worldsConfig.hasRandomRecipes(world) && this.isSeparate.test(world);
    }

    /** The mapping of a random recipe world; empty for all other worlds. */
    Optional<RandomRecipeMapping> mapping(World world) {
        String name = world.getName();
        if (!isRandom(name)) return Optional.empty();
        Long configured = this.worldsConfig.getWorld(name).getRecipeSeed();
        long first = configured == null ? world.getSeed() : configured;
        Key key = new Key(name, first ^ this.calendar.monday().toEpochDay() * WEEK_STEP);
        return Optional.of(
                this.mappings.computeIfAbsent(key, ignored -> RandomRecipeMapping.create(this.pool, key.seed(), name)));
    }

    /**
     * What crafting gives in this world instead of {@code result}; empty if nothing changes. Special recipes stay
     * normal: their result takes over data of the ingredients (dyed shulker boxes with content, repaired tools, copied
     * maps), which would be lost.
     */
    Optional<ItemStack> replace(World world, Recipe recipe, ItemStack result) {
        if (recipe instanceof ComplexRecipe) return Optional.empty();
        return mapping(world)
                .map(mapping -> mapping.result(result.getType()))
                .map(item -> new ItemStack(item, Math.min(result.getAmount(), item.getMaxStackSize())));
    }

    /** The mappings of the last week are no longer needed. */
    void forgetOld() {
        this.mappings.clear();
    }

    /** All worlds in {@code worlds.json}, for suggestions. */
    List<String> worlds() {
        return this.worldsConfig.getWorlds().keySet().stream().sorted().toList();
    }
}
