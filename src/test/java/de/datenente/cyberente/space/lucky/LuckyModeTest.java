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
package de.datenente.cyberente.space.lucky;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import de.datenente.cyberente.configuration.WorldsConfig;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.modes.PlayMode;
import de.datenente.cyberente.modes.PlayModes;
import de.datenente.cyberente.space.modes.MinigameMode;
import de.datenente.cyberente.utils.worlds.WorldType;
import de.datenente.cyberente.utils.worlds.WorldTypes;
import java.nio.file.Path;
import java.util.List;
import java.util.logging.Logger;
import org.bukkit.World;
import org.bukkit.event.world.WorldLoadEvent;
import org.bukkit.generator.ChunkGenerator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class LuckyModeTest {

    @TempDir
    Path folder;

    private WorldsConfig worlds;
    private PlayModes modes;
    private MinigameMode mode;

    @BeforeEach
    void load() {
        Logger logger = Logger.getLogger(LuckyModeTest.class.getName());
        WorldTypes types = new WorldTypes();
        types.register(new WorldType(LuckyGenerator.TYPE, new LuckyGenerator(new LuckyLook(() -> false)), false));
        this.worlds = new WorldsConfig(logger, this.folder, types);
        this.modes = new PlayModes(logger, mock(Messages.class));
        this.modes.start(this.worlds);
        this.mode = LuckyMode.create(logger, this.modes, this.worlds, "Lucky Block");
    }

    private static World world(String name, ChunkGenerator generator) {
        World world = mock(World.class);
        when(world.getName()).thenReturn(name);
        when(world.getGenerator()).thenReturn(generator);
        return world;
    }

    @Test
    void withoutIslandsThereIsNoMode() {
        this.worlds.setWorld("moon", World.Environment.NORMAL, "MOON");
        this.mode.start();
        this.mode.onLoad(new WorldLoadEvent(world("moon", null)));
        assertEquals(List.of(PlayMode.MAIN), this.modes.all());
    }

    @Test
    void theWorldsOfCoreAreInTheModeBeforeTheyAreLoaded() {
        this.worlds.setWorld("lucky", World.Environment.NORMAL, LuckyGenerator.TYPE);
        this.mode.start();
        assertEquals(LuckyMode.MODE, this.modes.ofWorld("lucky"));
        assertEquals("Lucky Block", this.modes.name(LuckyMode.MODE));
        load();
        this.worlds.removeWorld("lucky");
        this.mode.start();
        assertEquals("Lucky Block", this.modes.name(LuckyMode.MODE), "the money is still there");
    }

    /** Also if an admin has put it into the group of Space: nobody may bring the loot there. */
    @Test
    void aNewWorldWithIslandsIsTakenIntoTheMode() {
        World lucky = world("lucky", new LuckyGenerator(new LuckyLook(() -> false)));
        this.worlds.addWorldGroup("space", "moon");
        this.worlds.addWorldGroup("space", "lucky");
        assertFalse(this.mode.isIn(lucky));
        this.mode.onLoad(new WorldLoadEvent(lucky));
        assertTrue(this.mode.isIn(lucky));
        assertEquals(List.of("moon"), this.worlds.getWorldGroup("space"));
    }

    @Test
    void theIslandsStayClosedIfTheGroupIsTaken() {
        World lucky = world("lucky", new LuckyGenerator(new LuckyLook(() -> false)));
        this.worlds.addMode("other", LuckyMode.MODE.id());
        this.modes.start(this.worlds);
        this.mode.onLoad(new WorldLoadEvent(lucky));
        assertFalse(this.mode.isIn(lucky));
    }
}
