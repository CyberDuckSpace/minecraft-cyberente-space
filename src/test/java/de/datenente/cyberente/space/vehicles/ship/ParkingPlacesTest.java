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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import de.datenente.cyberente.space.vehicles.ship.LandingQueue.Berth;
import de.datenente.cyberente.space.vehicles.ship.ParkingOffer.Place;
import de.datenente.cyberente.space.vehicles.ship.ParkingPlaces.Choice;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Predicate;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.WorldBorder;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Which place a ship gets: {@link ParkingPlaces} and {@link ParkingSearch}. */
class ParkingPlacesTest {

    private static final int HALF = 3;

    private final World world = mock(World.class);
    private final WorldBorder border = mock(WorldBorder.class);
    private final List<Location> pads = new ArrayList<>();
    private Predicate<Location> isProtected = place -> false;
    private final ParkingPlaces places = new ParkingPlaces(world -> this.pads, place -> this.isProtected.test(place));

    @BeforeEach
    void setUp() {
        when(this.world.getUID()).thenReturn(new UUID(0, 1));
        when(this.world.getWorldBorder()).thenReturn(this.border);
        when(this.border.isInside(any())).thenReturn(true);
    }

    private Location at(double x, double y, double z) {
        return new Location(this.world, x + 0.5, y, z + 0.5);
    }

    private List<Location> spots(List<Choice> choices) {
        return choices.stream().flatMap(choice -> choice.spots().stream()).toList();
    }

    // region Which places
    @Test
    void theNearestPadComesFirstAndFarOnesDoNotCount() {
        this.pads.addAll(List.of(at(40, 64, 0), at(-10, 64, 0), at(60, 64, 0), at(0, 64, 300)));
        List<Choice> choices = this.places.pads(at(0, 90, 0), ParkingOffer.PAD_NEAR);
        assertEquals(List.of(at(-10, 64, 0), at(40, 64, 0)), spots(choices));
        assertTrue(choices.stream().allMatch(choice -> choice.kind() == Place.PAD));
        assertEquals(3, this.places.pads(at(0, 90, 0), ParkingOffer.PAD_FAR).size());
    }

    /** They can belong to different regions. */
    @Test
    void everyPadIsLookedAtOnItsOwn() {
        this.pads.addAll(List.of(at(0, 64, 0), at(12, 64, 0)));
        assertTrue(this.places.pads(at(0, 90, 0), ParkingOffer.PAD_NEAR).stream()
                .allMatch(choice -> choice.spots().size() == 1));
    }

    @Test
    void aPadFarBelowOrHighAboveIsNotNearby() {
        this.pads.add(at(0, 64, 0));
        assertEquals(1, this.places.pads(at(0, 150, 0), ParkingOffer.PAD_NEAR).size());
        assertEquals(1, this.places.pads(at(0, 50, 0), ParkingOffer.PAD_NEAR).size());
        assertEquals(List.of(), this.places.pads(at(0, 250, 0), ParkingOffer.PAD_NEAR));
        assertEquals(List.of(), this.places.pads(at(0, 20, 0), ParkingOffer.PAD_NEAR));
    }

    @Test
    void theGroundBelowComesFirstThenRightBesideIt() {
        List<Choice> choices = this.places.ground(at(0, 64, 0), HALF);
        assertEquals(1, choices.size());
        assertEquals(Place.GROUND, choices.getFirst().kind());
        List<Location> spots = choices.getFirst().spots();
        assertEquals(at(0, 64, 0), spots.getFirst());
        assertEquals(9, spots.size());
    }

    @Test
    void nobodyParksWhereNobodyMayBuild() {
        // The ship would stand on the ground beside it with one foot
        this.isProtected = place -> place.getX() > 2;
        List<Location> spots = spots(this.places.ground(at(0, 64, 0), HALF));
        assertEquals(3, spots.size());
        assertTrue(spots.stream().allMatch(spot -> spot.getX() + HALF <= 2), spots.toString());
        this.isProtected = place -> true;
        assertEquals(List.of(), this.places.ground(at(0, 64, 0), HALF));
    }

