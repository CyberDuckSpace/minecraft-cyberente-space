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
package de.datenente.cyberente.space.vehicles.car;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.datenente.cyberente.space.vehicles.model.CarModel;
import de.datenente.cyberente.space.vehicles.model.CarModelsTest;
import org.junit.jupiter.api.Test;

class BoatFloatTest {

    @Test
    void aBoatComesToRestAtItsDraft() {
        for (double start : new double[] {60, 63.5, 66}) {
            double hull = start;
            for (int tick = 0; tick < 100; tick++) hull += BoatFloat.rise(63.9, hull);
            assertEquals(63.9 - BoatFloat.DRAFT, hull, 1e-3);
        }
    }

    @Test
    void itNeverJumpsOutOfTheWater() {
        assertTrue(BoatFloat.rise(100, 0) <= BoatFloat.MAX_RISE);
        assertTrue(BoatFloat.rise(0, 100) >= -BoatFloat.MAX_SINK);
    }

    /** Water is drawn everywhere, also inside a hull: the floor of the boat has to hide it. */
    @Test
    void theHullOfABoatIsHigherThanTheWater() {
        for (String id : CarModelsTest.MODELS.ids()) {
            CarModel model = CarModelsTest.MODELS.orDefault(id);
            if (!model.isBoat()) continue;
            CarModel.Part hull = model.parts().getFirst();
            assertTrue(hull.center().y + hull.size().y / 2 > BoatFloat.DRAFT + 0.1, id);
            assertTrue(hull.center().y - hull.size().y / 2 < BoatFloat.DRAFT, id);
        }
    }
}
