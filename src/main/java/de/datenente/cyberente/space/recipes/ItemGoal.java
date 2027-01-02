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
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.rounds.RoundGoal;
import de.datenente.cyberente.space.rounds.RoundHands;
import de.datenente.cyberente.space.rounds.RoundPlayers;
import de.datenente.cyberente.space.rounds.RoundRule;
import de.datenente.cyberente.space.rounds.RoundScore;
import de.datenente.cyberente.space.rounds.RoundTask;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Player;

/** Who crafts the announced item first; which recipe gives it is for the players to find out. */
final class ItemGoal implements RoundGoal {

    private static final About ABOUT = new About(
            "recipes.round.item",
            "recipes.round.item-hint",
            Material.CRAFTING_TABLE,
            RoundRule.FIRST,
            RoundHands.OWN,
            15);

    /**
     * Recipes for the grid in the inventory, with things that lie around in many landscapes and need no tool. Everything else could
     * need a crafting table, and that one is random as well.
     */
    static final List<Material> EASY = List.of(
            Material.OAK_PLANKS,
            Material.OAK_WOOD,
            Material.BIRCH_PLANKS,
            Material.BIRCH_WOOD,
            Material.SPRUCE_PLANKS,
            Material.SPRUCE_WOOD,
            Material.SANDSTONE,
            Material.COARSE_DIRT,
            Material.CLAY,
            Material.BONE_MEAL,
            Material.WHITE_WOOL,
            Material.SUGAR,
            Material.YELLOW_DYE,
            Material.RED_DYE,
            Material.PUMPKIN_SEEDS);

    private final TaskScheduler scheduler;
    private final Messages messages;
    private final RandomRecipes recipes;
    private final RecipeDiscoveries discoveries;
    private final RoundPlayers<Order> orders = new RoundPlayers<>();

    ItemGoal(TaskScheduler scheduler, Messages messages, RandomRecipes recipes, RecipeDiscoveries discoveries) {
        this.scheduler = scheduler;
        this.messages = messages;
        this.recipes = recipes;
        this.discoveries = discoveries;
    }

    @Override
    public About about() {
        return ABOUT;
    }

    @Override
    public CompletableFuture<RoundTask> begin(List<Player> players, RoundScore score) {
        World world = players.getFirst().getWorld();
        RandomRecipeMapping mapping = this.recipes
                .mapping(world)
                .orElseThrow(() -> new IllegalStateException(world.getName() + " has normal recipes"));
        List<CompletableFuture<Set<Material>>> known =
                players.stream().map(player -> known(player, world, mapping)).toList();
        return CompletableFuture.allOf(known.toArray(CompletableFuture<?>[]::new))
                .thenApply(ignored -> {
                    List<Set<Material>> all =
                            known.stream().map(CompletableFuture::join).toList();
                    Material original = choose(all, ThreadLocalRandom.current());
                    Order order = new Order(score, mapping.result(original));
                    this.orders.add(RoundGoal.ids(players), order);
                    return order;
                });
    }

    /** The recipes he has found out already; they are saved in him. */
    private CompletableFuture<Set<Material>> known(Player player, World world, RandomRecipeMapping mapping) {
        CompletableFuture<Set<Material>> known = new CompletableFuture<>();
        Runnable gone = () -> known.complete(Set.of());
        Runnable look = () -> known.complete(this.discoveries.of(player, world.getName(), mapping).stream()
                .map(RecipeDiscoveries.Discovery::original)
                .collect(Collectors.toUnmodifiableSet()));
        if (this.scheduler.runOn(player, look, gone) == null) gone.run();
        return known;
    }

    /** One of those that as few players as possible know: that is the fairest. */
    static Material choose(Collection<Set<Material>> known, Random random) {
        List<Material> fairest = new ArrayList<>();
        long fewest = Long.MAX_VALUE;
        for (Material original : EASY) {
            long knowing = known.stream().filter(all -> all.contains(original)).count();
            if (knowing < fewest) fairest.clear();
            fewest = Math.min(fewest, knowing);
            if (knowing == fewest) fairest.add(original);
        }
        return fairest.get(random.nextInt(fairest.size()));
    }

    void crafted(Player player, Material result) {
        this.orders
                .of(player.getUniqueId())
                .filter(order -> order.item == result)
                .ifPresent(order -> order.score.done(player.getUniqueId()));
    }

    /** What the players of one round have to craft. */
    private final class Order implements RoundTask {

        private final RoundScore score;
        private final Material item;

        private Order(RoundScore score, Material item) {
            this.score = score;
            this.item = item;
        }

        @Override
        public Component text() {
            return ItemGoal.this.messages.text("recipes.round.item-task", name());
        }

        @Override
        public Component look(Player player) {
            return ItemGoal.this.messages.text("recipes.round.item-bar", name());
        }

        private Component name() {
            return Component.translatable(this.item.translationKey());
        }

        @Override
        public void end() {
            ItemGoal.this.orders.remove(this);
        }
    }
}
