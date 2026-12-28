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
package de.datenente.cyberente.space.lobby;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.destroystokyo.paper.profile.PlayerProfile;
import de.datenente.cyberente.scheduler.TaskHandle;
import de.datenente.cyberente.scheduler.TaskScheduler;
import io.papermc.paper.connection.PlayerConfigurationConnection;
import io.papermc.paper.event.player.AsyncPlayerSpawnLocationEvent;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Logger;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.player.PlayerTeleportEvent.TeleportCause;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;

class LobbyHomeTest {

    private final World main = mock(World.class);
    private final World moon = mock(World.class);
    private final World lobby = mock(World.class);
    private final Location spawn = new Location(this.lobby, 0.5, 101, 0.5);
    private final TaskScheduler scheduler = mock(TaskScheduler.class);
    private final UUID id = UUID.randomUUID();
    private boolean enabled = true;
    private final LobbyHome home =
            new LobbyHome(Logger.getLogger(LobbyHomeTest.class.getName()), this.scheduler, () -> this.enabled);
    private MockedStatic<Bukkit> bukkit;

    @BeforeEach
    void setUp() {
        this.bukkit = mockStatic(Bukkit.class);
        this.bukkit.when(Bukkit::getWorlds).thenReturn(List.of(this.main, this.moon, this.lobby));
        when(this.lobby.getGenerator()).thenReturn(new LobbyGenerator(block -> null));
        when(this.lobby.getSpawnLocation()).thenAnswer(call -> new Location(this.lobby, 0, 101, 0));
        // Tasks run at once
        when(this.scheduler.runGlobal(any())).thenAnswer(call -> {
            call.<Runnable>getArgument(0).run();
            return mock(TaskHandle.class);
        });
        when(this.scheduler.runOn(any(), any(), any())).thenAnswer(call -> {
            call.<Runnable>getArgument(1).run();
            return mock(TaskHandle.class);
        });
        when(this.scheduler.runAt(any(), any())).thenAnswer(call -> {
            call.<Runnable>getArgument(1).run();
            return mock(TaskHandle.class);
        });
        when(this.scheduler.runOnLater(any(), any(), any(), anyLong())).thenAnswer(call -> {
            call.<Runnable>getArgument(1).run();
            return mock(TaskHandle.class);
        });
    }

    @AfterEach
    void tearDown() {
        this.bukkit.close();
    }

    private Location joins(Location last, boolean first) {
        PlayerConfigurationConnection connection = mock(PlayerConfigurationConnection.class);
        PlayerProfile profile = mock(PlayerProfile.class);
        when(profile.getId()).thenReturn(this.id);
        when(connection.getProfile()).thenReturn(profile);
        AsyncPlayerSpawnLocationEvent event = new AsyncPlayerSpawnLocationEvent(connection, last, first);
        this.home.onSpawnLocation(event);
        return event.getSpawnLocation();
    }

    private Location respawns(World world, boolean bed, boolean anchor) {
        PlayerRespawnEvent event = new PlayerRespawnEvent(
                mock(Player.class),
                new Location(world, 5, 64, 5),
                bed,
                anchor,
                false,
                PlayerRespawnEvent.RespawnReason.DEATH);
        this.home.onRespawn(event);
        return event.getRespawnLocation();
    }

    @Test
    void whoWouldJoinInTheMainWorldJoinsInTheLobby() {
        assertEquals(this.spawn, joins(new Location(this.main, 5, 64, 5), true));
        assertEquals(this.spawn, joins(new Location(this.main, 5, 64, 5), false));
        Location moon = new Location(this.moon, 5, 64, 5);
        assertEquals(moon, joins(moon, false));
    }

    @Test
    void onlyABedOrAnAnchorLeadsIntoTheMainWorld() {
        assertEquals(this.spawn, respawns(this.main, false, false));
        assertEquals(this.main, respawns(this.main, true, false).getWorld());
        assertEquals(this.moon, respawns(this.moon, false, true).getWorld());
        assertEquals(this.moon, respawns(this.moon, false, false).getWorld());
    }

    @Test
    void withoutALobbyEverythingIsAsBefore() {
        this.bukkit.when(Bukkit::getWorlds).thenReturn(List.of(this.main, this.moon));
        assertEquals(this.main, joins(new Location(this.main, 5, 64, 5), true).getWorld());
        assertEquals(this.main, respawns(this.main, false, false).getWorld());
        assertTrue(this.home.world().isEmpty());
        assertFalse(this.home.isHidden(this.main));
    }

    @Test
    void switchedOffEverythingIsAsBefore() {
        assertTrue(this.home.isHidden(this.main));
        assertFalse(this.home.isHidden(this.moon));
        this.enabled = false;
        assertFalse(this.home.isHidden(this.main));
        assertEquals(this.main, joins(new Location(this.main, 5, 64, 5), true).getWorld());
    }

    @Test
    void aLobbyAsMainWorldIsNotHidden() {
        this.bukkit.when(Bukkit::getWorlds).thenReturn(List.of(this.lobby, this.moon));
        assertFalse(this.home.isHidden(this.lobby));
        assertEquals(this.lobby, this.home.world().orElseThrow());
    }

    @Test
    void theHorseGoesBackToTheMainWorldAndItsRiderToTheLobby() {
        Location last = new Location(this.main, 500, 64, 500);
        joins(last, false);
        Player player = mock(Player.class);
        Entity horse = mock(Entity.class);
        Location there = new Location(this.lobby, 500, 64, 500);
        when(horse.getLocation()).thenReturn(there);
        when(horse.teleportAsync(any(Location.class), any(), any()))
                .thenReturn(CompletableFuture.completedFuture(true));
        CompletableFuture<Chunk> loaded = new CompletableFuture<>();
        when(this.lobby.getChunkAtAsync(there)).thenReturn(loaded);
        when(player.getUniqueId()).thenReturn(this.id);
        when(player.getVehicle()).thenReturn(horse);
        when(player.getWorld()).thenReturn(this.lobby);
        PlayerJoinEvent join = mock(PlayerJoinEvent.class);
        when(join.getPlayer()).thenReturn(player);

        this.home.onJoin(join);
        verify(horse, never()).teleportAsync(any(Location.class), any(), any());
        loaded.complete(mock(Chunk.class));

        ArgumentCaptor<Location> back = ArgumentCaptor.forClass(Location.class);
        verify(horse).teleportAsync(back.capture(), any(), any());
        assertEquals(last, back.getValue());
        verify(player).leaveVehicle();
        verify(player).teleportAsync(this.spawn, TeleportCause.PLUGIN);
    }

    @Test
    void whoComesFromTheMoonKeepsTheHorse() {
        joins(new Location(this.moon, 5, 64, 5), false);
        Player player = mock(Player.class);
        when(player.getUniqueId()).thenReturn(this.id);
        PlayerJoinEvent join = mock(PlayerJoinEvent.class);
        when(join.getPlayer()).thenReturn(player);
        this.home.onJoin(join);
        verify(player, never()).leaveVehicle();
    }
}
