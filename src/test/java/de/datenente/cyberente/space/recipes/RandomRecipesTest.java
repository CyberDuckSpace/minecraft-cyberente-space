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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import de.datenente.cyberente.configuration.WorldsConfig;
import de.datenente.cyberente.utils.worlds.WorldTypes;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Set;
import java.util.logging.Logger;
import org.bukkit.World;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class RandomRecipesTest {

    private static final Logger LOGGER = Logger.getLogger(RandomRecipesTest.class.getName());

    private static final Instant WEDNESDAY = Instant.parse("2026-09-30T12:00:00Z");
    private static final int DAY_SECONDS = 24 * 60 * 60;

    @TempDir
    Path folder;

    private WorldsConfig worlds;
    private boolean enabled = true;

    @BeforeEach
    void load() {
        this.worlds = new WorldsConfig(LOGGER, this.folder, WorldTypes.bundled());
        for (String world : Set.of("alone", "other", "mixed", "moon")) {
            this.worlds.setWorld(world, World.Environment.NORMAL, null);
        }
        this.worlds.setRandomRecipes("alone", true, 5L);
        this.worlds.setRandomRecipes("other", true, 6L);
        this.worlds.setRandomRecipes("mixed", true, null);
    }

    private RandomRecipes recipes(Instant now) {
        RecipeCalendar calendar = new RecipeCalendar(Clock.fixed(now, ZoneOffset.UTC));
        return new RandomRecipes(LOGGER, this.worlds, world -> !world.equals("mixed"), calendar, () -> this.enabled);
    }

    private static World world(String name) {
        World world = mock(World.class);
        when(world.getName()).thenReturn(name);
        when(world.getSeed()).thenReturn(77L);
        return world;
    }

    @Test
    void onlyWorldsThatKeepTheirItemsAreRandom() {
        RandomRecipes recipes = recipes(WEDNESDAY);
        assertTrue(recipes.isRandom("alone"));
        assertFalse(recipes.isRandom("mixed"));
        assertFalse(recipes.isRandom("moon"));
        this.enabled = false;
        assertFalse(recipes.isRandom("alone"));
        assertTrue(recipes.mapping(world("alone")).isEmpty());
    }

    private long seed(String world, Instant now) {
        return recipes(now).mapping(world(world)).orElseThrow().seed();
    }

    /** Nothing is saved: after a restart the week alone tells which recipes there are. */
    @Test
    void theRecipesFollowFromTheWorldAndTheWeek() {
        long now = seed("alone", WEDNESDAY);
        assertEquals(now, seed("alone", WEDNESDAY.plusSeconds(DAY_SECONDS)));
        assertNotEquals(now, seed("alone", WEDNESDAY.plusSeconds(7 * DAY_SECONDS)));
        assertNotEquals(now, seed("other", WEDNESDAY));
        assertEquals(5L, this.worlds.getWorld("alone").getRecipeSeed(), "the seed of the admin stays");
        this.worlds.setRandomRecipes("alone", true, null);
        assertNotEquals(now, seed("alone", WEDNESDAY), "the seed of the world");
    }
}
