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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import de.datenente.cyberente.space.TestMessages;
import de.datenente.cyberente.space.vehicles.VehicleTools;
import de.datenente.cyberente.space.vehicles.model.CarViewers;
import de.datenente.cyberente.space.vehicles.ship.LandingQueue.Berth;
import de.datenente.cyberente.space.vehicles.ship.LandingQueue.Choice;
import de.datenente.cyberente.space.vehicles.ship.flight.ShipFlight;
import de.datenente.cyberente.space.vehicles.ship.flight.ShipTrip;
import de.datenente.cyberente.space.vehicles.ship.flight.ShipTrip.Phase;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.WorldBorder;
import org.bukkit.entity.Marker;
import org.bukkit.entity.Pig;
import org.bukkit.entity.Player;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** The offer, its confirmation, and how the ship lands or the pilot gets it back. */
class ShipParkingTest {

    private static final UUID SHIP = new UUID(0, 7);

    private final World world = mock(World.class);
    private final Location pad = new Location(this.world, 20.5, 64, 0.5);

    private final Ship ship = mock(Ship.class);
    private final ShipServices services = mock(ShipServices.class);
    private final ShipFleet fleet = mock(ShipFleet.class);
    private final ShipLanding landing = mock(ShipLanding.class);
    private final ShipGround ground = mock(ShipGround.class);
    private final ShipTraffic traffic = mock(ShipTraffic.class);
    private final ShipModels models = mock(ShipModels.class);
    private final CarViewers viewers = mock(CarViewers.class);
    private final VehicleTools tools = mock(VehicleTools.class);
    private final Player pilot = mock(Player.class);
    private final Pig seat = mock(Pig.class);

    private final ShipFlight flight = new ShipFlight(0f, 1);
    private final LandingQueue queue = new LandingQueue();

    /** What is asked on the way to a pad, answered when the test wants it. */
    private final List<Runnable> answers = new ArrayList<>();

    private boolean isFree = true;
    private int ticks;
    private Location place = new Location(this.world, 0.5, 90, 0.5);

    private ShipAutopilot autopilot;
    private ShipParking parking;

    @BeforeEach
    void setUp() {
        when(this.world.getUID()).thenReturn(new UUID(0, 1));
        when(this.world.getWorldBorder()).thenReturn(mock(WorldBorder.class));
        when(this.ship.services()).thenReturn(this.services);
        when(this.ship.fleet()).thenReturn(this.fleet);
        when(this.ship.place()).thenAnswer(call -> this.place.clone());
        when(this.ship.ticks()).thenAnswer(call -> this.ticks);
        when(this.ship.driver()).thenReturn(this.pilot);
        when(this.ship.tools()).thenReturn(this.tools);
        when(this.ship.seat()).thenReturn(this.seat);
        when(this.tools.hasOfferSlot()).thenReturn(true);
        Marker root = mock(Marker.class);
        when(root.getUniqueId()).thenReturn(SHIP);
        when(this.ship.root()).thenReturn(root);
        ShipModel model = mock(ShipModel.class);
        when(model.ground()).thenReturn(3);
        when(this.ship.model()).thenReturn(model);
        when(this.services.messages()).thenReturn(TestMessages.bundled());
        when(this.services.viewers()).thenReturn(this.viewers);
        when(this.services.traffic()).thenReturn(this.traffic);
        when(this.services.models()).thenReturn(this.models);
        when(this.services.places()).thenReturn(new ParkingPlaces(world -> List.of(this.pad), any -> true));
        when(this.traffic.below(any(), eq(0d), anyInt(), any())).thenReturn(Optional.empty());
        when(this.fleet.landing()).thenReturn(this.landing);
        when(this.fleet.shipTexts()).thenReturn(ShipTexts.UFO);
        doAnswer(call -> {
                    call.<Runnable>getArgument(1).run();
                    return null;
                })
                .when(this.fleet)
                .runOn(any(), any(), any());
        doAnswer(call -> {
                    Consumer<@Nullable Location> found = call.getArgument(3);
                    this.answers.add(() -> found.accept(this.isFree ? this.pad : null));
                    return null;
                })
                .when(this.landing)
                .findFree(any(), any(), anyInt(), any());
        doAnswer(call -> {
                    Consumer<@Nullable Berth> found = call.getArgument(3);
                    this.answers.add(() -> found.accept(this.queue
                            .reserveFree(SHIP, List.of(new Choice(this.pad, this.isFree)))
                            .orElse(null)));
                    return null;
                })
                .when(this.landing)
                .reserveFree(any(), any(), anyInt(), any());
        when(this.ground.gap()).thenAnswer(call -> this.place.getY() - 64);
        when(this.ground.place()).thenAnswer(call -> this.place.clone());
        when(this.ground.isLanded()).thenAnswer(call -> this.place.getY() - 64 <= ShipTrip.LANDED_GAP);
        this.autopilot = new ShipAutopilot(this.ship, this.flight, this.ground, mock(ShipEffects.class));
        when(this.ship.autopilot()).thenReturn(this.autopilot);
        doAnswer(call -> {
                    this.autopilot.park(call.getArgument(1));
                    return null;
                })
                .when(this.ship)
                .park(any(), any());
        this.parking = new ShipParking(this.ship, this.flight, this.ground);
    }

