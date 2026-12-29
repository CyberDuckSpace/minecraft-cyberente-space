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
package de.datenente.cyberente.space.compass;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.World;
import org.junit.jupiter.api.Test;

class NeedleTest {

    private final World world = mock(World.class);

    private Location at(double x, double z, float yaw) {
        return new Location(this.world, x, 70, z, yaw, 0f);
    }

    private static Destination to(Location place) {
        return new Destination(Component.text("x"), place, 10, "/x", () -> true);
    }

    @Test
    void itPointsToTheDestinationInTheSameWorld() {
        Location base = at(300, -20, 0);
        assertEquals(base, Needle.target(at(0, 0, 90), to(base)));
    }

    @Test
    void otherwiseItPointsWhereTheVehicleGoes() {
        Location elsewhere = new Location(mock(World.class), 300, 0, 0);
        // Yaw 90 is west
        Location west = Needle.target(at(0, 0, 90), to(elsewhere));
        assertEquals(this.world, west.getWorld());
        assertEquals(-Needle.AHEAD, west.getX(), 1);
        assertEquals(0, west.getZ(), 1);
        assertTrue(Needle.target(at(0, 0, 180), null).getZ() < 0, "north");
    }

    /** Every new place is an item for the client. */
    @Test
    void itOnlyMovesWhenTheDriverCanSeeIt() {
        Location before = Needle.target(at(100, 100, 45), null);
        assertEquals(before, Needle.target(at(180, 40, 47), null));
        assertNotEquals(before, Needle.target(at(100, 100, 60), null));
    }

    @Test
    void theWordsMatchTheNeedle() {
        assertEquals(Direction.NORTH, Direction.of(0, -10));
        assertEquals(Direction.NORTH_EAST, Direction.of(10, -10));
        assertEquals(Direction.EAST, Direction.of(10, 0));
        assertEquals(Direction.SOUTH, Direction.of(1, 10));
        assertEquals(Direction.WEST, Direction.of(-10, 0));
        assertEquals(Direction.NORTH_WEST, Direction.of(-10, -9));
        assertEquals(Direction.SOUTH, Direction.ofYaw(0));
        assertEquals(Direction.WEST, Direction.ofYaw(90));
        assertEquals(Direction.EAST, Direction.ofYaw(-90));
        assertEquals(Direction.NORTH, Direction.ofYaw(179));
    }
}
