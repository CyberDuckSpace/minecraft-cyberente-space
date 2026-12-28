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
package de.datenente.cyberente.space.lobby;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.datenente.cyberente.space.moon.station.BlockPos;
import java.util.Map;
import org.junit.jupiter.api.Test;

class LobbyFramesTest {

    private static final Map<BlockPos, String> FRAMES = LobbyFrames.blocks();

    @Test
    void everyDockHadOneFrameOfThirteenBlocks() {
        assertEquals(LobbyBlueprint.DOCKS.size() * 13, FRAMES.size());
        // The one in the north
        assertEquals("quartz_pillar[axis=y]", FRAMES.get(new BlockPos(-2, 1, -42)));
        assertEquals("quartz_pillar[axis=y]", FRAMES.get(new BlockPos(2, 4, -42)));
        assertEquals("white_concrete", FRAMES.get(new BlockPos(2, 5, -42)));
        assertEquals("sea_lantern", FRAMES.get(new BlockPos(0, 5, -42)));
        assertNull(FRAMES.get(new BlockPos(0, 4, -42)));
        assertTrue(FRAMES.containsKey(new BlockPos(-42, 5, 1)));
    }

    /** The lobby of today has other blocks nowhere there, so nothing of it can go. */
    @Test
    void theBlueprintLeavesTheirPlacesFree() {
        Map<BlockPos, String> lobby = LobbyBlueprint.create();
        FRAMES.keySet().forEach(pos -> assertNull(lobby.get(pos), pos.toString()));
    }
}
