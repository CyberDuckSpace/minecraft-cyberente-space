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
package de.datenente.cyberente.space.town;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.bukkit.Material;
import org.junit.jupiter.api.Test;

class TownNatureTest {

    /** Badlands in the east, a warm sea in the west and plains between them. */
    private final TownNature nature =
            new TownNature((x, z) -> x >= 100 ? "wooded_badlands" : x < -100 ? "warm_ocean" : "plains");

    @Test
    void terracottaIsGroundOnlyInBadlands() {
        for (Material type : new Material[] {Material.TERRACOTTA, Material.ORANGE_TERRACOTTA}) {
            assertTrue(this.nature.has(150, 0, type));
            assertTrue(this.nature.has(96, 0, type), "the edge is not sharp");
            assertFalse(this.nature.has(0, 0, type));
        }
        assertFalse(this.nature.has(150, 0, Material.ORANGE_GLAZED_TERRACOTTA));
    }

    @Test
    void coralsGrowOnlyInTheSea() {
        assertTrue(this.nature.has(-150, 0, Material.TUBE_CORAL_WALL_FAN));
        assertFalse(this.nature.has(0, 0, Material.TUBE_CORAL_WALL_FAN));
    }

    @Test
    void whatPlayersBuildIsForeignEverywhere() {
        for (int x : new int[] {-150, 0, 150}) {
            assertFalse(this.nature.has(x, 0, Material.OAK_PLANKS));
            assertFalse(this.nature.has(x, 0, Material.COBBLESTONE));
            assertTrue(this.nature.has(x, 0, Material.GRASS_BLOCK));
        }
    }
}
