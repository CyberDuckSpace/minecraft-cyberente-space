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
package de.datenente.cyberente.space.planets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

import de.datenente.cyberente.space.moon.station.BlockPos;
import de.datenente.cyberente.space.moon.station.StationPads;
import java.util.List;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;

class PlanetPadTest {

    @TestFactory
    List<DynamicTest> everyStationHasRoomForAPad() {
        return PlanetPlan.all(mock()).stream()
                .map(plan -> DynamicTest.dynamicTest(plan.planet().id(), () -> hasRoom(plan.base())))
                .toList();
    }

    private static void hasRoom(PlanetBase base) {
        List<BlockPos> floors = StationPads.onPlanet(base);

        assertTrue(floors.size() > 1, "no other place if players have changed the first one");
        BlockPos shop = base.shop().feet();
        BlockPos best = floors.getFirst();
        assertEquals(shop.y() - 1, best.y());
        double away = Math.hypot(best.x() - shop.x(), best.z() - shop.z());
        assertTrue(away >= 2 && away <= 4, "Nova is " + away + " blocks away");
    }
}
