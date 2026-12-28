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
import static org.mockito.Mockito.mock;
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
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** In the middle of the station and far away: there the line is too far to be drawn. */
class ZoneBorderTest {

    static final StationSite SITE = new StationSite(100, -50, true);
    static final int FLOOR = 64;
    static final Component ENTERED = Component.text("entered");
    static final Component OPEN = Component.text("open");
    static final Component LEFT = Component.text("left");

    final World world = mock(World.class);
    final Player player = mock(Player.class);
    final BuildMode buildMode = mock(BuildMode.class);
    final Messages messages = mock(Messages.class);
    final TaskScheduler scheduler = mock(TaskScheduler.class);
    boolean enabled = true;
    boolean open;
    final StationZone zone = new StationZone(this.scheduler, this.messages, this.buildMode, () -> this.open);
    final ZoneBorder border = new ZoneBorder(
            this.scheduler, this.messages, this.buildMode, this.zone, () -> this.enabled, () -> this.open);

    @BeforeEach
    void station() {
        when(this.world.getUID()).thenReturn(UUID.randomUUID());
        when(this.world.getChunkAtAsync(any(Location.class))).thenReturn(new CompletableFuture<>());
        this.zone.add(any -> Stream.of(new Building(SITE, FLOOR, StationZone.solid(StationBlueprint.create()))));
        this.zone.refresh(this.world);
        when(this.messages.text("zone.entered")).thenReturn(ENTERED);
        when(this.messages.text("zone.entered-open")).thenReturn(OPEN);
        when(this.messages.text("zone.left")).thenReturn(LEFT);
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
        this.open = true;
        inside();
        told(OPEN, 1);
        told(ENTERED, 1);
    }

    @Test
    void flyingHighAboveIsOutside() {
        at(0, 60);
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
