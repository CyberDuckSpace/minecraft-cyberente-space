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
import static org.mockito.Mockito.when;

import de.datenente.cyberente.space.lobby.LobbyGenerator;
import de.datenente.cyberente.space.vehicles.ship.LandingQueue.Berth;
import de.datenente.cyberente.space.vehicles.ship.LandingQueue.Choice;
import de.datenente.cyberente.space.vehicles.ship.flight.ShipTrip;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.bukkit.Location;
import org.bukkit.World;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class LandingQueueTest {

    private final LandingQueue queue = new LandingQueue();
    private final World world = mock(World.class);

    @BeforeEach
    void setUp() {
        when(this.world.getUID()).thenReturn(new UUID(0, 1));
    }

    private Choice pad(int x, boolean isFree) {
        return new Choice(new Location(this.world, x + 0.5, 64, 0.5), isFree);
    }

    private Berth reserve(Choice... choices) {
        return this.queue.reserve(UUID.randomUUID(), List.of(choices));
    }

    @Test
    void aFreePadIsTakenAtOnce() {
        Berth berth = reserve(pad(0, true), pad(12, true));
        assertEquals(0, berth.place().getBlockX());
        assertEquals(0, berth.position());
    }

    @Test
    void shipsSpreadOverTheFreePadsBeforeTheyWait() {
        Choice[] pads = {pad(0, false), pad(12, true), pad(24, true)};
        assertEquals(12, reserve(pads).place().getBlockX());
        assertEquals(24, reserve(pads).place().getBlockX());
        // All in use: one above each, only then two above the same
        List<Integer> waiting = new ArrayList<>();
        for (int i = 0; i < 3; i++) waiting.add(reserve(pads).place().getBlockX());
        assertEquals(List.of(0, 12, 24), waiting.stream().sorted().toList());
        assertEquals(0, reserve(pads).place().getBlockX());
    }

    @Test
    void whoLeavesMakesRoom() {
        Berth first = reserve(pad(0, true));
        Berth second = reserve(pad(0, true));
        Berth third = reserve(pad(0, true));
        assertEquals(1, second.position());
        assertEquals(2, third.position());
        first.release();
        assertEquals(0, second.position());
        assertEquals(1, third.position());
        first.release();
        assertEquals(0, second.position(), "twice changes nothing");
        second.release();
        third.release();
        assertEquals(0, reserve(pad(0, true)).position());
    }

    /** Otherwise the one that comes later would have to fly through the one that waits. */
    @Test
    void whoIsThereFirstLandsFirst() {
        Berth slow = reserve(pad(0, true));
        Berth fast = reserve(pad(0, true));
        Berth last = reserve(pad(0, true));
        fast.arrive();
        assertEquals(0, fast.position());
        assertEquals(1, slow.position());
        slow.arrive();
        last.arrive();
        fast.arrive();
        assertEquals(List.of(0, 1, 2), List.of(fast.position(), slow.position(), last.position()));
    }

    @Test
    void anEmptyShipOnlyTakesFreeGround() {
        UUID ship = UUID.randomUUID();
        assertTrue(this.queue.reserveFree(ship, List.of(pad(0, false))).isEmpty());
        assertFalse(this.queue.holds(ship));
        reserve(pad(12, true));
        Berth refuge = this.queue
                .reserveFree(ship, List.of(pad(0, false), pad(12, true), pad(24, true)))
                .orElseThrow();
        assertEquals(24, refuge.place().getBlockX());
        assertTrue(this.queue.holds(ship));
        refuge.release();
        assertFalse(this.queue.holds(ship));
    }

    /** Folia: the ships are in different regions. */
    @Test
    void twoAtTheSameTimeNeverGetTheSamePlace() throws Exception {
        try (ExecutorService threads = Executors.newFixedThreadPool(8)) {
            Callable<Berth> ask = () -> reserve(pad(0, true));
            List<Integer> positions = new ArrayList<>();
            List<Berth> berths = new ArrayList<>();
            for (Future<Berth> answer : threads.invokeAll(Collections.nCopies(200, ask))) {
                berths.add(answer.get());
            }
            for (Berth berth : berths) positions.add(berth.position());
            assertEquals(200, positions.stream().distinct().count());
        }
    }

    /** Like on the moon and Mars: one ship on each dock, the next one waits above. */
    @Test
    void theDocksOfTheMainStationAreLandingPads() {
        Choice[] docks = LobbyGenerator.docks(this.world).stream()
                .map(dock -> new Choice(dock, true))
                .toArray(Choice[]::new);
        List<Berth> landing = new ArrayList<>();
        for (int i = 0; i < docks.length; i++) landing.add(reserve(docks));
        assertEquals(4, landing.stream().map(Berth::place).distinct().count());
        assertTrue(landing.stream().allMatch(berth -> berth.position() == 0));
        Berth waiting = reserve(docks);
        assertEquals(1, waiting.position());
        landing.stream().filter(berth -> berth.place().equals(waiting.place())).forEach(Berth::release);
        assertEquals(0, waiting.position());
    }

    /** The way from there is shorter. */
    @Test
    void shipsTakeTheInnerDocksFirst() {
        List<Choice> docks = new ArrayList<>();
        for (int distance : new int[] {38, 69}) {
            for (int[] side : new int[][] {{0, -1}, {1, 0}, {0, 1}, {-1, 0}}) {
                Location place = new Location(this.world, side[0] * distance + 0.5, 101, side[1] * distance + 0.5);
                docks.add(new Choice(place, true));
            }
        }
        List<Long> distances = new ArrayList<>();
        for (int i = 0; i < docks.size(); i++) {
            Berth berth = this.queue.reserve(UUID.randomUUID(), docks);
            assertEquals(0, berth.position());
            distances.add(Math.round(
                    Math.hypot(berth.place().getX() - 0.5, berth.place().getZ() - 0.5)));
        }
        assertEquals(List.of(38L, 38L, 38L, 38L, 69L, 69L, 69L, 69L), distances);
    }

    @Test
    void waitingShipsAreAboveEachOther() {
        assertEquals(69, ShipTrip.hoverHeight(64, 0, 4));
        double above = ShipTrip.hoverHeight(64, 1, 4) - ShipTrip.hoverHeight(64, 0, 4);
        assertTrue(above > 4, "they would touch");
        assertTrue(ShipTrip.towards(20) < 0 && ShipTrip.towards(-3) > 0);
    }
}
