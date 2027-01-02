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
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.build.BuildMode;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerTeleportEvent.TeleportCause;
import org.bukkit.util.BoundingBox;
import org.bukkit.util.Vector;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

/** The station is a plate of 11 x 11 blocks here. */
class LobbyFallsTest {

    private static final int HALF = 5;

    private final World lobby = mock(World.class);
    private final Player player = mock(Player.class);
    private final BuildMode buildMode = mock(BuildMode.class);
    private final List<Player> atSpawn = new ArrayList<>();
    private final Gust gust = mock(Gust.class);
    private final TaskScheduler scheduler = mock(TaskScheduler.class);
    private long now = 100_000;
    private final LobbyFalls falls =
            new LobbyFalls(this.scheduler, this.buildMode, () -> true, this.atSpawn::add, this.gust, () -> this.now);

    @BeforeEach
    void setUp() {
        when(this.lobby.getGenerator()).thenReturn(new LobbyGenerator(block -> null));
        BoundingBox plate = new BoundingBox(-HALF, 100, -HALF, HALF + 1, 101, HALF + 1);
        when(this.lobby.hasCollisionsIn(any())).thenAnswer(call -> plate.overlaps(call.<BoundingBox>getArgument(0)));
        when(this.lobby.getBlockAt(any(Location.class))).thenAnswer(call -> {
            Location place = call.getArgument(0);
            Block block = mock(Block.class);
            boolean floor = plate.contains(place.getBlockX() + 0.5, place.getBlockY() + 0.5, place.getBlockZ() + 0.5);
            when(block.isPassable()).thenReturn(!floor);
            return block;
        });
        when(this.player.getWorld()).thenReturn(this.lobby);
        when(this.gust.gravityOf(this.player)).thenReturn(0.08);
        when(this.player.getUniqueId()).thenReturn(UUID.randomUUID());
    }

    private Location at(double x, double y, double z) {
        return new Location(this.lobby, x, y, z);
    }

    private void moves(Location from, Location to) {
        this.falls.onMove(new PlayerMoveEvent(this.player, from, to));
    }

    private void falls(double x, double z) {
        this.now += 5_000;
        moves(at(x, 77, z), at(x, 75, z));
    }

    private Vector lastVelocity(int times) {
        ArgumentCaptor<Vector> velocity = ArgumentCaptor.forClass(Vector.class);
        verify(this.player, times(times)).setVelocity(velocity.capture());
        return velocity.getValue();
    }

    @Test
    void whoFallsIsThrownUpAndOverToTheLastSafePlace() {
        moves(at(2.5, 101, 0.5), at(3.5, 101, 0.5));
        // At the edge: not a place to come back to
        moves(at(3.5, 101, 0.5), at(5.5, 101, 0.5));
        falls(7.5, 0.5);
        Vector up = lastVelocity(1);
        assertTrue(up.getX() == 0 && up.getZ() == 0 && up.getY() > 2, up.toString());

        moves(at(7.5, 100, 0.5), at(7.5, 106, 0.5));
        moves(at(7.5, 106.1, 0.5), at(7.5, 106, 0.5));
        Vector over = lastVelocity(2);
        Vector end =
                new ThrowArc(0.08).path(new Vector(7.5, 106, 0.5), over, 101).getLast();
        assertEquals(0, end.distance(new Vector(3.5, 101, 0.5)), 1e-6);
        assertTrue(this.atSpawn.isEmpty());
    }

    /** The throw arrived late: too low to get over. */
    @Test
    void whoDoesNotGetHighEnoughIsLiftedAgain() {
        moves(at(2.5, 101, 0.5), at(3.5, 101, 0.5));
        falls(7.5, 0.5);
        double first = lastVelocity(1).getY();
        // Still falling: not the highest point
        moves(at(7.5, 75, 0.5), at(7.5, 70, 0.5));
        lastVelocity(1);
        moves(at(7.5, 70, 0.5), at(7.5, 99, 0.5));
        moves(at(7.5, 99.1, 0.5), at(7.5, 99, 0.5));
        Vector again = lastVelocity(2);
        assertTrue(again.getX() == 0 && again.getY() > 0.5 && again.getY() < first, again.toString());
        moves(at(7.5, 99, 0.5), at(7.5, 106, 0.5));
        moves(at(7.5, 106.1, 0.5), at(7.5, 106, 0.5));
        assertTrue(lastVelocity(3).getX() < 0);
    }

