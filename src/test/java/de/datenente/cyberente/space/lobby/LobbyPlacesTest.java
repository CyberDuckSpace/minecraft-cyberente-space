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

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.junit.jupiter.api.Test;

class LobbyPlacesTest {

    @Test
    void nobodyStandsInWhatPlayersHaveBuilt() {
        assertTrue(LobbyPlaces.isFree(feet(true, true, true)));
        assertFalse(LobbyPlaces.isFree(feet(false, true, true)));
        assertFalse(LobbyPlaces.isFree(feet(true, false, true)));
        assertFalse(LobbyPlaces.isFree(feet(true, true, false)));
    }

    private static Block feet(boolean feetEmpty, boolean headEmpty, boolean floor) {
        Block feet = mock();
        Block head = mock();
        Block below = mock();
        when(feet.isEmpty()).thenReturn(feetEmpty);
        when(head.isEmpty()).thenReturn(headEmpty);
        when(below.isSolid()).thenReturn(floor);
        when(feet.getRelative(BlockFace.UP)).thenReturn(head);
        when(feet.getRelative(BlockFace.DOWN)).thenReturn(below);
        return feet;
    }
}
