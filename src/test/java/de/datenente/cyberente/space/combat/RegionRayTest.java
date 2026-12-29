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
package de.datenente.cyberente.space.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Interaction;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

/** Folia: nothing behind the border of the region may even be asked for. */
class RegionRayTest {

    private static final Vector EAST = new Vector(1, 0, 0);

    private final World world = mock();
    private final Location eye = new Location(this.world, 8, 64, 8);
    private final MockedStatic<Bukkit> server = mockStatic(Bukkit.class);

    /** The first chunk of another region. */
    private int border = Integer.MAX_VALUE;

    private double asked;

    @BeforeEach
    void prepare() {
        when(this.world.isChunkLoaded(anyInt(), anyInt())).thenReturn(true);
        this.server
                .when(() -> Bukkit.isOwnedByCurrentRegion(eq(this.world), anyInt(), anyInt()))
                .thenAnswer(call -> call.<Integer>getArgument(1) < this.border);
        when(this.world.rayTrace(any(Location.class), any(), anyDouble(), any(), anyBoolean(), anyDouble(), any()))
                .thenAnswer(call -> {
                    Location start = call.getArgument(0);
                    this.asked = Math.max(this.asked, start.getX() + call.<Double>getArgument(2));
                    return null;
                });
    }

    @AfterEach
    void close() {
        this.server.close();
    }

    private double end(double range) {
        return RegionRay.cast(this.eye, EAST, range, 0.15, entity -> true).end().getX();
    }

    @Test
    void itReachesAsFarAsItShould() {
        assertEquals(88, end(80), 1e-9);
        assertEquals(88, this.asked, 1e-9);
        assertEquals(23.5, end(15.5), 1e-9);
    }

    @Test
    void itEndsAtTheBorderOfTheRegion() {
        this.border = 2;
        double end = end(80);
        assertTrue(end > 24 && end < 32, "it ends at " + end);
        assertTrue(this.asked < 32, "it asked for " + this.asked);
        this.border = 0;
        assertEquals(8, end(80), "not even the first step");
    }

    @Test
    void whatIsFoundFarAwayIsTheEnd() {
        Interaction box = mock();
        when(this.world.rayTrace(any(Location.class), any(), anyDouble(), any(), anyBoolean(), anyDouble(), any()))
                .thenAnswer(call -> call.<Location>getArgument(0).getX() < 36
                        ? null
                        : new RayTraceResult(new Vector(37, 64, 8), box));
        assertEquals(
                box, RegionRay.find(this.eye, EAST, 32, 0.3, entity -> true).orElseThrow());
        assertEquals(37, end(80));
        assertTrue(RegionRay.find(this.eye, EAST, 20, 0.3, entity -> true).isEmpty());
    }
}
