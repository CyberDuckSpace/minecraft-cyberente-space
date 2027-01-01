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
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

import de.datenente.cyberente.configuration.WorldsConfig;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.modes.PlayMode;
import de.datenente.cyberente.modes.PlayModes;
import de.datenente.cyberente.utils.worlds.WorldTypes;
import java.nio.file.Path;
import java.util.List;
import java.util.logging.Logger;
import org.bukkit.World;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class RecipeModeTest {

    private static final Logger LOGGER = Logger.getLogger(RecipeModeTest.class.getName());

    @TempDir
    Path folder;

    private WorldsConfig worlds;
    private PlayModes modes;
    private RecipeMode mode;

    @BeforeEach
    void load() {
        this.worlds = new WorldsConfig(LOGGER, this.folder, WorldTypes.bundled());
        this.modes = new PlayModes(LOGGER, mock(Messages.class));
        this.modes.start(this.worlds);
        this.mode = new RecipeMode(LOGGER, this.modes, this.worlds, "Zufallsrezepte");
    }

    private void add(String world) {
        this.worlds.setWorld(world, World.Environment.NORMAL, null);
        this.worlds.setRandomRecipes(world, true, null);
    }

    @Test
    void withoutSuchAWorldThereIsNoMode() {
        this.worlds.setWorld("moon", World.Environment.NORMAL, "MOON");
        this.mode.start();
        assertEquals(List.of(PlayMode.MAIN), this.modes.all());
    }

    @Test
    void aWorldWithoutAGroupIsTakenIntoTheMode() {
        add("chaos");
        this.mode.start();
        assertEquals(RecipeMode.MODE, this.modes.ofWorld("chaos"));
        assertEquals("Zufallsrezepte", this.modes.name(RecipeMode.MODE));
    }

    /** The items of its players are saved with the name of the group. */
    @Test
    void aWorldFromBeforeKeepsItsGroup() {
        add("chaos");
        this.worlds.addWorldGroup("chaos_items", "chaos");
        this.mode.start();
        assertEquals("chaos_items", this.worlds.getWorldGroupKey("chaos"));
        assertEquals(RecipeMode.MODE, this.modes.ofWorld("chaos"));
    }

    @Test
    void aGroupWithOtherWorldsStaysWithSpace() {
        add("chaos");
        this.worlds.setWorld("moon", World.Environment.NORMAL, "MOON");
        this.worlds.addWorldGroup("space", "moon");
        this.worlds.addWorldGroup("space", "chaos");
        this.mode.start();
        assertEquals(List.of("moon"), this.worlds.getWorldGroup("space"));
        assertEquals(RecipeMode.MODE, this.modes.ofWorld("chaos"));
        assertTrue(this.modes.ofWorld("moon").isMain());
        assertFalse(this.mode.worlds().isIn("moon"));
    }
}
