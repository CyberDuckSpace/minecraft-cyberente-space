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
package de.datenente.cyberente.space.ores;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.IntSummaryStatistics;
import java.util.Random;
import java.util.Set;
import java.util.stream.IntStream;
import org.bukkit.Material;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.MultipleFacing;
import org.junit.jupiter.api.Test;

class PlanetOreTest {

    private static MultipleFacing mushroom(Material material, Set<BlockFace> bark) {
        MultipleFacing block = mock(MultipleFacing.class);
        when(block.getMaterial()).thenReturn(material);
        when(block.getFaces()).thenReturn(bark);
        return block;
    }

    @Test
    void onlyOneStateOfAMushroomIsOre() {
        for (PlanetOre ore : PlanetOre.values()) {
            assertTrue(ore.isOre(mushroom(ore.material(), ore.bark())));
            assertFalse(ore.isOre(mushroom(ore.material(), Set.of(BlockFace.UP, BlockFace.DOWN))));
        }
        assertFalse(PlanetOre.MARS_ORE.isOre(mushroom(Material.MUSHROOM_STEM, Set.of())));
    }

    /** They are in the worlds, on the items and in the resource pack. */
    @Test
    void theNamesStay() {
        assertEquals("cyberente:moon_crystal", OreItem.keyOf(PlanetOre.MOON_CRYSTAL));
        assertEquals("cyberente:mars_ore", OreItem.keyOf(PlanetOre.MARS_ORE));
        assertEquals("cyberente:glow_resin", OreItem.keyOf(PlanetOre.GLOW_RESIN));
        assertEquals(Material.MUSHROOM_STEM, PlanetOre.MOON_CRYSTAL.material());
        assertEquals(Material.RED_MUSHROOM_BLOCK, PlanetOre.MARS_ORE.material());
        assertEquals(Material.BROWN_MUSHROOM_BLOCK, PlanetOre.GLOW_RESIN.material());
    }

    /** The suit bench is the same block without any bark. */
    @Test
    void resinIsNoBench() {
        assertFalse(PlanetOre.GLOW_RESIN.isOre(mushroom(Material.BROWN_MUSHROOM_BLOCK, Set.of())));
    }

    /** Iron ore in deepslate (hardness 4.5) with an iron pickaxe takes 1.15 s in the game. */
    @Test
    void progressIsLikeInTheGame() {
        double ticks = Math.ceil(1 / DigSpeed.of(6, 4.5, true));
        assertEquals(23, ticks);
        assertEquals(450, Math.ceil(1 / DigSpeed.of(1, 4.5, false)));
    }

    /** At least one, and with luck 3 up to four, 2.2 on average like diamonds. */
    @Test
    void luckFindsMore() {
        Random random = new Random(7);
        assertTrue(IntStream.range(0, 100).allMatch(roll -> OreListener.amount(0, random) == 1));
        IntSummaryStatistics found = IntStream.range(0, 20_000)
                .map(roll -> OreListener.amount(3, random))
                .summaryStatistics();
        assertEquals(1, found.getMin());
        assertEquals(4, found.getMax());
        assertEquals(2.2, found.getAverage(), 0.05);
    }
}
