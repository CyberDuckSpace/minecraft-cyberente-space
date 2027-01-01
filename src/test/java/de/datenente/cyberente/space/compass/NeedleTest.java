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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;

import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.World;
import org.junit.jupiter.api.Test;

class NeedleTest {

    private final World world = mock(World.class);

    private final Location home = new Location(this.world, -40, 70, 12);

    private static Destination to(Location place) {
        return new Destination(Component.text("x"), place, 10, "/x", () -> true);
    }

    @Test
    void itPointsToTheDestinationInTheSameWorld() {
        Location base = new Location(this.world, 300, 70, -20);
        assertEquals(base, Needle.target(this.world, to(base), this.home));
        assertEquals(base, Needle.target(this.world, to(base), null));
    }

    @Test
    void otherwiseItPointsToTheMainBase() {
        Location elsewhere = new Location(mock(World.class), 300, 0, 0);
        assertEquals(this.home, Needle.target(this.world, to(elsewhere), this.home));
        assertEquals(this.home, Needle.target(this.world, null, this.home));
    }

    @Test
    void withoutBothThereIsNothingToShow() {
        assertNull(Needle.target(this.world, null, null));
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
