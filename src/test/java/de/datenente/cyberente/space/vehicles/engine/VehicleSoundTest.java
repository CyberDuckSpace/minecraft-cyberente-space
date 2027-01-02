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
package de.datenente.cyberente.space.vehicles.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyFloat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockingDetails;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import de.datenente.cyberente.space.vehicles.Vehicle;
import de.datenente.cyberente.space.vehicles.horn.HornSpeaker;
import de.datenente.cyberente.space.vehicles.horn.HornTune;
import de.datenente.cyberente.space.vehicles.ship.flight.ShipFlight;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Location;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Pig;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Horns and engines: who hears them, and what they move along with. */
class VehicleSoundTest {

    static final String HORN = "cyberente:vehicle/horn.siren";
    static final String ENGINE = "cyberente:vehicle/engine.ship";
    static final HornTune TUNE = new HornTune("x", 1f, List.of(new HornTune.Note(12, 2)), HORN);

    private final World world = mock();
    private final List<Player> players = new ArrayList<>();
    private final Player driver = player(0);
    private final Player walker = player(10);
    private long now;

    private Vehicle ship;
    private final EngineSpeaker speaker = new EngineSpeaker(player -> true, player -> true, () -> this.now);
    private Engine engine = new Engine(EngineKind.SHIP, this.speaker);

    @BeforeEach
    void drive() {
        this.ship = vehicle(this.driver, 0, Set.of(this.walker));
    }

    private Player player(double x) {
        Player player = mock();
        when(player.getUniqueId()).thenReturn(UUID.randomUUID());
        when(player.getWorld()).thenReturn(this.world);
        when(player.getLocation()).thenReturn(new Location(this.world, x, 64, 0));
        this.players.add(player);
        return player;
    }

    private Vehicle vehicle(Player driver, double x, Set<Player> around) {
        Vehicle vehicle = mock();
        Pig seat = mock();
        when(vehicle.seat()).thenReturn(seat);
        when(seat.isSilent()).thenReturn(true);
        when(seat.getLocation()).thenReturn(new Location(this.world, x, 64, 0));
        when(seat.getTrackedBy()).thenReturn(around);
        when(vehicle.driver()).thenReturn(driver);
        when(vehicle.riders()).thenReturn(List.of(driver));
        when(driver.getTrackedBy()).thenReturn(around);
        return vehicle;
    }

    /** Clients play nothing that is bound to a silent entity, and nobody would notice on the server. */
    @AfterEach
    void nothingIsBoundToASilentEntity() {
        for (Player player : this.players) {
            mockingDetails(player).getInvocations().stream()
                    .filter(call -> call.getMethod().getName().equals("playSound"))
                    .map(call -> call.getArgument(0, Object.class))
                    .filter(Entity.class::isInstance)
                    .forEach(source -> assertFalse(((Entity) source).isSilent(), "bound to a silent entity"));
        }
    }

    private void honk() {
        new HornSpeaker(player -> true).play(this.ship, TUNE, TUNE.notes(), true);
    }

    private void drive(int ticks, double speed) {
        for (int tick = 0; tick < ticks; tick++) {
            this.engine.tick(this.ship, this.ship.driver(), speed);
            this.now += 50;
        }
    }

    private static void heard(Player player, int times) {
        verify(player, times(times)).playSound(any(Entity.class), anyString(), any(), anyFloat(), anyFloat());
    }

    @Test
    void theHornMovesAlongWithTheDriver() {
        honk();
        verify(this.driver).playSound(this.driver, HORN, SoundCategory.MASTER, 1f, 1f);
        verify(this.walker).playSound(this.driver, HORN, SoundCategory.MASTER, 1f, 1f);
    }

    @Test
    void whoDoesNotSeeTheDriverHearsItAtThePlace() {
        when(this.driver.getTrackedBy()).thenReturn(Set.of());
        honk();
        verify(this.driver).playSound(this.driver, HORN, SoundCategory.MASTER, 1f, 1f);
        verify(this.walker).playSound(any(Location.class), eq(HORN), any(), eq(1f), eq(1f));
        heard(this.walker, 0);
    }

