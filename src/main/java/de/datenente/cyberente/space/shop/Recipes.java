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
package de.datenente.cyberente.space.shop;

import de.datenente.cyberente.space.shop.Costs.Crafting;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.bukkit.inventory.CookingRecipe;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.Recipe;
import org.bukkit.inventory.RecipeChoice;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.inventory.ShapelessRecipe;
import org.bukkit.inventory.SmithingTransformRecipe;
import org.bukkit.inventory.StonecuttingRecipe;

/** The recipes of the server, for {@link Costs}. Fuel counts as free. */
final class Recipes {

    private final Map<String, ItemStack> own;

    /** @param own the items of the shop that are not of the game, by their id */
    Recipes(Map<String, ItemStack> own) {
        this.own = Map.copyOf(own);
    }

    List<Crafting> read(Iterator<Recipe> recipes) {
        List<Crafting> read = new ArrayList<>();
        recipes.forEachRemaining(recipe -> idOf(recipe.getResult()).ifPresent(result -> {
            List<Set<String>> ingredients = ingredients(recipe)
                    .filter(Objects::nonNull)
                    .map(this::fitting)
                    .toList();
            if (ingredients.isEmpty()) return;
            read.add(new Crafting(result, recipe.getResult().getAmount(), ingredients));
        }));
        return read;
    }

    /** Null for an empty place; none for a recipe that makes nothing new. */
    private static Stream<RecipeChoice> ingredients(Recipe recipe) {
        return switch (recipe) {
            case ShapedRecipe shaped ->
                Stream.of(shaped.getShape())
                        .flatMapToInt(String::chars)
                        .mapToObj(place -> shaped.getChoiceMap().get((char) place));
            case ShapelessRecipe shapeless -> shapeless.getChoiceList().stream();
            case CookingRecipe<?> cooking -> Stream.of(cooking.getInputChoice());
            case StonecuttingRecipe cutting -> Stream.of(cutting.getInputChoice());
            case SmithingTransformRecipe smithing ->
                Stream.of(smithing.getTemplate(), smithing.getBase(), smithing.getAddition());
            default -> Stream.empty();
        };
    }

    private Set<String> fitting(RecipeChoice choice) {
        return switch (choice) {
            case RecipeChoice.MaterialChoice materials ->
                materials.getChoices().stream()
                        .map(material -> material.getKey().getKey())
                        .collect(Collectors.toSet());
            case RecipeChoice.ExactChoice items ->
                items.getChoices().stream().flatMap(item -> idOf(item).stream()).collect(Collectors.toSet());
            default -> Set.of();
        };
    }

    /** Empty for an item the shop cannot know. */
    private Optional<String> idOf(ItemStack item) {
        if (item.isEmpty()) return Optional.empty();
        for (Map.Entry<String, ItemStack> known : this.own.entrySet()) {
            if (known.getValue().isSimilar(item)) return Optional.of(known.getKey());
        }
        boolean isPlain = item.isSimilar(ItemStack.of(item.getType()));
        return isPlain ? Optional.of(item.getType().getKey().getKey()) : Optional.empty();
    }
}
