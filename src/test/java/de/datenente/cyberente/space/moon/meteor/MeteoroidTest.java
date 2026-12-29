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
package de.datenente.cyberente.space.moon.meteor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

class MeteoroidTest {

    @Test
    void itFallsFromTheSkyStraightToTheImpact() {
        FallPath path = FallPath.random(new Random(1));
        assertEquals(path.start(), path.at(0));
        assertEquals(0, path.at(FallPath.TICKS).length(), 1e-6);
        assertEquals(0, path.at(FallPath.TICKS + 20).length(), 1e-6);
        assertEquals(FallPath.HEIGHT / 2, path.at(FallPath.TICKS / 2).y, 1e-3);
        double side = Math.hypot(path.start().x, path.start().z);
        assertTrue(side >= FallPath.MIN_SIDE - 1e-3 && side <= FallPath.MAX_SIDE + 1e-3, "side " + side);
    }

    @Test
    void theLaserHitsItHighAboveTheGround() {
        FallPath path = FallPath.random(new Random(2));
        assertTrue(MeteoroidFall.SHOT_TICK + MeteoroidFall.AIM_TICKS < FallPath.TICKS);
        assertTrue(path.at(MeteoroidFall.SHOT_TICK + MeteoroidFall.AIM_TICKS).y > 20);
    }

    @Test
    void aLightOneHurtsOnlyALittleAndOnlyNearby() {
        MeteorPower light = MeteorPower.LIGHT;
        assertEquals(4, light.damage(0), 1e-9);
        assertTrue(light.damage(3) < light.damage(1));
        assertEquals(0, light.damage(light.radius()), 1e-9);
        assertEquals(0, light.damage(50), 1e-9);
    }

    @Test
    void aHeavyOneHurtsMoreButAnimalsAreSpared() {
        MeteorPower heavy = MeteorPower.heavy(12, 8);
        assertEquals(12, heavy.damage(0), 1e-9);
        assertTrue(heavy.damage(7) > 0);
        assertTrue(heavy.size() > MeteorPower.LIGHT.size());
        for (double distance = 0; distance < 10; distance++) {
            assertTrue(heavy.damageToAnimals(distance) <= MeteorPower.LIGHT.damage(distance), "at " + distance);
        }
        assertEquals(0, heavy.harmless().damage(0), 1e-9);
    }

    @Test
    void moreMeteoroidsDoNotBringMoreOre() {
        assertEquals(1, MeteorWeather.CALM.craterOneIn());
        assertEquals(3, new MeteorWeather(3, MeteorPower.LIGHT).craterOneIn());
        assertEquals(1, new MeteorWeather(60, MeteorPower.LIGHT).craterOneIn());
    }

    @Test
    void aShowerIsNotWorseWithManyPlayers() {
        assertEquals(MeteorShowers.DURATION_TICKS / 14, MeteorShowers.period(14, 1));
        assertTrue(MeteorShowers.period(14, 2) < MeteorShowers.period(14, 1));
        assertTrue(MeteorShowers.period(200, MeteorShowers.MAX_TARGETS) >= 1);
    }

    @Test
    void theCraterIsDeepestInTheMiddleAndHasARim() {
        for (int radius = ImpactCrater.MIN_RADIUS;
                radius <= MeteorPower.heavy(12, 8).maxCrater();
                radius++) {
            List<ImpactCrater.Column> columns = ImpactCrater.columns(radius);
            int depth = ImpactCrater.depth(radius);
            boolean rim = false;
            for (ImpactCrater.Column column : columns) {
                double distance = Math.hypot(column.dx(), column.dz());
                assertTrue(distance <= radius + 1, column.toString());
                assertTrue(column.change() >= -depth && column.change() <= 1, column.toString());
                assertEquals(distance > radius, column.change() > 0, column.toString());
                if (column.dx() == 0 && column.dz() == 0) assertEquals(-depth, column.change());
                rim |= column.change() > 0;
            }
            assertTrue(rim, "radius " + radius);
            assertTrue(radius + 1 < ImpactSite.CLEARANCE, "the checked area covers the crater");
        }
    }
}
