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
package de.datenente.cyberente.space.vehicles;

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
import de.datenente.cyberente.space.vehicles.UfoDestinations.Destination;
import de.datenente.cyberente.space.vehicles.UfoDestinations.Kind;
import de.datenente.cyberente.space.vehicles.UfoFlight.Controls;
import java.util.List;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Cow;
import org.bukkit.entity.Player;
import org.bukkit.generator.ChunkGenerator;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

class UfoTest {

    static final Controls FORWARD = new Controls(true, false, false, false, false, false);
    static final Controls UP = new Controls(false, false, false, false, true, false);
    static final Controls DOWN = new Controls(false, false, false, false, false, true);
    static final Controls RIGHT = new Controls(false, false, false, true, false, false);

    static void steer(UfoFlight flight, Controls controls, int ticks) {
        for (int tick = 0; tick < ticks; tick++) flight.steer(controls, 0);
    }

    // region Flying by hand
    @Test
    void theUfoSpeedsUpToItsTopSpeedAndHoversWithoutKeys() {
        UfoFlight flight = new UfoFlight(0f);
        steer(flight, FORWARD, 200);
        assertEquals(UfoFlight.MAX_SPEED, flight.speed(), 1e-9);
        assertEquals(UfoFlight.MAX_TILT, flight.tilt(), 1e-4);
        steer(flight, Controls.NONE, 200);
        assertEquals(0, flight.speed(), 1e-9);
        assertEquals(0, flight.climb(), 1e-9);
    }

    @Test
    void jumpClimbsAndSprintSinks() {
        UfoFlight flight = new UfoFlight(0f);
        steer(flight, UP, 50);
        assertEquals(UfoFlight.MAX_CLIMB, flight.climb(), 1e-9);
        steer(flight, DOWN, 50);
        assertEquals(-UfoFlight.MAX_CLIMB, flight.climb(), 1e-9);
    }

    @Test
    void atTheCeilingTheUfoKeepsItsSpeedButClimbsNoFurther() {
        UfoFlight flight = new UfoFlight(0f);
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
        UfoFlight flight = new UfoFlight(170f);
        steer(flight, RIGHT, 5);
        assertEquals(0, flight.speed(), 1e-9);
        assertEquals(-170f, flight.yaw(), 1e-4, "the yaw wraps at 180");
    }

    @Test
    void bedrockPilotsTurnTowardsTheirView() {
        UfoFlight flight = new UfoFlight(0f);
        flight.steerTowards(1f);
        assertEquals(0f, flight.yaw(), "inside the dead zone");
        flight.steerTowards(90f);
        assertEquals(UfoFlight.TURN, flight.yaw(), 1e-4);
    }

    @Test
    void theUndersideAlwaysTurnsAndFasterAtSpeed() {
        UfoFlight flight = new UfoFlight(0f);
        assertEquals(UfoFlight.IDLE_SPIN, flight.spin(), 1e-4);
        steer(flight, FORWARD, 200);
        assertEquals(UfoFlight.IDLE_SPIN + UfoFlight.SPEED_SPIN, flight.spin(), 1e-4);
    }
    // endregion

    // region Trip
    @Test
    void theAscentSpeedsUpToItsLimit() {
        double climb = -0.3;
        for (int tick = 0; tick < 100; tick++) {
            double next = UfoTrip.ascent(climb);
            assertTrue(next > 0 && next >= climb, "tick " + tick);
            climb = next;
        }
        assertEquals(UfoTrip.MAX_ASCENT, climb, 1e-9);
    }

