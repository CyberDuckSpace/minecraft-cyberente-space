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
package de.datenente.cyberente.space.gravity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.function.Consumer;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.BlockDisplay;
import org.junit.jupiter.api.Test;

class GravityBeamTest {

    /** It once pointed past the player, because it was turned like what it held. */
    @Test
    void theBeamIsNotTurnedWithWhatItHolds() {
        World world = mock(World.class);
        BlockDisplay display = mock(BlockDisplay.class);
        when(world.spawn(any(Location.class), eq(BlockDisplay.class), any(Consumer.class)))
                .thenReturn(display);
        Location middle = new Location(world, 3, 65, 4, 135, 20);
        Location eye = new Location(world, 0, 65, 0, -40, 0);
        GravityBeam beam = new GravityBeam(middle, eye, false);
        verify(world).spawn(argThat(GravityBeamTest::isUnturned), eq(BlockDisplay.class), any(Consumer.class));
        beam.show(middle, eye);
        verify(display).teleport((Location) argThat(GravityBeamTest::isUnturned));
        assertEquals(135, middle.getYaw(), "the place itself stays");
    }

    private static boolean isUnturned(Location place) {
        return place.getYaw() == 0 && place.getPitch() == 0 && place.getX() == 3;
    }
}
