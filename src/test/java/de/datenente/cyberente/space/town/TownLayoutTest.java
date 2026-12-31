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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.datenente.cyberente.space.moon.station.BlockPos;
import de.datenente.cyberente.space.town.TownLayout.Kind;
import de.datenente.cyberente.space.town.TownLayout.Movement;
import de.datenente.cyberente.space.town.TownLayout.Spot;
import de.datenente.cyberente.space.town.TownLayout.Way;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class TownLayoutTest {

    private static final Spot DOOR = new Spot("door_1", Kind.DOOR, new BlockPos(0, 1, 0), 0);
    private static final Spot HOME = new Spot("home_1", Kind.HOME, new BlockPos(0, 1, -3), 0);
    private static final Way WAY = new Way("door_1", "home_1", Movement.DOOR);

    @Test
    void waysLeadInBothDirections() {
        TownLayout layout = new TownLayout(10, List.of(DOOR, HOME), List.of(WAY));
        assertEquals(List.of(WAY), layout.waysFrom("home_1"));
        assertEquals(Optional.of("door_1"), WAY.other("home_1"));
        assertEquals(Optional.of("home_1"), WAY.other("door_1"));
        assertTrue(WAY.other("home_2").isEmpty());
        assertEquals(List.of(HOME), layout.spots(Kind.HOME));
    }

    @Test
    void namesAreUniqueAndWaysHaveTwoEnds() {
        assertThrows(IllegalArgumentException.class, () -> new TownLayout(10, List.of(DOOR, DOOR), List.of()));
        assertThrows(IllegalArgumentException.class, () -> new TownLayout(10, List.of(DOOR), List.of(WAY)));
    }
}
