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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;
import org.bukkit.Location;
import org.junit.jupiter.api.Test;

class IslandGoalTest {

    @Test
    void everyTargetIsAboutAsFar() {
        for (long seed = 0; seed < 200; seed++) {
            Island target = new IslandPlan(seed).target(new Random(seed));
            assertEquals(100, Math.hypot(target.top().x(), target.top().z()), 16, "seed " + seed);
        }
    }

    @Test
    void onlyOnTheIslandCounts() {
        Island island = new IslandPlan(1).target(new Random(1));
        double x = island.top().x() + 0.5;
        double y = island.top().y() + 1;
        double z = island.top().z() + 0.5;
        assertTrue(IslandGoal.isOn(island, new Location(null, x, y, z)));
        assertTrue(IslandGoal.isOn(island, new Location(null, x + island.radius(), y, z)));
        assertTrue(IslandGoal.isOn(island, new Location(null, x, y + 7, z)), "on its tree");
        assertFalse(IslandGoal.isOn(island, new Location(null, x + island.radius() + 2, y, z)));
        assertFalse(IslandGoal.isOn(island, new Location(null, x, y + 20, z)));
        assertFalse(IslandGoal.isOn(island, new Location(null, x, y - 4, z)));
    }
}
