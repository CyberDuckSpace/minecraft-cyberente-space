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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.TaskHandle;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.TestModes;
import de.datenente.cyberente.warps.WarpCommand;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.player.PlayerRespawnEvent.RespawnReason;
import org.bukkit.plugin.Plugin;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

class LobbyRevivalTest {

    private final World main = mock(World.class);
    private final World moon = mock(World.class);
    private final World lobby = mock(World.class);
    private final Location spawn = new Location(this.lobby, 0.5, 101, 0.5);
    private final Location capsule = new Location(this.lobby, 4.5, 101, -20.5);
    private final Player player = mock(Player.class);
    private final Messages messages = mock(Messages.class);
    private final Plugin plugin = mock(Plugin.class);
    private final TaskScheduler scheduler = mock(TaskScheduler.class);
    private final LobbyBay bay = mock(LobbyBay.class);
    private boolean isHome = true;
    private boolean warps = true;
    private final LobbyHome home = new LobbyHome(this.plugin, this.scheduler, () -> this.isHome);
    private final Rebirth rebirth = mock(Rebirth.class);
    private final LobbyRevival revival = new LobbyRevival(
            this.scheduler, this.messages, this.home, this.bay, TestModes.space(), () -> this.warps, this.rebirth);
    private MockedStatic<Bukkit> bukkit;

    @BeforeEach
    void setUp() {
        this.bukkit = mockStatic(Bukkit.class);
        this.bukkit.when(Bukkit::getWorlds).thenReturn(List.of(this.main, this.moon, this.lobby));
        when(this.lobby.getGenerator()).thenReturn(new LobbyGenerator(block -> null));
        when(this.player.getWorld()).thenReturn(this.moon);
        when(this.moon.getName()).thenReturn("moon");
        when(this.lobby.getSpawnLocation()).thenAnswer(call -> new Location(this.lobby, 0, 101, 0));
        when(this.bay.arrival(this.lobby)).thenReturn(Optional.of(this.capsule));
        when(this.player.hasPermission(WarpCommand.PERMISSION)).thenReturn(true);
        when(this.scheduler.runOnLater(any(), any(), any(), anyLong())).thenAnswer(call -> {
            call.<Runnable>getArgument(1).run();
            return mock(TaskHandle.class);
        });
    }

    @AfterEach
    void tearDown() {
        this.bukkit.close();
    }

    /** Where the game would put the player, and why. */
    private Location respawns(World world, boolean bed, boolean anchor, RespawnReason reason) {
        PlayerRespawnEvent event =
                new PlayerRespawnEvent(this.player, new Location(world, 5, 64, 5), bed, anchor, false, reason);
        this.revival.onRespawn(event);
        return event.getRespawnLocation();
    }

    @Test
    void everyDeathLeadsToTheBayAlsoWithABedOrAnAnchor() {
        for (World world : List.of(this.main, this.moon, this.lobby)) {
            assertEquals(this.capsule, respawns(world, false, false, RespawnReason.DEATH));
            assertEquals(this.capsule, respawns(world, true, false, RespawnReason.DEATH));
            assertEquals(this.capsule, respawns(world, false, true, RespawnReason.PLUGIN));
        }
    }

    @Test
    void withoutABayTheySpawnInTheHall() {
        when(this.bay.arrival(this.lobby)).thenReturn(Optional.empty());
        assertEquals(this.spawn, respawns(this.moon, true, false, RespawnReason.DEATH));
        verify(this.messages).send(this.player, "space-station.revived-warp");
    }

    @Test
    void theWayBackFromTheEndIsNoDeath() {
        assertEquals(
                this.main,
                respawns(this.main, true, false, RespawnReason.END_PORTAL).getWorld());
        assertEquals(
                this.moon,
                respawns(this.moon, false, true, RespawnReason.END_PORTAL).getWorld());
        assertEquals(this.spawn, respawns(this.main, false, false, RespawnReason.END_PORTAL));
        verify(this.messages, never()).send(any(), any());
    }

    @Test
    void theGreetingNamesWarpsOnlyToThoseWhoHaveThem() {
        respawns(this.moon, false, false, RespawnReason.DEATH);
        verify(this.messages).send(this.player, "space-station.revived-warp");
        this.warps = false;
        respawns(this.moon, false, false, RespawnReason.DEATH);
        verify(this.messages).send(this.player, "space-station.revived");
    }

    @Test
    void inAMainWorldWithTheStationNobodyWakesUpOnItsRoof() {
        this.isHome = false;
        assertEquals(this.spawn, respawns(this.lobby, false, false, RespawnReason.DEATH));
        Location bed = new Location(this.lobby, 5, 64, 5);
        assertEquals(bed, respawns(this.lobby, true, false, RespawnReason.DEATH));
        verify(this.messages, never()).send(any(), any());
    }

    @Test
    void onFoliaTheyFollowIntoTheBay() {
        when(this.scheduler.runAt(any(), any())).thenAnswer(call -> {
            call.<Runnable>getArgument(1).run();
            return mock(TaskHandle.class);
        });
        when(this.scheduler.runOn(any(), any(), any())).thenAnswer(call -> {
            call.<Runnable>getArgument(1).run();
            return mock(TaskHandle.class);
        });
        when(this.player.teleportAsync(this.capsule)).thenReturn(CompletableFuture.completedFuture(true));
        this.revival.follow(this.player, this.moon);
        verify(this.player).teleportAsync(this.capsule);
        verify(this.rebirth).start(this.player);
        verify(this.messages).send(this.player, "space-station.revived-warp");
    }

    @Test
    void switchedOffOrWithoutALobbyEverythingIsAsBefore() {
        this.isHome = false;
        assertEquals(
                this.main,
                respawns(this.main, false, false, RespawnReason.DEATH).getWorld());
        this.isHome = true;
        this.bukkit.when(Bukkit::getWorlds).thenReturn(List.of(this.main, this.moon));
        assertEquals(
                this.moon, respawns(this.moon, true, false, RespawnReason.DEATH).getWorld());
        verify(this.messages, never()).send(any(), any());
    }
}
