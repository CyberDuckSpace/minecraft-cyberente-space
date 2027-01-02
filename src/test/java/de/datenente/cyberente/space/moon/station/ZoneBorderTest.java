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
package de.datenente.cyberente.space.moon.station;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.atLeast;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.build.BuildMode;
import de.datenente.cyberente.space.moon.station.StationZone.Building;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;
import net.kyori.adventure.text.Component;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataContainer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ZoneBorderTest {

    static final StationSite SITE = new StationSite(100, -50, true);
    static final int FLOOR = 64;
    static final Component ENTERED = Component.text("entered");
    static final Component LEFT = Component.text("left");

    final World world = mock(World.class);
    final Player player = mock(Player.class);
    final BuildMode buildMode = mock(BuildMode.class);
    final Messages messages = mock(Messages.class);
    final TaskScheduler scheduler = mock(TaskScheduler.class);
    final PersistentDataContainer data = mock(PersistentDataContainer.class);
    boolean enabled = true;
    final StationZone zone = new StationZone(this.scheduler, this.messages, this.buildMode);
    boolean isRingOn;
    final OuterRing ring = new OuterRing(this.messages, this.buildMode, this.zone, () -> this.isRingOn, 15);
    final ZoneBorder border =
            new ZoneBorder(this.scheduler, this.messages, this.buildMode, this.zone, this.ring, () -> this.enabled);

    @BeforeEach
    void station() {
        when(this.world.getUID()).thenReturn(UUID.randomUUID());
        when(this.world.getChunkAtAsync(any(Location.class))).thenReturn(new CompletableFuture<>());
        this.zone.add(any -> Stream.of(new Building(SITE, FLOOR, StationZone.solid(StationBlueprint.create()))));
        this.zone.refresh(this.world);
        when(this.messages.text("zone.entered")).thenReturn(ENTERED);
        when(this.messages.text("zone.left")).thenReturn(LEFT);
        when(this.player.getPersistentDataContainer()).thenReturn(this.data);
        when(this.player.getUniqueId()).thenReturn(UUID.randomUUID());
        when(this.player.getWorld()).thenReturn(this.world);
        when(this.player.getGameMode()).thenReturn(GameMode.SURVIVAL);
    }

    void inside() {
        at(0, 1);
    }

    void outside() {
        at(200, 1);
    }

    void at(int distance, int height) {
        Location place = new Location(this.world, SITE.x() + distance + 0.5, FLOOR + height, SITE.z() + 0.5);
        when(this.player.getLocation()).thenReturn(place);
        this.border.update(this.player);
    }

    void told(Component text, int times) {
        verify(this.player, times(times)).sendActionBar(text);
    }

    @Test
    void theWayInAndOutIsTold() {
        outside();
        inside();
        inside();
        told(ENTERED, 1);
        told(LEFT, 0);
        outside();
        outside();
        told(LEFT, 1);
        inside();
        told(ENTERED, 2);
    }

    /** Just behind the border to the east, where the station is as wide as at its middle. */
    private void inTheRing() {
        at(StationZoneTest.beside(ZoneShape.MARGIN + 8).x(), 1);
    }

    @Test
    void theRingHasWordsOfItsOwn() {
        Component ringed = Component.text("ring");
        when(this.messages.text("zone.ring")).thenReturn(ringed);
        this.isRingOn = true;
        outside();
        inTheRing();
        told(ringed, 1);
        inside();
        told(ENTERED, 1);
        inTheRing();
        told(ringed, 2);
        told(LEFT, 0);
        outside();
        told(LEFT, 1);
    }

    @Test
    void flyingHighAboveIsOutside() {
        at(0, 90);
        told(ENTERED, 0);
    }

    @Test
    void driversHearItWhenTheyGetOut() {
        when(this.player.isInsideVehicle()).thenReturn(true);
        inside();
        told(ENTERED, 0);
        when(this.player.isInsideVehicle()).thenReturn(false);
        inside();
        told(ENTERED, 1);
    }

    @Test
    void spectatorsAndBuildersAreLeftAlone() {
        when(this.player.getGameMode()).thenReturn(GameMode.SPECTATOR);
        inside();
        when(this.player.getGameMode()).thenReturn(GameMode.CREATIVE);
        when(this.buildMode.isOn(this.player)).thenReturn(true);
        inside();
        told(ENTERED, 0);
    }

    /** Right at the border, which is as far away as the building and its margin. */
    void atTheBorder() {
        for (int distance = 40; distance < 200; distance += 10) at(distance, 1);
    }

    @Test
    void theWallCanBeHiddenButTheWordsStay() {
        atTheBorder();
        verify(this.player, atLeast(20))
                .spawnParticle(
                        any(),
                        anyDouble(),
                        anyDouble(),
                        anyDouble(),
                        anyInt(),
                        anyDouble(),
                        anyDouble(),
                        anyDouble(),
                        anyDouble(),
                        any(Particle.DustOptions.class),
                        anyBoolean());
        clearInvocations(this.player);
        when(this.data.has(any(NamespacedKey.class))).thenReturn(true);
        atTheBorder();
        verify(this.player, never())
                .spawnParticle(
                        any(),
                        anyDouble(),
                        anyDouble(),
                        anyDouble(),
                        anyInt(),
                        anyDouble(),
                        anyDouble(),
                        anyDouble(),
                        anyDouble(),
                        any(Particle.DustOptions.class),
                        anyBoolean());
        // On the way out again
        told(LEFT, 1);
    }

    @Test
    void nothingIsToldWhileItIsOff() {
        this.enabled = false;
        inside();
        told(ENTERED, 0);
        this.enabled = true;
        inside();
        told(ENTERED, 1);
    }
}