    @Test
    void theDescentIsFastHighUpAndSlowAtTheGround() {
        assertEquals(-UfoTrip.MAX_DESCENT, UfoTrip.descent(250), 1e-9);
        assertEquals(-UfoTrip.MIN_DESCENT, UfoTrip.descent(0.5), 1e-9);
        // It reaches the ground and never sinks further than it is high in the last blocks
        double gap = 250;
        int ticks = 0;
        while (gap > UfoTrip.LANDED_GAP) {
            double sink = -UfoTrip.descent(gap);
            assertTrue(sink <= Math.max(gap, UfoTrip.MIN_DESCENT), "gap " + gap);
            gap -= sink;
            ticks++;
        }
        assertTrue(ticks < 20 * 20, "landing takes " + ticks + " ticks");
    }

    @Test
    void sinkingByHandIsFastHighUpAndCaughtBeforeTheGround() {
        UfoFlight flight = new UfoFlight(0);
        for (int tick = 0; tick < 60; tick++) flight.steer(DOWN, -UfoTrip.descent(200));
        assertEquals(-UfoTrip.MAX_DESCENT, flight.climb(), 1e-9);
        flight.steer(DOWN, -UfoTrip.descent(2));
        assertEquals(-UfoFlight.MAX_CLIMB, flight.climb(), 1e-9);
    }

    @Test
    void theUndersideSpinsUpDuringTheWarmUp() {
        assertEquals(UfoFlight.IDLE_SPIN, UfoTrip.warmupSpin(0), 1e-4);
        assertEquals(UfoTrip.TRIP_SPIN, UfoTrip.warmupSpin(UfoTrip.WARMUP_TICKS), 1e-4);
        assertEquals(UfoTrip.TRIP_SPIN, UfoTrip.warmupSpin(10 * UfoTrip.WARMUP_TICKS), 1e-4);
        assertEquals(3, UfoTrip.secondsLeft(1));
        assertEquals(0, UfoTrip.secondsLeft(UfoTrip.WARMUP_TICKS));
    }

    @Test
    void clientsTurnTheUndersideTheShortWay() {
        // Between two updates the underside turns by less than half a circle, else it would turn back
        assertTrue(UfoTrip.TRIP_SPIN * UfoModel.INTERPOLATION_TICKS < 180f);
    }
    // endregion

    // region Model
    @Test
    void theUndersideTurnsAroundTheCenter() {
        UfoModel.Part plate = UfoModel.RING.getFirst();
        Quaternionf quarter = UfoModel.ring(0f, 0f, 90f);
        Vector3f corner = UfoModel.corner(plate, 0, quarter);
        // The middle of the turned plate is still on the axis
        Vector3f middle =
                quarter.transform(new Vector3f(plate.size()).mul(0.5f)).add(corner);
        assertEquals(0f, middle.x, 1e-4);
        assertEquals(0f, middle.z, 1e-4);
        assertEquals(plate.center().y, middle.y, 1e-4);
    }

    @Test
    void passengersSitUnderTheDome() {
        UfoModel.Part dome = UfoModel.HULL.get(3);
        for (Vector3f place : UfoModel.PASSENGERS) {
            assertTrue(Math.abs(place.x) < dome.size().x / 2f && Math.abs(place.z) < dome.size().z / 2f);
        }
    }
    // endregion

    // region Beam
    @Test
    void leftClicksFlashWithAPause() {
        UfoBeam beam = new UfoBeam(player -> {});
        assertTrue(beam.strike(0));
        assertFalse(beam.strike(UfoBeam.FLASH_PAUSE - 1));
        assertTrue(beam.strike(UfoBeam.FLASH_PAUSE));
        assertEquals(UfoBeam.Mode.OFF, beam.mode());
    }

    @Test
    void rightClicksSwitchTheBeam() {
        UfoBeam beam = new UfoBeam(player -> {});
        assertTrue(beam.press(100));
        assertEquals(UfoBeam.Mode.BOARD, beam.mode());
        // The button is held down: the client clicks again every four ticks
        for (int tick = 104; tick < 160; tick += 4) assertFalse(beam.press(tick));
        assertEquals(UfoBeam.Mode.BOARD, beam.mode());
        assertTrue(beam.press(170));
        assertEquals(UfoBeam.Mode.HOLD, beam.mode());
        assertTrue(beam.press(180));
        assertEquals(UfoBeam.Mode.OFF, beam.mode());
        beam.press(200);
        beam.stop();
        assertEquals(UfoBeam.Mode.OFF, beam.mode());
    }