    @Test
    void nobodyParksBehindTheBorder() {
        when(this.border.isInside(any())).thenReturn(false);
        assertEquals(List.of(), this.places.ground(at(0, 64, 0), HALF));
    }
    // endregion

    // region Which of them is free
    private final LandingQueue queue = new LandingQueue();
    private final ShipLanding landing = mock(ShipLanding.class);

    /** Where a ship or car stands. */
    private final List<Location> taken = new ArrayList<>();

    private ParkingSearch search() {
        doAnswer(call -> {
                    Consumer<@Nullable Location> found = call.getArgument(3);
                    found.accept(this.queue
                            .free(free(call.getArgument(1)))
                            .map(LandingQueue.Choice::place)
                            .orElse(null));
                    return null;
                })
                .when(this.landing)
                .findFree(any(), any(), anyInt(), any());
        doAnswer(call -> {
                    Consumer<@Nullable Berth> found = call.getArgument(3);
                    found.accept(this.queue
                            .reserveFree(call.getArgument(0), free(call.getArgument(1)))
                            .orElse(null));
                    return null;
                })
                .when(this.landing)
                .reserveFree(any(), any(), anyInt(), any());
        return new ParkingSearch(this.landing, UUID.randomUUID(), HALF);
    }

    private List<LandingQueue.Choice> free(List<Location> spots) {
        return spots.stream()
                .map(spot -> new LandingQueue.Choice(spot, !this.taken.contains(spot)))
                .toList();
    }

    private List<Choice> twoPadsAndTheGround() {
        this.pads.addAll(List.of(at(0, 64, 0), at(20, 64, 0)));
        List<Choice> choices = new ArrayList<>(this.places.pads(at(0, 90, 0), ParkingOffer.PAD_NEAR));
        choices.addAll(this.places.ground(at(0, 64, 30), HALF));
        return choices;
    }

    private Place look(List<Choice> choices) {
        Place[] found = new Place[1];
        search().look(choices, place -> found[0] = place);
        assertNotNull(found[0], "no answer");
        return found[0];
    }

    private @Nullable Berth reserve(List<Choice> choices) {
        List<@Nullable Berth> found = new ArrayList<>();
        search().reserve(choices, found::add);
        assertEquals(1, found.size());
        return found.getFirst();
    }

    @Test
    void aTakenPadLeadsToTheNextOneAndThenToTheGround() {
        List<Choice> choices = twoPadsAndTheGround();
        assertEquals(Place.PAD, look(choices));
        this.taken.add(at(0, 64, 0));
        assertEquals(Place.PAD, look(choices));
        assertEquals(at(20, 64, 0), reserve(choices).place());
        assertEquals(Place.GROUND, look(choices), "the second pad is reserved");
        assertEquals(at(0, 64, 30), reserve(choices).place());
    }

    @Test
    void twoShipsNeverGetTheSamePad() {
        List<Choice> choices = twoPadsAndTheGround();
        Berth first = reserve(choices);
        Berth second = reserve(choices);
        assertEquals(at(0, 64, 0), first.place());
        assertEquals(at(20, 64, 0), second.place());
        first.release();
        assertEquals(at(0, 64, 0), reserve(choices).place());
    }

    @Test
    void lookingTakesNothing() {
        List<Choice> choices = twoPadsAndTheGround();
        look(choices);
        look(choices);
        assertEquals(at(0, 64, 0), reserve(choices).place());
    }

    @Test
    void withoutAPlaceThereIsNothing() {
        assertEquals(Place.NONE, look(List.of()));
        assertNull(reserve(List.of()));
        this.pads.add(at(0, 64, 0));
        this.taken.add(at(0, 64, 0));
        List<Choice> choices = this.places.pads(at(0, 90, 0), ParkingOffer.PAD_NEAR);
        assertEquals(Place.NONE, look(choices));
        assertNull(reserve(choices));
        assertFalse(this.queue.holds(UUID.randomUUID()));
    }
    // endregion
}
