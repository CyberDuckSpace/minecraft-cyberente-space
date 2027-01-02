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
import de.datenente.cyberente.space.rounds.CountingGoal;
import de.datenente.cyberente.space.rounds.RoundGoal;
import de.datenente.cyberente.space.rounds.RoundHands;
import de.datenente.cyberente.space.rounds.RoundRule;
import java.util.List;
import org.bukkit.Material;
import org.bukkit.entity.Player;

/** What rounds with random recipes can be about, and what counts for them. */
final class RecipeRounds {

    private final ItemGoal item;
    private final CountingGoal discoveries;

    RecipeRounds(TaskScheduler scheduler, Messages messages, RandomRecipes recipes, RecipeDiscoveries known) {
        this.item = new ItemGoal(scheduler, messages, recipes, known);
        this.discoveries = new CountingGoal(
                messages,
                new RoundGoal.About(
                        "recipes.round.discoveries",
                        "recipes.round.discoveries-hint",
                        Material.KNOWLEDGE_BOOK,
                        RoundRule.MOST,
                        RoundHands.OWN,
                        15),
                (score, player) -> messages.text("recipes.round.discoveries-bar", score.points(player)));
    }

    List<RoundGoal> goals() {
        return List.of(this.item, this.discoveries);
    }

    /** @param isNew whether he did not know the recipe before */
    void crafted(Player player, Material result, boolean isNew) {
        this.item.crafted(player, result);
        if (isNew) this.discoveries.score(player).ifPresent(score -> score.point(player.getUniqueId()));
    }
}
