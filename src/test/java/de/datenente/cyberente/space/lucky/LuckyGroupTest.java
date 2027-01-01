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

import de.datenente.cyberente.configuration.WorldsConfig;
import de.datenente.cyberente.utils.worlds.WorldTypes;
import java.nio.file.Path;
import java.util.logging.Logger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class LuckyGroupTest {

    private static final String WORLD = "lucky";

    @TempDir
    Path folder;

    WorldsConfig worlds;
    LuckyGroup group;

    @BeforeEach
    void load() {
        Logger logger = Logger.getLogger(LuckyGroupTest.class.getName());
        this.worlds = new WorldsConfig(logger, this.folder, new WorldTypes());
        this.group = new LuckyGroup(logger, this.worlds, name -> name.startsWith(WORLD));
    }

    @Test
    void aWorldGetsAGroupOfItsOwnOnce() {
        assertFalse(this.group.isSeparate(WORLD));
        this.group.ensure(WORLD);
        this.group.ensure(WORLD);
        assertEquals(WORLD, this.worlds.getWorldGroupKey(WORLD));
        assertEquals(1, this.worlds.getWorldGroup(WORLD).size());
        assertTrue(this.group.isSeparate(WORLD));
    }

    @Test
    void anotherGroupWithThisNameIsLeftAlone() {
        this.worlds.addWorldGroup(WORLD, "moon");
        this.group.ensure(WORLD);
        assertEquals("lucky_islands", this.worlds.getWorldGroupKey(WORLD));
        assertTrue(this.group.isSeparate(WORLD));
    }

    @Test
    void aSharedGroupOrTheOneOfAllOtherWorldsIsNotSeparate() {
        this.worlds.addWorldGroup("space", "moon");
        this.worlds.addWorldGroup("space", WORLD);
        this.group.ensure(WORLD);
        assertEquals("space", this.worlds.getWorldGroupKey(WORLD), "the admin decides");
        assertFalse(this.group.isSeparate(WORLD));

        this.worlds.addWorldGroup("default", "lucky2");
        assertFalse(this.group.isSeparate("lucky2"));
    }

    @Test
    void severalWorldsWithIslandsCanShareOne() {
        this.worlds.addWorldGroup("fun", WORLD);
        this.worlds.addWorldGroup("fun", "lucky2");
        assertTrue(this.group.isSeparate(WORLD));
    }
}
