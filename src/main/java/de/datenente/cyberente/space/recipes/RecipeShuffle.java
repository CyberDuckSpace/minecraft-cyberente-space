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
import de.datenente.cyberente.scheduler.TaskScheduler;
import java.util.function.Consumer;
import java.util.logging.Logger;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

/** Other recipes: every week for all worlds, or when an admin wants them in one. */
final class RecipeShuffle {

    /** What came of the wish of an admin. */
    enum Result {
        DONE,
        /** There is none with the name. */
        UNKNOWN_WORLD,
        /** It belongs to something else. */
        TAKEN_WORLD,
        /** The recipes stay normal, see the log. */
        NOT_SEPARATE
    }

    private static final long PERIOD_TICKS = 20;

    private final Logger logger;
    private final TaskScheduler scheduler;
    private final WorldsConfig worlds;
    private final RecipeMode mode;
    private final RecipeCalendar calendar;
    private final RandomRecipes recipes;
    private final Consumer<Player> changed;

    /** @param changed for everybody who is online, on his thread: the recipes around him may be others now */
    RecipeShuffle(
            Logger logger,
            TaskScheduler scheduler,
            WorldsConfig worlds,
            RecipeMode mode,
            RecipeCalendar calendar,
            RandomRecipes recipes,
            Consumer<Player> changed) {
        this.logger = logger;
        this.scheduler = scheduler;
        this.worlds = worlds;
        this.mode = mode;
        this.calendar = calendar;
        this.recipes = recipes;
        this.changed = changed;
    }

    void start() {
        this.scheduler.runGlobalTimer(task -> check(), PERIOD_TICKS, PERIOD_TICKS);
    }

    private void check() {
        if (!this.calendar.turn()) return;
        this.recipes.forgetOld();
        this.logger.info("The random recipes of the week from " + this.calendar.monday() + " are there");
        tellAll();
    }

    private void tellAll() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            this.scheduler.runOn(player, () -> this.changed.accept(player), null);
        }
    }

    /** Switches random recipes on, or mixes them again with another seed; those of the next weeks follow from it too. */
    Result shuffle(String world, long seed) {
        if (!this.mode.knows(world)) return Result.UNKNOWN_WORLD;
        if (!this.mode.canTake(world)) return Result.TAKEN_WORLD;
        this.mode.take(world, seed);
        tellAll();
        return this.mode.worlds().isIn(world) ? Result.DONE : Result.NOT_SEPARATE;
    }

    /** Back to normal recipes; the items stay in the world. */
    Result disable(String world) {
        if (!this.worlds.setRandomRecipes(world, false, null)) return Result.UNKNOWN_WORLD;
        tellAll();
        return Result.DONE;
    }
}
