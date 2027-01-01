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

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.datenente.cyberente.space.moon.station.BlockPos;
import org.junit.jupiter.api.Test;

class StartIslandTest {

    @Test
    void playersArriveOnTheGroundWithRoom() {
        assertTrue(StartIsland.isPart(new BlockPos(0, 100, 0)));
        for (int y = 101; y <= 104; y++) {
            assertFalse(StartIsland.isPart(new BlockPos(0, y, 0)));
            assertTrue(StartIsland.isReserved(new BlockPos(0, y, 0)));
        }
        assertFalse(StartIsland.isReserved(new BlockPos(0, 105, 0)));
    }

    @Test
    void theLuckyBlocksStandOnItAndBesideTheLanding() {
        for (BlockPos spot : StartIsland.SPOTS) {
            assertTrue(StartIsland.isPart(spot.up(-1)), spot.toString());
            assertFalse(StartIsland.isPart(spot), "could not be opened: " + spot);
            assertTrue(StartIsland.isReserved(spot));
        }
    }

    @Test
    void playersBuildFromItsEdge() {
        BlockPos beside = new BlockPos(StartIsland.RADIUS + 1, 100, 0);
        assertFalse(StartIsland.isPart(beside));
        assertFalse(StartIsland.isReserved(beside));
        assertTrue(StartIsland.BLOCKS.keySet().stream().allMatch(pos -> StartIsland.isNear(pos.x(), pos.z())));
        assertTrue(StartIsland.BLOCKS.keySet().stream().allMatch(pos -> pos.y() > LuckyVisits.FALL_Y));
    }
}