    @Test
    void withoutADriverOrWithASilentOneItStaysAtThePlace() {
        when(this.driver.isSilent()).thenReturn(true);
        honk();
        when(this.ship.driver()).thenReturn(null);
        honk();
        verify(this.walker, times(2)).playSound(any(Location.class), eq(HORN), any(), eq(1f), eq(1f));
        heard(this.walker, 0);
    }

    // region Engine
    @Test
    void atMostOneSoundPerSecond() {
        drive(200, 1);
        heard(this.driver, 10);
        heard(this.walker, 10);
        verify(this.walker, times(10)).playSound(this.driver, ENGINE, SoundCategory.NEUTRAL, 1f, 1.1f);
    }

    @Test
    void quietWhenItStandsAndSilentAfterAWhile() {
        drive(1, 0);
        verify(this.driver).playSound(this.driver, ENGINE, SoundCategory.NEUTRAL, 0.35f, 0.9f);
        drive(Engine.QUIET_AFTER_TICKS * 3, 0);
        heard(this.driver, 5);
        drive(1, 0.5);
        heard(this.driver, 6);
    }

    @Test
    void nothingAfterTheDriverGotOut() {
        drive(1, 1);
        when(this.ship.driver()).thenReturn(null);
        drive(100, 1);
        heard(this.walker, 1);
    }

    @Test
    void gettingInAndOutDoesNotPileUp() {
        for (int time = 0; time < 5; time++) {
            this.engine.tick(this.ship, this.driver, 1);
            this.engine.tick(this.ship, null, 1);
        }
        heard(this.driver, 1);
    }

    @Test
    void notFartherThanItsRange() {
        when(this.walker.getLocation()).thenReturn(new Location(this.world, EngineSpeaker.RANGE + 1, 64, 0));
        drive(100, 1);
        heard(this.walker, 0);
    }

    @Test
    void whoSwitchedItOffHearsNothing() {
        this.engine = new Engine(
                EngineKind.SHIP, new EngineSpeaker(player -> true, player -> player != this.walker, () -> this.now));
        drive(100, 1);
        heard(this.walker, 0);
        heard(this.driver, 5);
    }

    @Test
    void withoutThePackOnlyShipsAndPlanesAreHeard() {
        EngineSpeaker plain = new EngineSpeaker(player -> false, player -> true, () -> this.now);
        for (EngineKind silent : List.of(EngineKind.CAR, EngineKind.BOAT)) {
            this.engine = new Engine(silent, plain);
            drive(100, 1);
        }
        heard(this.driver, 0);
        this.engine = new Engine(EngineKind.SHIP, plain);
        drive(80, 1);
        verify(this.driver, times(2))
                .playSound(this.driver, "minecraft:block.beacon.ambient", SoundCategory.NEUTRAL, 0.6f, 1.6f);
        verify(this.driver, never()).playSound(any(Entity.class), eq(ENGINE), any(), anyFloat(), anyFloat());
    }

    /** Five in a row, the listener stands in front of the first one. */
    @Test
    void inARaceOnlyTheNearestAreHeard() {
        List<Player> drivers = new ArrayList<>();
        List<Vehicle> cars = new ArrayList<>();
        List<Engine> engines = new ArrayList<>();
        for (int car = 0; car < 5; car++) {
            Player racer = player(car);
            drivers.add(racer);
            cars.add(vehicle(racer, car, Set.of(this.walker)));
            engines.add(new Engine(EngineKind.CAR, this.speaker));
        }
        when(this.walker.getLocation()).thenReturn(new Location(this.world, -1, 64, 0));
        for (int tick = 0; tick < 40; tick++) {
            for (int car = 4; car >= 0; car--) engines.get(car).tick(cars.get(car), drivers.get(car), 1);
            this.now += 50;
        }
        for (int car = 0; car < 5; car++) {
            // In the first round the far ones do not know of the near ones yet
            int times = car < NearestEngines.MAX_ENGINES ? 2 : 1;
            verify(this.walker, times(times))
                    .playSound(eq(drivers.get(car)), anyString(), any(), anyFloat(), anyFloat());
        }
        drivers.forEach(racer -> heard(racer, 2));
    }

    @Test
    void theAutopilotIsNeverLouderThanTopSpeed() {
        ShipFlight flight = new ShipFlight(0, 1);
        assertEquals(0, flight.effort());
        flight.autopilot(5);
        assertEquals(1, flight.effort());
    }
    // endregion
}
