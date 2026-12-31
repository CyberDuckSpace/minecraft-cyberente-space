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
package de.datenente.cyberente.space.bases;

import static org.junit.jupiter.api.Assertions.assertTrue;

import de.datenente.cyberente.space.missions.Planet;
import de.datenente.cyberente.space.moon.station.AirBlocks;
import de.datenente.cyberente.space.moon.station.BlockPos;
import de.datenente.cyberente.space.moon.station.Turn;
import java.util.List;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class BasePadsTest {

    @ParameterizedTest
    @EnumSource(BaseLayout.class)
    void everySideBaseHasRoomForAPad(BaseLayout layout) {
        for (Planet planet : List.of(Planet.MOON, Planet.MARS)) {
            for (Turn turn : Turn.ALL) {
                for (boolean hasLandingPad : new boolean[] {true, false}) {
                    hasRoom(BasePlan.of(planet, layout, turn, hasLandingPad));
                }
            }
        }
    }

    private static void hasRoom(BasePlan plan) {
        List<BlockPos> floors = BasePads.floors(plan);

        assertTrue(floors.size() > 1, "no other place if players have changed the first one");
        for (BlockPos floor : floors) {
            String block = plan.blocks().get(floor);
            assertTrue(!block.equals(BaseLayout.DUCT) && !isBelowGenerator(plan, floor), "the base loses its air");
            assertTrue(hasRoof(plan, floor), "outside at " + floor);
        }
    }

    private static boolean isBelowGenerator(BasePlan plan, BlockPos floor) {
        return plan.blocks().entrySet().stream()
                .filter(block -> block.getValue().startsWith(BaseLayout.GENERATOR))
                .anyMatch(block -> AirBlocks.base(block.getKey()).contains(floor));
    }

    private static boolean hasRoof(BasePlan plan, BlockPos floor) {
        for (int y = 3; y <= 12; y++) if (plan.solid().containsKey(floor.up(y))) return true;
        return false;
    }
}