    @Test
    void whoIsPutBackAndStandsStillHasNotFallenAgain() {
        moves(at(2.5, 101, 0.5), at(3.5, 101, 0.5));
        falls(1.5, 0.5);
        ArgumentCaptor<Runnable> check = ArgumentCaptor.forClass(Runnable.class);
        verify(this.scheduler).runOnLater(any(), check.capture(), any(), anyLong());
        check.getValue().run();
        falls(1.5, 0.5);
        assertTrue(this.atSpawn.isEmpty());
        verify(this.player, times(2)).teleportAsync(at(3.5, 101, 0.5), TeleportCause.PLUGIN);
    }

    @Test
    void theThirdFallIsATeleportTheFourthLeadsToTheSpawnAndTheCountStartsAgain() {
        moves(at(2.5, 101, 0.5), at(3.5, 101, 0.5));
        falls(7.5, 0.5);
        falls(7.5, 0.5);
        lastVelocity(2);
        verify(this.player, never()).teleportAsync(any(Location.class), any(TeleportCause.class));
        falls(7.5, 0.5);
        lastVelocity(2);
        verify(this.player).teleportAsync(at(3.5, 101, 0.5), TeleportCause.PLUGIN);
        assertTrue(this.atSpawn.isEmpty());
        falls(7.5, 0.5);
        assertEquals(List.of(this.player), this.atSpawn);
        moves(at(0.5, 101, 0.5), at(1.5, 101, 0.5));
        falls(7.5, 0.5);
        assertEquals(1, this.atSpawn.size());
    }

    /** Where he was before the station became the main world there is nothing now. */
    @Test
    void whoJoinsFarAwayFromTheStationComesToTheSpawn() {
        moves(at(812.5, 70, -340.5), at(812.5, 69.9, -340.5));
        assertEquals(List.of(this.player), this.atSpawn);
        verify(this.player, never()).setVelocity(any());
    }

    @Test
    void belowTheStationThereIsNoFreeArc() {
        moves(at(2.5, 101, 0.5), at(3.5, 101, 0.5));
        falls(1.5, 0.5);
        verify(this.player, never()).setVelocity(any());
        verify(this.player).teleportAsync(at(3.5, 101, 0.5), TeleportCause.PLUGIN);
    }

    @Test
    void whoFliesOutIsPushedBackExceptBuildersAndAdminsWhoWatch() {
        when(this.player.isFlying()).thenReturn(true);
        Location out = at(LobbyBounds.RADIUS + 1, 120, 0);
        moves(at(60, 120, 0), out);
        assertTrue(lastVelocity(1).getX() < -1);

        this.now += 5_000;
        when(this.buildMode.isOn(this.player)).thenReturn(true);
        moves(at(60, 120, 0), out);
        when(this.buildMode.isOn(this.player)).thenReturn(false);
        when(this.player.getGameMode()).thenReturn(GameMode.SPECTATOR);
        when(this.player.hasPermission(BuildMode.PERMISSION)).thenReturn(true);
        moves(at(60, 120, 0), out);
        lastVelocity(1);
    }

    @Test
    void ridersOnlyComeToTheSpawnWhenTheyFall() {
        when(this.player.isInsideVehicle()).thenReturn(true);
        moves(at(60, 120, 0), at(LobbyBounds.RADIUS + 1, 120, 0));
        assertTrue(this.atSpawn.isEmpty());
        falls(7.5, 0.5);
        assertEquals(1, this.atSpawn.size());
        verify(this.player, never()).setVelocity(any());
    }

    @Test
    void otherWorldsAreLeftAlone() {
        World other = mock(World.class);
        when(this.player.getWorld()).thenReturn(other);
        falls(7.5, 0.5);
        assertTrue(this.atSpawn.isEmpty());
        verify(this.player, never()).setVelocity(any());
    }
}
