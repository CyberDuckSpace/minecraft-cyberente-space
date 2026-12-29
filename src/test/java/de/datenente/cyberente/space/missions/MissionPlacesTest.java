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
package de.datenente.cyberente.space.missions;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import de.datenente.cyberente.space.moon.terrain.MoonGenerator;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Predicate;
import org.bukkit.Chunk;
import org.bukkit.Difficulty;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.WorldBorder;
import org.bukkit.block.Block;
import org.bukkit.event.world.WorldUnloadEvent;
import org.junit.jupiter.api.Test;

class MissionPlacesTest {

    private final Set<Planet> on = EnumSet.allOf(Planet.class);
    private final Map<World, List<Location>> sideBases = new HashMap<>();
    private Predicate<Block> isProtected = block -> false;
    private final MissionPlaces places = new MissionPlaces(
            this.on::contains,
            world -> this.sideBases.getOrDefault(world, List.of()),
            block -> this.isProtected.test(block));

    private static World world(int id) {
        World world = mock();
        when(world.getUID()).thenReturn(new UUID(0, id));
        when(world.getBlockAt(anyInt(), anyInt(), anyInt())).thenAnswer(call -> {
            Block block = mock();
            when(block.getX()).thenReturn(call.getArgument(0));
            when(block.getZ()).thenReturn(call.getArgument(2));
            return block;
        });
        border(world, 60_000_000);
        return world;
    }

    private static void border(World world, double size) {
        WorldBorder border = mock();
        when(border.getCenter()).thenReturn(new Location(world, 0, 0, 0));
        when(border.getSize()).thenReturn(size);
        when(world.getWorldBorder()).thenReturn(border);
    }

    private static double distance(Location place) {
        return Math.hypot(place.getX(), place.getZ());
    }

    private World moon() {
        World moon = world(1);
        this.places.add(Planet.MOON, new Location(moon, 0.5, 80, 0.5));
        return moon;
    }

    private Location far(World moon, String seed) {
        return this.places
                .find(Planet.MOON, moon, MissionArea.OUTSKIRTS, new Distance(300, 1000), seed)
                .orElseThrow();
    }

    /** What players have built there: this many columns of a chunk. */
    private static void build(World moon, Location place, int columns) {
        Chunk chunk = mock();
        when(chunk.getX()).thenReturn(place.getBlockX() >> 4);
        when(chunk.getZ()).thenReturn(place.getBlockZ() >> 4);
        when(chunk.getWorld()).thenReturn(moon);
        when(moon.getChunkAt(any(Location.class))).thenReturn(chunk);
        when(moon.getGenerator()).thenReturn(mock(MoonGenerator.class));
        AtomicInteger left = new AtomicInteger(columns);
        when(moon.getHighestBlockAt(anyInt(), anyInt())).thenAnswer(call -> {
            Block block = mock();
            when(block.getType()).thenReturn(left.getAndDecrement() > 0 ? Material.OAK_PLANKS : Material.END_STONE);
            return block;
        });
    }

    @Test
    void aFarStageIsAsFarAsItSays() {
        World moon = moon();
        for (int stage = 0; stage < 200; stage++) {
            Location place = far(moon, "a/" + stage);
            assertTrue(distance(place) > 298 && distance(place) < 1002, place.toString());
            assertEquals(place, far(moon, "a/" + stage));
        }
    }

    @Test
    void aSmallWorldKeepsItsPlacesInside() {
        World moon = moon();
        border(moon, 600);
        for (int stage = 0; stage < 200; stage++) {
            Location place = far(moon, "a/" + stage);
            assertTrue(Math.abs(place.getX()) < 280 && Math.abs(place.getZ()) < 280, place.toString());
            assertTrue(distance(place) > 70, place.toString());
        }
    }

    @Test
    void noPlaceLiesInAProtectedZone() {
        World moon = moon();
        this.isProtected = block -> Math.floorMod(block.getX(), 200) < 100;
        for (int stage = 0; stage < 200; stage++) {
            assertTrue(Math.floorMod(far(moon, "a/" + stage).getBlockX(), 200) >= 100);
        }
        this.isProtected = block -> true;
        assertTrue(distance(far(moon, "a")) > 298, "there is always one");
    }