    @Test
    void whomTheBeamHoldsComesAlong() {
        // The UFO flies at its top speed, somebody hangs below
        Vector ufo = new Vector(0, 0, 0);
        Vector cow = new Vector(1, -9, 0);
        for (int tick = 0; tick < 200; tick++) {
            ufo.add(new Vector(UfoFlight.MAX_SPEED, 0, 0));
            Vector way = ufo.clone().subtract(cow).subtract(new Vector(0, UfoBeam.HOLD_GAP, 0));
            cow.add(UfoBeam.hold(way));
            assertTrue(Math.abs(ufo.getX() - cow.getX()) < UfoBeam.HOLD_RADIUS, "lost after " + tick);
        }
        assertEquals(-UfoBeam.HOLD_GAP, cow.getY(), 0.01);
    }

    @Test
    void theBeamLiftsOnlyABit() {
        double height = 70;
        for (int tick = 0; tick < 400; tick++) height += UfoBeam.lift(height, 70 + UfoBeam.MAX_LIFT, 84);
        assertEquals(70 + UfoBeam.MAX_LIFT, height, 0.01);
        // Not into the UFO
        height = 70;
        for (int tick = 0; tick < 400; tick++) height += UfoBeam.lift(height, 70 + UfoBeam.MAX_LIFT, 75);
        assertEquals(75 - UfoBeam.UFO_GAP, height, 0.01);
        // All the way up, where players get in
        height = 70;
        for (int tick = 0; tick < 160; tick++) height += UfoBeam.lift(height, 84, 84);
        assertTrue(height >= 84 - UfoBeam.BOARD_GAP, "a player reaches the UFO within eight seconds");
        assertEquals(0, UfoBeam.lift(74, 70, 75), "nobody is pushed down");
        assertTrue(UfoBeam.LIFT_SPEED < 0.5);
    }
    // endregion

    // region Landing
    @Test
    void aUfoLandsOnlyOnLevelGround() {
        assertTrue(UfoLanding.isLevel((x, z) -> 63, 0, 0, 64));
        assertTrue(UfoLanding.isLevel((x, z) -> 63 + (x > 0 ? 1 : 0), 0, 0, 64), "one step is fine");
        assertFalse(UfoLanding.isLevel((x, z) -> x == 2 && z == 2 ? 70 : 63, 0, 0, 64), "a tree");
        assertFalse(UfoLanding.isLevel((x, z) -> 75, 0, 0, 64), "a roof");
        assertFalse(UfoLanding.isLevel((x, z) -> 40, 0, 0, 64), "a hole");
    }

    @Test
    void thePlaceItselfComesFirstThenTheOnesAroundIt() {
        List<Location> spots = UfoLanding.around(new Location(null, 10, 64, -20));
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
        UfoDestinations destinations = new UfoDestinations(List.of(
                new Kind(
                        Feature.MOON,
                        world -> world.getGenerator() instanceof MoonGenerator,
                        () -> true,
                        world -> world == moon ? List.of(pad) : List.of()),
                new Kind(Feature.MARS, LandingPads::isMars, () -> marsOn[0], world -> List.of())));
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

    /** Moon cows wear a helmet of a display and a stand. */
    @Test
    void theBeamTakesCowsWithAHelmetButNotWithARider() {
        Cow cow = mock(Cow.class);
        when(cow.getPassengers()).thenReturn(List.of(mock(BlockDisplay.class), mock(ArmorStand.class)));
        assertFalse(UfoBeam.carriesSomebody(cow));
        when(cow.getPassengers()).thenReturn(List.of(mock(Player.class)));
        assertTrue(UfoBeam.carriesSomebody(cow));
    }
}
