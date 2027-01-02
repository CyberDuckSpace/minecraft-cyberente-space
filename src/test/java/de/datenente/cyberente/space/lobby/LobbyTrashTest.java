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

import de.datenente.cyberente.space.moon.station.BlockPos;
import org.junit.jupiter.api.Test;

class LobbyTrashTest {

    private static final BlockPos PLACE = LobbyTrash.place();

    @Test
    void itStandsInTheHub() {
        int fromMiddle = PLACE.x() * PLACE.x() + PLACE.z() * PLACE.z();
        assertTrue(fromMiddle < LobbyBlueprint.HUB_RADIUS * LobbyBlueprint.HUB_RADIUS, PLACE.toString());
    }

    /** Whatever else is built onto a lobby would not come if a block there was another one. */
    @Test
    void itIsInTheWayOfNothingElse() {
        assertFalse(GamesCornerBlueprint.create().containsKey(PLACE));
        assertFalse(RaceCornerBlueprint.create().containsKey(PLACE));
        assertFalse(BayBlueprint.create().containsKey(PLACE));
        assertFalse(PLACE.up(-1).equals(LobbyPad.floor()));
    }
}
