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
package de.datenente.cyberente.space.mining;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;
import org.bukkit.block.BlockFace;
import org.bukkit.util.BlockVector;
import org.junit.jupiter.api.Test;

class MiningAreaTest {

    private static final List<BlockFace> SIDES =
            List.of(BlockFace.NORTH, BlockFace.EAST, BlockFace.SOUTH, BlockFace.WEST, BlockFace.UP, BlockFace.DOWN);

    @Test
    void itLiesInThePlaneOfTheSide() {
        for (BlockFace side : SIDES) {
            List<BlockVector> steps = MiningArea.around(side, 9);
            assertEquals(8, Set.copyOf(steps).size(), side + "");
            for (BlockVector step : steps) {
                assertEquals(0, step.dot(side.getDirection()), 1e-9, side + ": " + step);
                assertTrue(step.lengthSquared() == 1 || step.lengthSquared() == 2, "too far: " + step);
            }
        }
    }

    @Test
    void theFirstLevelIsACross() {
        for (BlockFace side : SIDES) {
            List<BlockVector> steps = MiningArea.around(side, 5);
            assertEquals(4, Set.copyOf(steps).size());
            assertTrue(steps.stream().allMatch(step -> step.lengthSquared() == 1));
            assertFalse(MiningArea.around(side, 8).size() > 4);
        }
    }

    @Test
    void usuallyItIsOneBlock() {
        assertEquals(List.of(), MiningArea.around(BlockFace.UP, 1));
        assertEquals(List.of(), MiningArea.around(BlockFace.SELF, 9));
    }
}
