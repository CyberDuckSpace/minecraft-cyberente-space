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
import de.datenente.cyberente.space.vehicles.ShipDestinations.Destination;
import de.datenente.cyberente.space.vehicles.ShipDestinations.Kind;
import de.datenente.cyberente.space.vehicles.ShipFlight.Controls;
import java.util.List;
import java.util.logging.Logger;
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

    // region Beam
    @Test
    void leftClicksFlashWithAPause() {
        UfoBeam beam = new UfoBeam(ShipKind.UFO::beam, (pilot, target) -> true, () -> 6, player -> {});
        assertTrue(beam.strike(0));
        assertFalse(beam.strike(UfoBeam.FLASH_PAUSE - 1));
        assertTrue(beam.strike(UfoBeam.FLASH_PAUSE));
        assertEquals(UfoBeam.State.OFF, beam.state());
    }

    /** The button is held down: the client clicks again every four ticks. */
    @Test
    void aHeldButtonIsNoTap() {
        HeldButton button = new HeldButton();
        assertTrue(button.press(100));
        assertFalse(button.isHeld(100), "could still be a tap");
        for (int tick = 101; tick <= 160; tick++) {
            if (tick % 4 == 0) assertFalse(button.press(tick));
            assertFalse(button.wasTapped(tick));
            if (tick >= 104) assertTrue(button.isHeld(tick));
        }
        assertFalse(button.isHeld(160 + HeldButton.PAUSE), "let go");
        assertFalse(button.wasTapped(160 + HeldButton.PAUSE));
    }

    @Test
    void aTapIsReportedOnce() {
        HeldButton button = new HeldButton();
        // One click can arrive for both hands, also a tick later
        button.press(100);
        button.press(100);
        button.press(101);
        for (int tick = 100; tick < 101 + HeldButton.PAUSE; tick++) {
            assertFalse(button.isHeld(tick));
            assertFalse(button.wasTapped(tick));
        }
        assertTrue(button.wasTapped(101 + HeldButton.PAUSE));
        assertFalse(button.wasTapped(102 + HeldButton.PAUSE));

        button.press(200);
        button.reset();
        assertFalse(button.wasTapped(220), "a trip has begun");
    }

    @Test
    void aShortClickDropsWhomTheBeamHolds() {
        assertEquals(BeamAbility.Tap.NOTHING, new BeamAbility.Situation(false, false).tap());
        assertEquals(BeamAbility.Tap.DROP, new BeamAbility.Situation(false, true).tap());
        assertEquals(BeamAbility.Tap.STOP_PULLING, new BeamAbility.Situation(true, true).tap());
    }

    @Test
    void theSwitchPullsHoldsAndDrops() {
        assertEquals(BeamAbility.Tap.START_PULLING, new BeamAbility.Situation(false, false).next());
        assertEquals(BeamAbility.Tap.STOP_PULLING, new BeamAbility.Situation(true, true).next());
        assertEquals(BeamAbility.Tap.DROP, new BeamAbility.Situation(false, true).next());
    }

    @Test
    void aBeamThatHasCaughtNobodyIsOffWhenTheButtonIsLetGo() {
        UfoBeam beam = new UfoBeam(ShipKind.UFO::beam, (pilot, target) -> true, () -> 6, player -> {});
        beam.pull();
        assertEquals(UfoBeam.State.PULLING, beam.state());
        beam.hold();
        assertEquals(UfoBeam.State.OFF, beam.state());
    }

    @Test
    void whomTheBeamHoldsComesAlong() {
        // The UFO flies and climbs at its top speed, somebody hangs below
        Vector ufo = new Vector(0, 0, 0);
        Vector cow = new Vector(1, -9, 0);
        for (int tick = 0; tick < 200; tick++) {
            ufo.add(new Vector(ShipFlight.MAX_SPEED, tick < 100 ? 0.4 : 0, 0));
            cow.add(UfoBeam.follow(ufo.clone().subtract(cow).subtract(new Vector(0, 9, 0))));
            assertTrue(Math.abs(ufo.getX() - cow.getX()) < UfoBeam.HOLD_RADIUS, "lost after " + tick);
        }
        assertEquals(ufo.getY() - 9, cow.getY(), 0.01);
    }

    @Test
    void theBeamPullsUpToTheHatch() {
        double gap = ShipKind.UFO.beam().reach();
        for (int tick = 0; tick < 140; tick++)
            gap = UfoBeam.closer(gap, ShipKind.UFO.beam().lift());
        assertTrue(gap <= UfoBeam.BOARD_GAP, "inside within seven seconds, also from far below");
        for (int tick = 0; tick < 100; tick++)
            gap = UfoBeam.closer(gap, ShipKind.UFO.beam().lift());
        assertEquals(UfoBeam.UFO_GAP, gap, 1e-9);
        assertEquals(1, UfoBeam.closer(1, ShipKind.UFO.beam().lift()), "nobody is pushed down");
        assertEquals(9, UfoBeam.shifted(8, 1, 20), "the pilot pushes them down");
        assertEquals(20, UfoBeam.shifted(19.5, 1, 20), "not into the ground");
        assertEquals(UfoBeam.UFO_GAP, UfoBeam.shifted(3, -2, 20), "not into the UFO");
        assertEquals(UfoBeam.UFO_GAP, UfoBeam.shifted(3, 1, 0.5), "over a roof");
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

    /** Moon cows wear a helmet of a display and a stand. */
    @Test
    void theBeamTakesCowsWithAHelmetButNotWithARider() {
        Cow cow = mock(Cow.class);
        when(cow.getPassengers()).thenReturn(List.of(mock(BlockDisplay.class), mock(ArmorStand.class)));
        assertFalse(UfoBeam.carriesSomebody(cow));
        when(cow.getPassengers()).thenReturn(List.of(mock(Player.class)));
        assertTrue(UfoBeam.carriesSomebody(cow));
    }

    @Test
    void whoeverIsPulledUpGetsInWhileTheUfoClimbs() {
        // At full climbing speed they lag behind by speed / hold ratio
        double climbing = UfoBeam.UFO_GAP + 0.51 / 0.35;
        assertTrue(UfoBeam.reachesHatch(UfoBeam.UFO_GAP, climbing));
        assertFalse(UfoBeam.reachesHatch(UfoBeam.UFO_GAP + 1, climbing));
        assertTrue(UfoBeam.reachesHatch(UfoBeam.UFO_GAP + 1, UfoBeam.BOARD_GAP));
        assertFalse(UfoBeam.reachesHatch(UfoBeam.UFO_GAP, UfoBeam.CLIMBING_GAP + 0.1));
    }
}