    @Test
    void whereSomebodyHasBuiltTheMissionGoesNextDoor() {
        World moon = moon();
        Location place = far(moon, "a");
        build(moon, place, 5);
        assertTrue(this.places.mayUse(place, () -> Optional.of(far(moon, "a"))), "a few torches");

        build(moon, place, 100);
        assertFalse(this.places.mayUse(place, () -> Optional.of(far(moon, "a"))));
        Location next = far(moon, "a");
        double moved = Math.hypot(next.getX() - place.getX(), next.getZ() - place.getZ());
        assertTrue(moved > 40 && moved < 140, next.toString());
        build(moon, place, 100);
        assertFalse(this.places.mayUse(place, () -> Optional.of(far(moon, "a"))), "also for the others of the party");
        build(moon, place, 100);
        assertTrue(this.places.mayUse(place, () -> Optional.of(place)), "a fixed place stays");
    }

    @Test
    void aBuiltPlaceBesideASideBaseIsLeftOut() {
        World moon = moon();
        this.sideBases.put(moon, List.of(new Location(moon, 700, 80, 0)));
        Location place = this.places.besideSideBase(Planet.MOON, moon, "seed").orElseThrow();
        build(moon, place, 100);
        assertFalse(this.places.mayUse(place, () -> this.places.besideSideBase(Planet.MOON, moon, "seed")));
        Location next = this.places.besideSideBase(Planet.MOON, moon, "seed").orElseThrow();
        assertTrue(Math.hypot(next.getX() - 700, next.getZ()) < 42, next.toString());
    }

    private World found(World here) {
        return this.places
                .find(Planet.MOON, here, MissionArea.WILDERNESS, "seed")
                .map(Location::getWorld)
                .orElse(null);
    }

    @Test
    void theOwnMoonFirstThenTheOneThatIsThere() {
        World earth = world(0);
        World moon = world(1);
        World secondMoon = world(2);
        assertFalse(this.places.areKnown(Planet.MOON));
        assertEquals(null, found(moon));

        this.places.add(Planet.MOON, new Location(moon, 0.5, 80, 0.5));
        this.places.add(Planet.MOON, new Location(secondMoon, 0.5, 80, 0.5));
        assertTrue(this.places.areKnown(Planet.MOON));
        assertEquals(secondMoon, found(secondMoon));
        assertEquals(moon, found(earth));

        this.places.onWorldUnload(new WorldUnloadEvent(moon));
        assertEquals(secondMoon, found(earth));
    }

    @Test
    void eachPlanetHasItsOwnStations() {
        World moon = world(1);
        World mars = world(2);
        when(mars.getDifficulty()).thenReturn(Difficulty.PEACEFUL);
        this.places.add(Planet.MOON, new Location(moon, 0.5, 80, 0.5));
        assertFalse(this.places.areKnown(Planet.MARS));
        this.places.add(Planet.MARS, new Location(mars, 0.5, 80, 0.5));
        assertTrue(this.places.areKnown(Planet.MARS));
        assertFalse(this.places.areDangerous(Planet.MARS));
        assertEquals(mars, this.places.station(Planet.MARS, moon).orElseThrow().getWorld());
        assertEquals(moon, found(mars));

        this.on.remove(Planet.MARS);
        assertFalse(this.places.areKnown(Planet.MARS));
    }

    @Test
    void aSideBaseIsATargetOnceThereIsOne() {
        World moon = world(1);
        this.places.add(Planet.MOON, new Location(moon, 0.5, 80, 0.5));
        assertFalse(this.places.areSideBasesKnown(Planet.MOON));
        assertTrue(this.places.besideSideBase(Planet.MOON, moon, "seed").isEmpty());

        List<Location> bases = List.of(
                new Location(moon, 700, 80, 0), new Location(moon, 0, 80, 900), new Location(moon, -800, 80, 0));
        this.sideBases.put(moon, bases);
        assertTrue(this.places.areSideBasesKnown(Planet.MOON));
        assertFalse(this.places.areSideBasesKnown(Planet.MARS));
        Set<Location> used = new HashSet<>();
        for (int step = 0; step < 50; step++) {
            Location place = this.places
                    .besideSideBase(Planet.MOON, moon, "seed " + step)
                    .orElseThrow();
            Location base = bases.stream()
                    .filter(known -> Math.hypot(place.getX() - known.getX(), place.getZ() - known.getZ()) < 42)
                    .findFirst()
                    .orElseThrow();
            assertTrue(Math.hypot(place.getX() - base.getX(), place.getZ() - base.getZ()) > 32, "not in the base");
            used.add(base);
        }
        assertEquals(3, used.size());

        Optional<Location> before = this.places.besideSideBase(Planet.MOON, moon, "seed");
        List<Location> more = new ArrayList<>(bases);
        more.add(new Location(moon, 5_000, 80, 0));
        this.sideBases.put(moon, more);
        assertEquals(before, this.places.besideSideBase(Planet.MOON, moon, "seed"), "it does not move");
    }
}
