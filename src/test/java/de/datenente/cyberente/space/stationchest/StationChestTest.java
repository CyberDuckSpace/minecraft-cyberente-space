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
package de.datenente.cyberente.space.stationchest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.datenente.cyberente.space.stationchest.StationChest.Page;
import java.util.Map;
import java.util.Set;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.type.Chest;
import org.junit.jupiter.api.Test;

class StationChestTest {

    private static int slots(StationChest chest) {
        return chest.pages().values().stream().mapToInt(Page::slots).sum();
    }

    @Test
    void aNewOneHasAllItsRoom() {
        StationChest chest = StationChest.of(Map.of());
        assertEquals(324, slots(chest));
        assertEquals(6, chest.pages().size());
    }

    @Test
    void oneFromBeforeGetsTheRest() {
        StationChest chest = StationChest.of(Map.of(1, new Page(20, 27), 2, new Page(3, 54)));
        assertEquals(324, slots(chest));
        assertEquals(new Page(20, 54), chest.pages().get(1));
        assertEquals(new Page(3, 54), chest.pages().get(2));
    }

    @Test
    void whoHasMorePagesKeepsThem() {
        StationChest chest = StationChest.of(Map.of(8, new Page(1, 54)));
        assertEquals(Set.of(1, 2, 3, 4, 5, 6, 8), chest.pages().keySet());
        assertTrue(StationChest.isFree(6));
        assertFalse(StationChest.isFree(7));
        assertFalse(StationChest.isFree(0));
    }

    /** As the game puts two chests together. */
    @Test
    void theTextStandsInTheMiddleOfALargeChest() {
        assertEquals(BlockFace.SELF, ChestLabels.otherHalf(Chest.Type.SINGLE, BlockFace.NORTH));
        assertEquals(BlockFace.EAST, ChestLabels.otherHalf(Chest.Type.LEFT, BlockFace.NORTH));
        assertEquals(BlockFace.WEST, ChestLabels.otherHalf(Chest.Type.RIGHT, BlockFace.NORTH));
        assertEquals(BlockFace.NORTH, ChestLabels.otherHalf(Chest.Type.LEFT, BlockFace.WEST));
        assertEquals(BlockFace.NORTH, ChestLabels.otherHalf(Chest.Type.RIGHT, BlockFace.EAST));
    }
}
