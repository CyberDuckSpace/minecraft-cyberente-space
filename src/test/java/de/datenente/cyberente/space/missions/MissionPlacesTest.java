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
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Difficulty;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.event.world.WorldUnloadEvent;
import org.junit.jupiter.api.Test;

class MissionPlacesTest {

    private final Set<Planet> on = EnumSet.allOf(Planet.class);
    private final Map<World, List<Location>> sideBases = new HashMap<>();
    private final MissionPlaces places =
            new MissionPlaces(this.on::contains, world -> this.sideBases.getOrDefault(world, List.of()));

    private static World world(int id) {
        World world = mock();
        when(world.getUID()).thenReturn(new UUID(0, id));
        return world;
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
