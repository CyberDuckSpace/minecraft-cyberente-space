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
package de.datenente.cyberente.space.vehicles.ship;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import de.datenente.cyberente.space.features.Feature;
import de.datenente.cyberente.space.mars.MarsGenerator;
import de.datenente.cyberente.space.moon.station.LandingPads;
import de.datenente.cyberente.space.moon.terrain.MoonGenerator;
import de.datenente.cyberente.space.vehicles.ship.ShipDestinations.Destination;
import de.datenente.cyberente.space.vehicles.ship.ShipDestinations.Kind;
import de.datenente.cyberente.space.vehicles.ship.flight.ShipFlight;
import de.datenente.cyberente.space.vehicles.ship.flight.ShipFlight.Controls;
import de.datenente.cyberente.space.vehicles.ship.flight.ShipTrip;
import java.util.List;
import java.util.logging.Logger;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.generator.ChunkGenerator;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

class ShipTest {

    static final ShipModels MODELS = ShipModels.bundled(Logger.getLogger(ShipTest.class.getName()));

    static final Controls FORWARD = new Controls(true, false, false, false, false, false);
    static final Controls UP = new Controls(false, false, false, false, true, false);
    static final Controls DOWN = new Controls(false, false, false, false, false, true);
    static final Controls RIGHT = new Controls(false, false, false, true, false, false);

    static void steer(ShipFlight flight, Controls controls, int ticks) {
        for (int tick = 0; tick < ticks; tick++) flight.steer(controls, 0);
    }

    // region Flying by hand
    @Test
    void theUfoSpeedsUpToItsTopSpeedAndHoversWithoutKeys() {
        ShipFlight flight = new ShipFlight(0f, 1);
        steer(flight, FORWARD, 200);
        assertEquals(ShipFlight.MAX_SPEED, flight.speed(), 1e-9);
        assertEquals(ShipFlight.MAX_TILT, flight.tilt(), 1e-4);
        steer(flight, Controls.NONE, 200);
        assertEquals(0, flight.speed(), 1e-9);
        assertEquals(0, flight.climb(), 1e-9);
    }

    @Test
    void jumpClimbsAndSprintSinks() {
        ShipFlight flight = new ShipFlight(0f, 1);
        steer(flight, UP, 50);
        assertEquals(ShipFlight.MAX_CLIMB, flight.climb(), 1e-9);
        steer(flight, DOWN, 50);
        assertEquals(-ShipFlight.MAX_CLIMB, flight.climb(), 1e-9);
    }

    @Test
    void atTheCeilingTheUfoKeepsItsSpeedButClimbsNoFurther() {
        ShipFlight flight = new ShipFlight(0f, 1);
        steer(flight, new Controls(true, false, false, false, true, false), 50);
        double speed = flight.speed();
        flight.ceiling();
        assertEquals(0, flight.climb(), 1e-9);
        assertEquals(speed, flight.speed(), 1e-9);
        steer(flight, DOWN, 5);
        flight.ceiling();
        assertTrue(flight.climb() < 0, "sinking stays possible");
    }

    @Test
    void theUfoTurnsOnTheSpot() {
        ShipFlight flight = new ShipFlight(170f, 1);
        steer(flight, RIGHT, 5);
        assertEquals(0, flight.speed(), 1e-9);
        assertEquals(-170f, flight.yaw(), 1e-4, "the yaw wraps at 180");
    }

    @Test
    void bedrockPilotsTurnTowardsTheirView() {
        ShipFlight flight = new ShipFlight(0f, 1);
        flight.steerTowards(1f);
        assertEquals(0f, flight.yaw(), "inside the dead zone");
        flight.steerTowards(90f);
        assertEquals(ShipFlight.TURN, flight.yaw(), 1e-4);
    }

    @Test
    void theUndersideAlwaysTurnsAndFasterAtSpeed() {
        ShipFlight flight = new ShipFlight(0f, 1);
        assertEquals(ShipFlight.IDLE_SPIN, flight.spin(), 1e-4);
        steer(flight, FORWARD, 200);
        assertEquals(ShipFlight.IDLE_SPIN + ShipFlight.SPEED_SPIN, flight.spin(), 1e-4);
    }
    // endregion

    // region Trip
    @Test
    void theAscentSpeedsUpToItsLimit() {
        double climb = -0.3;
        for (int tick = 0; tick < 100; tick++) {
            double next = ShipTrip.ascent(climb);
            assertTrue(next > 0 && next >= climb, "tick " + tick);
            climb = next;
        }
        assertEquals(ShipTrip.MAX_ASCENT, climb, 1e-9);
    }

    @Test
    void theDescentIsFastHighUpAndSlowAtTheGround() {
        assertEquals(-ShipTrip.MAX_DESCENT, ShipTrip.descent(250), 1e-9);
        assertEquals(-ShipTrip.MIN_DESCENT, ShipTrip.descent(0.5), 1e-9);
        // It reaches the ground and never sinks further than it is high in the last blocks
        double gap = 250;
        int ticks = 0;
        while (gap > ShipTrip.LANDED_GAP) {
            double sink = -ShipTrip.descent(gap);
            assertTrue(sink <= Math.max(gap, ShipTrip.MIN_DESCENT), "gap " + gap);
            gap -= sink;
            ticks++;
        }
        assertTrue(ticks < 20 * 20, "landing takes " + ticks + " ticks");
    }

