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
package de.datenente.cyberente.space.moon.station;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import org.bukkit.block.BlockFace;
import org.junit.jupiter.api.Test;

class TurnTest {

    static final BlockPos PLACE = new BlockPos(5, 1, 2);

    @Test
    void thereAreEightAndEachIsDifferent() {
        assertEquals(8, Turn.ALL.size());
        Set<BlockPos> places = new HashSet<>();
        Turn.ALL.forEach(turn -> places.add(turn.place(PLACE)));
        assertEquals(8, places.size());
    }

    @Test
    void placesAndDirectionsTurnTogether() {
        for (Turn turn : Turn.ALL) {
            for (BlockFace face : new BlockFace[] {BlockFace.NORTH, BlockFace.EAST, BlockFace.SOUTH, BlockFace.WEST}) {
                BlockFace turned = turn.side(face);
                assertEquals(
                        new BlockPos(turned.getModX(), 0, turned.getModZ()),
                        turn.place(new BlockPos(face.getModX(), 0, face.getModZ())));
            }
        }
    }

    @Test
    void theBlocksLookTheRightWay() {
        Turn south = new Turn(BlockFace.SOUTH, BlockFace.WEST);
        assertEquals(new BlockPos(-2, 1, 5), south.place(PLACE));
        assertEquals("furnace[facing=south,lit=false]", south.block("furnace[facing=east,lit=false]"));
        assertEquals("spruce_log[axis=z]", south.block("spruce_log[axis=x]"));
        assertEquals("quartz_pillar[axis=y]", south.block("quartz_pillar[axis=y]"));
        assertEquals("lightning_rod[facing=up]", south.block("lightning_rod[facing=up]"));
        assertEquals("glass", south.block("glass"));
        Turn mirrored = new Turn(BlockFace.EAST, BlockFace.NORTH);
        assertEquals("chest[facing=north]", mirrored.block("chest[facing=south]"));
        assertEquals("spruce_log[axis=x]", mirrored.block("spruce_log[axis=x]"));
        assertEquals(
                Map.of(new BlockPos(15, 1, -2), "stone"),
                mirrored.blocks(Map.of(PLACE, "stone"), new BlockPos(10, 0, 0)));
    }

    @Test
    void theSidesHaveToFit() {
        assertThrows(IllegalArgumentException.class, () -> new Turn(BlockFace.EAST, BlockFace.WEST));
        assertThrows(IllegalArgumentException.class, () -> new Turn(BlockFace.UP, BlockFace.WEST));
    }
}
