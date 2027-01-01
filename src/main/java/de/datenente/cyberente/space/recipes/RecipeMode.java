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
import de.datenente.cyberente.configuration.mappings.WorldsObject;
import de.datenente.cyberente.modes.PlayMode;
import de.datenente.cyberente.modes.PlayModes;
import de.datenente.cyberente.space.modes.MinigameMode;
import de.datenente.cyberente.utils.worlds.WorldTypes;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.logging.Logger;
import org.bukkit.Bukkit;
import org.bukkit.World;

/** The worlds with random recipes as a mode of Core. */
final class RecipeMode {

    /** Never change it: inventories and money are saved with it. */
    static final PlayMode MODE = new PlayMode("random_recipes");

    /** They belong to the main world. One from a datapack, as on Folia, is a custom one. */
    private static final Set<World.Environment> OLD_WORLDS =
            EnumSet.of(World.Environment.NETHER, World.Environment.THE_END);

    private final PlayModes modes;
    private final WorldsConfig worlds;
    private final MinigameMode mode;

    /** @param name for players */
    RecipeMode(Logger logger, PlayModes modes, WorldsConfig worlds, String name) {
        this.modes = modes;
        this.worlds = worlds;
        this.mode = new MinigameMode(
                logger,
                modes,
                worlds,
                new MinigameMode.Kind(
                        MODE, name, worlds::hasRandomRecipes, world -> worlds.hasRandomRecipes(world.getName())));
    }

    MinigameMode worlds() {
        return this.mode;
    }

    /** For the worlds Core knows already. */
    void start() {
        this.worlds.getWorlds().keySet().stream()
                .filter(this.worlds::hasRandomRecipes)
                .forEach(this::keepGroup);
        this.mode.start();
    }

    /**
     * A world from before the mode has a group of its own. It brings the group along, as the items of the players are saved with its
     * name.
     */
    private void keepGroup(String world) {
        String group = this.worlds.getWorldGroupKey(world);
        if (group == null || !this.modes.ofGroup(group).isMain()) return;
        if (this.worlds.getWorldGroup(group).stream().allMatch(this.worlds::hasRandomRecipes)) {
            this.worlds.addMode(MODE.id(), group);
        }
    }

    /**
     * Only a world of its own: the main world, its nether and End and the ones with a landscape of a plugin belong to something else,
     * and everybody there would lose his items.
     */
    boolean canTake(String name) {
        if (this.worlds.hasRandomRecipes(name)) return true;
        World world = Bukkit.getWorld(name);
        if (world == null) {
            WorldsObject.Worlds known = this.worlds.getWorld(name);
            boolean isUsual =
                    known.getGenerator() == null || WorldTypes.NONE.id().equalsIgnoreCase(known.getGenerator());
            return isUsual && !OLD_WORLDS.contains(known.getEnvironment());
        }
        return world.getGenerator() == null
                && !OLD_WORLDS.contains(world.getEnvironment())
                && !world.equals(Bukkit.getWorlds().getFirst());
    }

    /** Folia makes its worlds itself, so they are not in the {@code worlds.json} yet. */
    boolean knows(String name) {
        return this.worlds.getWorld(name) != null || Bukkit.getWorld(name) != null;
    }

    /** Gives a world random recipes and brings it into the mode. On the global region. */
    void take(String world, long seed) {
        if (this.worlds.getWorld(world) == null) this.worlds.setWorld(world, World.Environment.NORMAL, null);
        this.worlds.setRandomRecipes(world, true, seed);
        keepGroup(world);
        this.mode.register(List.of(world));
    }
}