    @Test
    void sinkingByHandIsFastHighUpAndCaughtBeforeTheGround() {
        ShipFlight flight = new ShipFlight(0, 1);
        for (int tick = 0; tick < 60; tick++) flight.steer(DOWN, -ShipTrip.descent(200));
        assertEquals(-ShipTrip.MAX_DESCENT, flight.climb(), 1e-9);
        flight.steer(DOWN, -ShipTrip.descent(2));
        assertEquals(-ShipFlight.MAX_CLIMB, flight.climb(), 1e-9);
    }

    @Test
    void theUndersideSpinsUpDuringTheWarmUp() {
        assertEquals(ShipFlight.IDLE_SPIN, ShipTrip.warmupSpin(0), 1e-4);
        assertEquals(ShipTrip.TRIP_SPIN, ShipTrip.warmupSpin(ShipTrip.WARMUP_TICKS), 1e-4);
        assertEquals(ShipTrip.TRIP_SPIN, ShipTrip.warmupSpin(10 * ShipTrip.WARMUP_TICKS), 1e-4);
        assertEquals(3, ShipTrip.secondsLeft(1));
        assertEquals(0, ShipTrip.secondsLeft(ShipTrip.WARMUP_TICKS));
    }

    @Test
    void clientsTurnTheUndersideTheShortWay() {
        // Between two updates the underside turns by less than half a circle, else it would turn back
        assertTrue(ShipTrip.TRIP_SPIN * ShipModel.INTERPOLATION_TICKS < 180f);
    }
    // endregion

    // region Model
    @Test
    void theUndersideTurnsAroundTheCenter() {
        ShipModel.Part plate = MODELS.of(ShipKind.UFO).ring().getFirst();
        Quaternionf quarter = ShipModel.ring(0f, 0f, 90f);
        Vector3f corner = ShipModel.corner(plate, 0, quarter);
        // The middle of the turned plate is still on the axis
        Vector3f middle =
                quarter.transform(new Vector3f(plate.size()).mul(0.5f)).add(corner);
        assertEquals(0f, middle.x, 1e-4);
        assertEquals(0f, middle.z, 1e-4);
        assertEquals(plate.center().y, middle.y, 1e-4);
    }
    // endregion

    // region Landing
    @Test
    void aUfoLandsOnlyOnLevelGround() {
        assertTrue(ShipLanding.isLevel((x, z) -> 63, 0, 0, 64, 2));
        assertTrue(ShipLanding.isLevel((x, z) -> 63 + (x > 0 ? 1 : 0), 0, 0, 64, 2), "one step is fine");
        assertFalse(ShipLanding.isLevel((x, z) -> x == 2 && z == 2 ? 70 : 63, 0, 0, 64, 2), "a tree");
        assertFalse(ShipLanding.isLevel((x, z) -> 75, 0, 0, 64, 2), "a roof");
        assertFalse(ShipLanding.isLevel((x, z) -> 40, 0, 0, 64, 2), "a hole");
    }

    @Test
    void thePlaceItselfComesFirstThenTheOnesAroundIt() {
        List<Location> spots = ShipLanding.around(new Location(null, 10, 64, -20));
        assertEquals(new Location(null, 10.5, 64, -19.5), spots.getFirst());
        assertEquals(25, spots.size());
        assertEquals(25, spots.stream().distinct().count());
    }
    // endregion

    // region Destinations
    /** Moon and Mars are only offered while they are on; the world one is in never. */
    @Test
    void onlyOtherWorldsThatAreOnAreOffered() {
        World earth = world("world", null);
        World moon = world("moon", new MoonGenerator());
        World second = world("moon2", new MoonGenerator());
        World mars = world("mars", new MarsGenerator());
        boolean[] marsOn = {false};
        Location pad = new Location(moon, 75.5, 81, 0.5);
        ShipDestinations destinations = new ShipDestinations(
                List.of(
                        new Kind(
                                Feature.MOON,
                                world -> world.getGenerator() instanceof MoonGenerator,
                                () -> true,
                                world -> world == moon ? List.of(pad) : List.of()),
                        new Kind(Feature.MARS, LandingPads::isMars, () -> marsOn[0], world -> List.of())),
                world -> true);
        try (MockedStatic<Bukkit> bukkit = mockStatic(Bukkit.class)) {
            bukkit.when(Bukkit::getWorlds).thenReturn(List.of(earth, moon, second, mars));

            List<Destination> fromEarth = destinations.from(earth);
            assertEquals(
                    List.of(moon, second),
                    fromEarth.stream().map(Destination::world).toList());
            assertEquals(List.of(pad), fromEarth.getFirst().spots());
            assertTrue(fromEarth.getFirst().several(), "two moons need their names");

            marsOn[0] = true;
            List<Destination> fromMoon = destinations.from(moon);
            assertEquals(
                    List.of(earth, second, mars),
                    fromMoon.stream().map(Destination::world).toList());
            assertEquals("ufo.destination.earth", fromMoon.getFirst().nameKey());
            assertEquals("ufo.destination.mars", fromMoon.getLast().nameKey());

            // A server whose main world is a moon has no earth
            bukkit.when(Bukkit::getWorlds).thenReturn(List.of(moon));
            assertTrue(destinations.from(moon).isEmpty());
        }
    }

    static World world(String name, ChunkGenerator generator) {
        World world = mock(World.class);
        when(world.getName()).thenReturn(name);
        when(world.getGenerator()).thenReturn(generator);
        when(world.getSpawnLocation()).thenReturn(new Location(world, 0, 64, 0));
        return world;
    }
    // endregion
}
