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
package de.datenente.cyberente.space.town.residents;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import de.datenente.cyberente.space.moon.station.BlockPos;
import de.datenente.cyberente.space.town.TownPlace;
import de.datenente.cyberente.space.town.residents.Footing.Level;
import java.util.Optional;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.util.Vector;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

/** The town of {@link SmallTown} in a world: its water is 0.77 high, everything else 1. */
class DuckWalkTest {

    private final World world = mock(World.class);
    private final Routes routes = new Routes(SmallTown.LAYOUT);
    private MockedStatic<Bukkit> server;
    private Location start;
    private DuckWalk walk;

    @BeforeEach
    void setUp() {
        UUID id = UUID.randomUUID();
        when(this.world.getUID()).thenReturn(id);
        this.server = Mockito.mockStatic(Bukkit.class);
        this.server.when(() -> Bukkit.getWorld(id)).thenReturn(this.world);
        TownPlace town = new TownPlace(id, new BlockPos(0, 0, 0), SmallTown.LAYOUT);
        this.start = new Location(this.world, 0.5, 1, 0.5);
        this.walk = new DuckWalk(
                town,
                this.routes,
                this.routes.spot("a").orElseThrow(),
                this.start,
                DuckWalk.STROLL,
                (place, near) -> Optional.of(isWater(place) ? new Level(0.77, true) : new Level(1, false)));
    }

    @AfterEach
    void tearDown() {
        this.server.close();
    }

    private static boolean isWater(Location place) {
        return place.getZ() < 1 && place.getX() > 1 && place.getX() < 10;
    }

    /** @return how many steps it took */
    private int walk() {
        int steps = 0;
        while (this.walk.isOnTheWay()) {
            Vector before = this.walk.position();
            this.walk.step();
            this.walk.settle(this.start);
            assertTrue(before.distance(this.walk.position()) < 0.4, "a jump");
            assertTrue(++steps < 1000, "never arrives");
        }
        return steps;
    }

    @Test
    void itGoesAlongTheWaysAndArrivesExactly() {
        assertTrue(this.walk.goTo(this.routes.spot("jetty").orElseThrow(), Routes.EVERYWHERE));
        // 14 blocks
        assertEquals(14 / (DuckWalk.STROLL * DuckWalk.STEP_TICKS), walk(), 3);
        assertEquals("jetty", this.walk.reached());
        assertEquals(new Vector(10.5, 1, 0.5), this.walk.position());
    }

    @Test
    void inTheWaterItSwims() {
        assertTrue(this.walk.goTo(this.routes.spot("swim").orElseThrow(), Routes.EVERYWHERE));
        assertFalse(this.walk.swims());
        walk();
        assertTrue(this.walk.swims());
        assertEquals(0.77, this.walk.position().getY(), 0.001);
    }

    @Test
    void itTurnsBackOrStopsAtTheNextSpot() {
        this.walk.goTo(this.routes.spot("jetty").orElseThrow(), Routes.ON_FOOT);
        this.walk.stopSoon();
        walk();
        assertEquals("b", this.walk.reached());
        this.walk.goTo(this.routes.spot("jetty").orElseThrow(), Routes.ON_FOOT);
        this.walk.step();
        this.walk.turnBack();
        walk();
        assertEquals("b", this.walk.reached());
        assertEquals(new Vector(0.5, 1, 2.5), this.walk.position());
    }

    @Test
    void withoutAWayItStays() {
        assertFalse(this.walk.goTo(this.routes.spot("far").orElseThrow(), Routes.EVERYWHERE));
        assertFalse(this.walk.isOnTheWay());
    }
}
