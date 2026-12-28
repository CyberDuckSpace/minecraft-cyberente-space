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

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.build.BuildMode;
import java.util.List;
import java.util.function.BooleanSupplier;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

/** Shows where the {@link StationZone} ends: a line on the ground, and a word on the way in and out. */
public final class ZoneBorder implements Listener {

    /** Points of dust last about as long. */
    private static final long PERIOD_TICKS = 10L;

    /** Blocks one has to be away from a zone to have left it. */
    static final int LEAVE_DISTANCE = 2;

    private static final int[] AROUND = {0, -LEAVE_DISTANCE, LEAVE_DISTANCE};

    private final TaskScheduler scheduler;
    private final Messages messages;
    private final BuildMode buildMode;
    private final StationZone zone;
    private final BooleanSupplier enabled;

    /** Whether players may put own blocks into the zones. */
    private final BooleanSupplier open;

    private final ZoneVisits visits = new ZoneVisits();

    public ZoneBorder(
            TaskScheduler scheduler,
            Messages messages,
            BuildMode buildMode,
            StationZone zone,
            BooleanSupplier enabled,
            BooleanSupplier open) {
        this.scheduler = scheduler;
        this.messages = messages;
        this.buildMode = buildMode;
        this.zone = zone;
        this.enabled = enabled;
        this.open = open;
    }

    public void start() {
        this.scheduler.runGlobalTimer(task -> updateAll(), PERIOD_TICKS, PERIOD_TICKS);
    }

    private void updateAll() {
        if (!this.enabled.getAsBoolean()) {
            this.visits.clear();
            return;
        }
        for (Player player : Bukkit.getOnlinePlayers()) {
            this.scheduler.runOn(player, () -> update(player), null);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        this.visits.forget(event.getPlayer().getUniqueId());
    }

    /** On the thread of the player. */
    void update(Player player) {
        if (!this.enabled.getAsBoolean() || player.isDead()) return;
        List<ProtectedZone> zones = this.zone.zonesOf(player.getWorld());
        if (zones.isEmpty() || player.getGameMode() == GameMode.SPECTATOR) {
            this.visits.forget(player.getUniqueId());
            return;
        }
        // The driver sees the speed there, and builders may do everything: told once that is over
        if (!player.isInsideVehicle() && !this.buildMode.isOn(player)) tell(player, zones);
        BorderLine.show(player, zones);
    }

    private void tell(Player player, List<ProtectedZone> zones) {
        Location place = player.getLocation();
        boolean inside = BorderLine.contains(zones, place.getBlockX(), place.getBlockY(), place.getBlockZ());
        boolean close = inside || isClose(zones, place);
        switch (this.visits.move(player.getUniqueId(), player.getWorld().getUID(), inside, close)) {
            case ENTERED ->
                player.sendActionBar(
                        this.messages.text(this.open.getAsBoolean() ? "zone.entered-open" : "zone.entered"));
            case LEFT -> player.sendActionBar(this.messages.text("zone.left"));
            case NONE -> {}
        }
    }

    private static boolean isClose(List<ProtectedZone> zones, Location place) {
        for (int dx : AROUND) {
            for (int dy : AROUND) {
                for (int dz : AROUND) {
                    boolean near = BorderLine.contains(
                            zones, place.getBlockX() + dx, place.getBlockY() + dy, place.getBlockZ() + dz);
                    if (near) return true;
                }
            }
        }
        return false;
    }
}
