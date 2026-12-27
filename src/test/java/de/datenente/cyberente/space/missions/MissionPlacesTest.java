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

import java.util.UUID;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.event.world.WorldUnloadEvent;
import org.junit.jupiter.api.Test;

class MissionPlacesTest {

    private final MissionPlaces places = new MissionPlaces();

    private static World world(int id) {
        World world = mock();
        when(world.getUID()).thenReturn(new UUID(0, id));
        return world;
    }

    private World found(World here) {
        return this.places
                .find(here, MissionArea.WILDERNESS, "seed")
                .map(Location::getWorld)
                .orElse(null);
    }

    @Test
    void theOwnMoonFirstThenTheOneThatIsThere() {
        World earth = world(0);
        World moon = world(1);
        World secondMoon = world(2);
        assertFalse(this.places.areKnown());
        assertEquals(null, found(moon));

        this.places.add(new Location(moon, 0.5, 80, 0.5));
        this.places.add(new Location(secondMoon, 0.5, 80, 0.5));
        assertTrue(this.places.areKnown());
        assertEquals(secondMoon, found(secondMoon));
        assertEquals(moon, found(earth));

        this.places.onWorldUnload(new WorldUnloadEvent(moon));
        assertEquals(secondMoon, found(earth));
    }
}
