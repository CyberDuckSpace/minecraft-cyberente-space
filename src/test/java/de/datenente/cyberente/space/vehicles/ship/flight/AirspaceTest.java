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
package de.datenente.cyberente.space.vehicles.ship.flight;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.datenente.cyberente.space.moon.station.Runway;
import de.datenente.cyberente.space.vehicles.car.CarBody;
import de.datenente.cyberente.space.vehicles.ship.flight.Airspace.Ground;
import de.datenente.cyberente.space.vehicles.ship.flight.Airspace.Way;
import java.util.HashSet;
import java.util.Random;
import java.util.Set;
import org.bukkit.Location;
import org.bukkit.util.Vector;
import org.junit.jupiter.api.Test;

/** Where planes may fly, and how they find a runway. */
class AirspaceTest {

    private static final double BORDER = 200;

    /** A small world whose chunks come late. */
    private static final class SlowWorld implements Ground {

        private final Set<Long> loaded = new HashSet<>();

        private static long chunk(double x, double z) {
            return (Math.floorDiv((long) Math.floor(x), 16L) << 32)
                    ^ (Math.floorDiv((long) Math.floor(z), 16L) & 0xFFFFFFFFL);
        }

        private void load(double x, double z) {
            this.loaded.add(chunk(x, z));
        }

        @Override
        public boolean isInsideBorder(double x, double z) {
            return Math.max(Math.abs(x), Math.abs(z)) < BORDER;
        }

        @Override
        public boolean isLoaded(double x, double z) {
            return this.loaded.contains(chunk(x, z));
        }
    }

    @Test
    void aPlaneNeverLeavesTheBorderAndNeverGetsAheadOfTheChunks() {
        Random random = new Random(29122026);
        for (int run = 0; run < 1000; run++) {
            SlowWorld world = new SlowWorld();
            Vector place = new Vector(random.nextDouble(-190, 190), 0, random.nextDouble(-190, 190));
            world.load(place.getX(), place.getZ());
            double yaw = random.nextDouble(360);
            double speed = random.nextDouble(0.1, 1.8);
            for (int tick = 0; tick < 400; tick++) {
                yaw += random.nextDouble(-4, 4);
                if (random.nextInt(3) == 0) {
                    world.load(place.getX() + random.nextInt(-40, 40), place.getZ() + random.nextInt(-40, 40));
                }
                Vector velocity = CarBody.offset((float) yaw, 0f, 1f).multiply(speed);
                if (Airspace.ahead(world, place.getX(), place.getZ(), velocity) == Way.FREE) place.add(velocity);
                assertTrue(world.isInsideBorder(place.getX(), place.getZ()), "outside at " + place);
                assertTrue(world.isLoaded(place.getX(), place.getZ()), "not loaded at " + place);
            }
        }
    }

    @Test
    void itStopsBeforeItsNoseIsOutsideAndTurnsBack() {
        SlowWorld world = new SlowWorld();
        for (int x = 0; x < 260; x += 8) world.load(x, 0);
        assertEquals(Way.BORDER, Airspace.ahead(world, 197, 0, new Vector(0.1, 0, 0)));
        assertEquals(Way.FREE, Airspace.ahead(world, 197, 0, new Vector(-1, 0, 0)));
        assertEquals(Way.FREE, Airspace.ahead(world, 197, 0, new Vector(0, 1, 0)), "up and down is free");
        assertEquals(Way.FREE, Airspace.ahead(world, 230, 0, new Vector(-1, 0, 0)), "the border has moved");
        assertEquals(Way.NOT_LOADED, Airspace.ahead(world, 100, 0, new Vector(0, 0, -1)));
    }

    // region Runway
    @Test
    void theArrowPointsToTheNearerEndOfTheRunway() {
        Runway runway = new Runway(new Location(null, 0, 64, 100), new Location(null, 0, 64, 160), 9);
        // A yaw of 0 looks to +z, 90 to -x
        assertEquals(new RunwayView('\u2191', 100), RunwayView.of(new Location(null, 0, 90, 0, 0f, 0f), runway));
        assertEquals(new RunwayView('\u2193', 100), RunwayView.of(new Location(null, 0, 90, 0, 180f, 0f), runway));
        assertEquals(new RunwayView('\u2192', 100), RunwayView.of(new Location(null, 0, 90, 0, -90f, 0f), runway));
        assertEquals(new RunwayView('\u2190', 100), RunwayView.of(new Location(null, 0, 90, 0, 90f, 0f), runway));
        assertEquals(new RunwayView('\u2193', 40), RunwayView.of(new Location(null, 0, 90, 200, 0f, 0f), runway));
        assertTrue(new RunwayView('\u2191', 300).isVisible());
        assertTrue(!new RunwayView('\u2191', 301).isVisible());
    }
    // endregion
}