    private void answer() {
        List<Runnable> open = List.copyOf(this.answers);
        this.answers.clear();
        open.forEach(Runnable::run);
    }

    /** Flies by hand until there is an answer to the first look. */
    private void offer() {
        for (; this.ticks <= ShipParking.TAKE_OFF_TICKS; this.ticks++) this.parking.tick();
        answer();
    }

    /** One tick of the autopilot, and the ship moves as it says. */
    private void fly() {
        this.ticks++;
        this.autopilot.count();
        this.autopilot.fly(this.pilot, this.place.getY());
        this.place = this.place.clone().add(this.flight.drift()).add(0, this.flight.climb(), 0);
    }

    private boolean isReserved() {
        return this.queue.holds(SHIP);
    }

    @Test
    void aFreePadIsOfferedButNothingHappensWithoutConfirmation() {
        offer();
        assertTrue(this.parking.isOffered());
        assertEquals(
                "key.hotbar.8 zum Landeplatz",
                TestMessages.plain(this.parking.hint(this.pilot).orElseThrow()));
        for (int tick = 0; tick < 200; tick++, this.ticks++) {
            this.parking.tick();
            answer();
        }
        assertTrue(this.autopilot.isManual());
        assertFalse(isReserved());
        verify(this.ship, never()).park(any(), any());
    }

    @Test
    void whoeverTakesOffIsNotAskedAtOnce() {
        this.place.setY(64);
        for (; this.ticks <= 100; this.ticks++) this.parking.tick();
        this.place.setY(80);
        for (; this.ticks <= 140; this.ticks++) this.parking.tick();
        assertTrue(this.answers.isEmpty(), "it looks already");
        for (; this.ticks <= 200; this.ticks++) this.parking.tick();
        assertFalse(this.answers.isEmpty());
    }

    /** Blocks are only looked at now and then. */
    @Test
    void itLooksOnceASecondAtMost() {
        for (; this.ticks <= 10 * ShipParking.LOOK_INTERVAL_TICKS; this.ticks++) {
            this.parking.tick();
            assertTrue(this.answers.size() <= 1);
            if (!this.answers.isEmpty()) assertEquals(0, this.ticks % ShipParking.LOOK_INTERVAL_TICKS);
            answer();
        }
    }

    @Test
    void withoutAnOfferThereIsNothingToConfirm() {
        this.parking.confirm(this.pilot);
        assertTrue(this.answers.isEmpty());
        assertTrue(this.parking.hint(this.pilot).isEmpty());
    }

    @Test
    void theConfirmedShipFliesToThePadAndLands() {
        offer();
        this.parking.confirm(this.pilot);
        assertFalse(this.parking.isOffered());
        answer();
        assertEquals(Phase.PARKING, this.autopilot.phase());
        assertTrue(isReserved());
        for (int tick = 0; tick < 400 && !this.autopilot.isManual(); tick++) {
            assertTrue(this.autopilot.yieldsToKeys(), "the pilot cannot end it: " + this.autopilot.phase());
            fly();
        }
        assertTrue(this.autopilot.isManual(), "it has not landed: " + this.place);
        assertEquals(this.pad.getX(), this.place.getX(), 0.3);
        assertEquals(this.pad.getZ(), this.place.getZ(), 0.3);
        assertTrue(this.place.getY() - 64 <= ShipTrip.LANDED_GAP);
        this.ticks += ShipApproach.LANDED_TICKS;
        this.autopilot.count();
        assertFalse(isReserved());
    }

    @Test
    void whoeverTakesTheShipBackGivesThePadBack() {
        offer();
        this.parking.confirm(this.pilot);
        answer();
        fly();
        this.autopilot.takeOver();
        assertTrue(this.autopilot.isManual());
        assertFalse(isReserved());
    }

    @Test
    void thePilotGetsTheShipBackWhileItSinksAsWell() {
        offer();
        this.parking.confirm(this.pilot);
        answer();
        for (int tick = 0; tick < 400 && this.autopilot.phase() != Phase.DESCENT; tick++) fly();
        assertEquals(Phase.DESCENT, this.autopilot.phase());
        assertTrue(this.autopilot.yieldsToKeys());
        // Not so after a trip: nobody could fly up there
        this.autopilot.takeOver();
        this.autopilot.land(null);
        assertFalse(this.autopilot.yieldsToKeys());
    }

    @Test
    void aPadThatIsTakenMeanwhileIsNotUsed() {
        offer();
        this.isFree = false;
        this.parking.confirm(this.pilot);
        answer();
        assertTrue(this.autopilot.isManual());
        assertFalse(isReserved());
    }

    @Test
    void whoeverHasGotOutMeanwhileDoesNotKeepThePad() {
        offer();
        this.parking.confirm(this.pilot);
        when(this.ship.driver()).thenReturn(null);
        answer();
        assertTrue(this.autopilot.isManual());
        assertFalse(isReserved());
    }

    @Test
    void behindAnObstacleThePilotGetsTheShipBack() {
        offer();
        this.parking.confirm(this.pilot);
        answer();
        for (int tick = 0; tick <= ShipAutopilot.PARKING_TIMEOUT_TICKS; tick++) {
            this.autopilot.count();
            this.autopilot.fly(this.pilot, this.place.getY());
        }
        assertTrue(this.autopilot.isManual());
        assertFalse(isReserved());
    }
}
