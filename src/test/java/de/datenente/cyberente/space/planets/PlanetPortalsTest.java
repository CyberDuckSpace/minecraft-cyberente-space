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
package de.datenente.cyberente.space.planets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.missions.Planet;
import de.datenente.cyberente.space.moon.terrain.MoonGenerator;
import de.datenente.cyberente.travel.TravelFade;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.PortalType;
import org.bukkit.World;
import org.bukkit.entity.Cow;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityPortalEnterEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.player.PlayerRespawnEvent.RespawnReason;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

/** Nobody gets from the new worlds into the old ones, or the other way round. */
class PlanetPortalsTest {

    private final World main = old("overworld");
    private final World oldNether = old("the_nether");
    private final World oldEnd = old("the_end");
    private final World moon = world("moon");
    private final World earth = planet(Planet.EARTH);
    private final World nether = planet(Planet.NETHER);
    private final World end = planet(Planet.END);

    private final PlanetStation onEarth = station(Planet.EARTH, this.earth);
    private final PlanetStation inNether = station(Planet.NETHER, this.nether);
    private final PlanetStation inEnd = station(Planet.END, this.end);

    private final Player player = mock();
    private final TaskScheduler scheduler = mock();
    private final Messages messages = mock();
    private final TravelFade fade = mock();
    private final PlanetPortals portals = new PlanetPortals(
            this.scheduler, this.messages, this.fade, List.of(this.onEarth, this.inNether, this.inEnd));
    private MockedStatic<Bukkit> bukkit;

    private static World world(String name) {
        World world = mock();
        when(world.getKey()).thenReturn(NamespacedKey.minecraft(name));
        when(world.getSpawnLocation()).thenAnswer(call -> new Location(world, 0, 70, 0));
        return world;
    }

    private static World old(String name) {
        return world(name);
    }

    private static World planet(Planet planet) {
        World world = world(planet.id());
        when(world.getGenerator()).thenReturn(new PlanetGenerator(planet.name()));
        return world;
    }

    private static Location arrival(World world) {
        return new Location(world, 0.5, 65, 4.5);
    }

    private static Location portal(World world) {
        return new Location(world, 0.5, 65, -10.5);
    }

    private static PlanetStation station(Planet planet, World world) {
        PlanetStation station = mock();
        when(station.planet()).thenReturn(planet);
        when(station.world()).thenReturn(Optional.of(world));
        when(station.arrival(world)).thenReturn(Optional.of(arrival(world)));
        when(station.portal(world)).thenReturn(planet == Planet.END ? Optional.empty() : Optional.of(portal(world)));
        return station;
    }

    @BeforeEach
    void setUp() {
        this.bukkit = mockStatic(Bukkit.class);
        this.bukkit.when(Bukkit::getWorlds).thenReturn(List.of(this.main, this.oldNether, this.oldEnd));
        when(this.moon.getGenerator()).thenReturn(mock(MoonGenerator.class));
        when(this.player.getUniqueId()).thenReturn(UUID.randomUUID());
        when(this.fade.depart(any(), any(), any())).thenReturn(new CompletableFuture<>());
    }

    @AfterEach
    void tearDown() {
        this.bukkit.close();
    }

    // region Portals
    private boolean isStopped(Entity entity, World world, PortalType type) {
        when(entity.getWorld()).thenReturn(world);
        EntityPortalEnterEvent event = new EntityPortalEnterEvent(entity, new Location(world, 0, 65, 0), type);
        this.portals.onEnter(event);
        return event.isCancelled();
    }

    @Test
    void theNewWorldsLeadToEachOther() {
        assertEquals(Optional.of(portal(this.nether)), this.portals.target(this.earth, PortalType.NETHER));
        assertEquals(Optional.of(portal(this.earth)), this.portals.target(this.nether, PortalType.NETHER));
        assertEquals(Optional.of(arrival(this.end)), this.portals.target(this.earth, PortalType.ENDER));
        assertEquals(Optional.of(arrival(this.earth)), this.portals.target(this.end, PortalType.ENDER));
    }

    @Test
    void theGameNeverDecidesInTheNewWorlds() {
        for (World world : List.of(this.earth, this.nether, this.end)) {
            for (PortalType type : List.of(PortalType.NETHER, PortalType.ENDER)) {
                assertTrue(isStopped(this.player, world, type), world + " " + type);
                assertTrue(isStopped(mock(Cow.class), world, type), "an animal gets through");
            }
            assertFalse(isStopped(this.player, world, PortalType.END_GATEWAY), "it stays in its world");
        }
        // The event comes in each tick
        verify(this.fade, times(1)).depart(eq(this.player), any(), any());
    }

    @Test
    void theOldPortalsAreLeftAlone() {
        for (World world : List.of(this.main, this.oldNether, this.oldEnd, this.moon)) {
            assertFalse(isStopped(this.player, world, PortalType.NETHER));
            assertFalse(isStopped(this.player, world, PortalType.ENDER));
        }
        verify(this.fade, never()).depart(any(), any(), any());
    }

    @Test
    void aPortalToNowhereSaysSoOnce() {
        when(this.inNether.world()).thenReturn(Optional.empty());
        assertTrue(isStopped(this.player, this.earth, PortalType.NETHER));
        assertTrue(isStopped(this.player, this.earth, PortalType.NETHER));
        verify(this.messages, times(1)).send(this.player, "planet.portal-closed");
        verify(this.fade, never()).depart(any(), any(), any());
    }
    // endregion

    // region Deaths
    private Location respawns(World died, World target, boolean bed) {
        when(this.player.getWorld()).thenReturn(died);
        PlayerRespawnEvent event = new PlayerRespawnEvent(
                this.player, new Location(target, 5, 64, 5), bed, false, false, RespawnReason.DEATH);
        this.portals.onRespawn(event);
        return event.getRespawnLocation();
    }

    @Test
    void whoDiesInANewWorldComesBackOnTheEarth() {
        for (World world : List.of(this.earth, this.nether, this.end)) {
            assertEquals(arrival(this.earth), respawns(world, this.main, false));
            assertEquals(arrival(this.earth), respawns(world, this.main, true), "a bed in the old world");
            assertEquals(this.moon, respawns(world, this.moon, true).getWorld(), "a bed on the moon");
        }
    }

    @Test
    void withoutAnEarthItIsTheStationOfTheWorld() {
        when(this.onEarth.world()).thenReturn(Optional.empty());
        assertEquals(arrival(this.end), respawns(this.end, this.main, false));
        when(this.inEnd.arrival(this.end)).thenReturn(Optional.empty());
        assertEquals(this.end, respawns(this.end, this.main, false).getWorld());
    }

    @Test
    void whoDiesInAnOldWorldStaysThere() {
        for (World world : List.of(this.main, this.oldNether, this.oldEnd)) {
            assertEquals(this.main, respawns(world, this.earth, true).getWorld(), "a bed on the new earth");
            assertEquals(5, respawns(world, this.main, true).getX(), "its own bed");
        }
        assertEquals(5, respawns(this.moon, this.earth, true).getX());
    }
    // endregion
}
