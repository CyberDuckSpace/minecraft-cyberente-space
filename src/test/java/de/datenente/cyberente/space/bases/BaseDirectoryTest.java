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
package de.datenente.cyberente.space.bases;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.bases.own.OwnBases;
import de.datenente.cyberente.space.build.PlacedThings;
import de.datenente.cyberente.space.moon.station.LandingPads;
import de.datenente.cyberente.space.moon.station.MoonStation;
import de.datenente.cyberente.space.moon.station.Runways;
import de.datenente.cyberente.space.moon.station.StationZone;
import de.datenente.cyberente.space.moon.station.Turn;
import de.datenente.cyberente.space.moon.terrain.MoonGenerator;
import java.util.List;
import java.util.UUID;
import java.util.logging.Logger;
import java.util.stream.Stream;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class BaseDirectoryTest {

    private static final SmallBase AURORA = new SmallBase(
            BaseKind.SIDE, "Aurora", BaseLayout.CABIN, Turn.ALL.getFirst(), 700, 80, -300, 1L, true, false, true);
    private static final SmallBase UNFINISHED = new SmallBase(
            BaseKind.SIDE, "Selene", BaseLayout.DOME, Turn.ALL.getFirst(), 1500, 80, -300, 1L, false, false, false);

    private final World world = mock();
    private final BaseRegistry registry = mock();
    private final Messages messages = mock();
    private final BaseDirectory directory = new BaseDirectory(
            this.messages,
            this.registry,
            mock(MoonStation.class),
            mock(LandingPads.class),
            List.of(),
            mock(Runways.class),
            new OwnBases(Logger.getAnonymousLogger()),
            mock(StationZone.class),
            new PlacedThings(mock()));

    @BeforeEach
    void bases() {
        when(this.world.getGenerator()).thenReturn(mock(MoonGenerator.class));
        when(this.registry.sideBases(this.world)).thenAnswer(call -> Stream.of(AURORA, UNFINISHED));
        when(this.messages.text(eq("base.side"), any(Object[].class)))
                .thenAnswer(call -> Component.text("Nebenbasis " + call.getArgument(1)));
    }

    @Test
    void finishedSideBasesHaveNameWorldAndPlace() {
        List<OfficialBase> bases = this.directory.sideBases(this.world);
        assertEquals(1, bases.size());
        OfficialBase base = bases.getFirst();
        assertEquals("base_aurora", base.id());
        assertEquals(Component.text("Nebenbasis Aurora"), base.name());
        assertEquals(OfficialBase.Kind.SIDE, base.kind());
        assertEquals(this.world, base.place().getWorld());
        assertTrue(Math.abs(base.place().getX() - AURORA.x()) < BasePlan.RADIUS);
        assertEquals(81, base.place().getBlockY());
        assertFalse(base.isFound());
    }

    @Test
    void theirPadLiesInFrontOfTheDoor() {
        Airfield airfield =
                this.directory.airfield(this.directory.sideBases(this.world).getFirst());
        assertTrue(airfield.runway().isEmpty());
        Location pad = airfield.pads().getFirst();
        Location door = this.directory.sideBases(this.world).getFirst().place();
        assertEquals(door.getBlockZ(), pad.getBlockZ());
        assertEquals(81, pad.getBlockY());
        assertTrue(pad.getX() > door.getX() + SmallPad.RADIUS, pad.toString());
    }

    /** For the parking help: a base that is still built has no pad yet. */
    @Test
    void aWorldKnowsThePadsOfItsFinishedBases() {
        when(this.world.getUID()).thenReturn(new UUID(0, 1));
        List<Location> pads = this.directory.pads(this.world);
        assertEquals(1, pads.size());
        assertEquals(81, pads.getFirst().getBlockY());
    }

    @Test
    void otherWorldsHaveNone() {
        assertEquals(List.of(), this.directory.sideBases(mock(World.class)));
        Block block = mock();
        when(block.getWorld()).thenReturn(mock(World.class));
        assertTrue(this.directory.sideBaseAt(block).isEmpty());
    }

    /** For things that players still have in the storage of a world that is gone. */
    @Test
    void theNameFollowsFromTheId() {
        assertEquals(Component.text("Nebenbasis Aurora"), this.directory.nameOf("base_aurora"));
        assertEquals(Component.text("Nebenbasis Tycho 2"), this.directory.nameOf("base_tycho_2"));
        assertTrue(BaseDirectory.isSideBase("base_tycho_2"));
        assertFalse(BaseDirectory.isSideBase("minecraft:moon"));
    }

    @Test
    void savingKeepsEverythingElse() {
        SmallBase found = AURORA.found();
        assertTrue(found.isFound() && found.isDone() && found.isAt(AURORA));
        assertTrue(UNFINISHED.done().isDone() && !UNFINISHED.done().isFound());
        assertEquals("aurora", found.id());
    }
}
