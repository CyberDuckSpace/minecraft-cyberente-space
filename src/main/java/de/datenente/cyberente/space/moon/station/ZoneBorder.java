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
import de.datenente.cyberente.settings.PlayerSetting;
import de.datenente.cyberente.space.SpaceKeys;
import de.datenente.cyberente.space.build.BuildMode;
import java.util.List;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.persistence.PersistentDataType;

/** Shows where the {@link StationZone} ends: a wall of dust, and a word on the way in and out. */
public final class ZoneBorder implements Listener {

    /** Points of dust last about as long. */
    private static final long PERIOD_TICKS = 10L;

    /** Blocks one has to be away from a zone to have left it. */
    static final int LEAVE_DISTANCE = 2;

    private static final int[] AROUND = {0, -LEAVE_DISTANCE, LEAVE_DISTANCE};

    private static final NamespacedKey HIDDEN = SpaceKeys.of("zone_border_hidden");

    private final TaskScheduler scheduler;
    private final Messages messages;
    private final BuildMode buildMode;
    private final StationZone zone;
    private final OuterRing ring;
    private final BooleanSupplier enabled;

    private final ZoneVisits visits = new ZoneVisits();
    private final ZoneVisits ringVisits = new ZoneVisits();

    public ZoneBorder(
            TaskScheduler scheduler,
            Messages messages,
            BuildMode buildMode,
            StationZone zone,
            OuterRing ring,
            BooleanSupplier enabled) {
        this.scheduler = scheduler;
        this.messages = messages;
        this.buildMode = buildMode;
        this.zone = zone;
        this.ring = ring;
        this.enabled = enabled;
    }

    public void start() {
        this.scheduler.runGlobalTimer(task -> updateAll(), PERIOD_TICKS, PERIOD_TICKS);
    }

    /** Everybody decides on the wall himself; the words stay. */
    public PlayerSetting setting() {
        return new PlayerSetting(
                this.messages.text("setting.zone-border"),
                Material.BLUE_STAINED_GLASS,
                player -> this.messages.text(isHidden(player) ? "common.off" : "common.on"),
                player -> this.enabled.getAsBoolean(),
                (player, reopen) -> {
                    toggle(player);
                    reopen.run();
                });
    }

    private static void toggle(Player player) {
        if (isHidden(player)) player.getPersistentDataContainer().remove(HIDDEN);
        else player.getPersistentDataContainer().set(HIDDEN, PersistentDataType.BOOLEAN, true);
    }

    private static boolean isHidden(Player player) {
        return player.getPersistentDataContainer().has(HIDDEN);
    }

    private void updateAll() {
        if (!this.enabled.getAsBoolean()) {
            this.visits.clear();
            this.ringVisits.clear();
            return;
        }
        for (Player player : Bukkit.getOnlinePlayers()) {
            this.scheduler.runOn(player, () -> update(player), null);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        forget(event.getPlayer().getUniqueId());
    }

    /** On the thread of the player. */
    void update(Player player) {
        if (!this.enabled.getAsBoolean() || player.isDead()) return;
        List<ProtectedZone> zones = this.zone.zonesOf(player.getWorld());
        if (zones.isEmpty() || player.getGameMode() == GameMode.SPECTATOR) {
            forget(player.getUniqueId());
            return;
        }
        // The driver sees the speed there, and builders may do everything: told once that is over
        List<ProtectedZone> rings = this.ring.ringsOf(player.getWorld());
        if (!player.isInsideVehicle() && !this.buildMode.isOn(player)) tell(player, zones, rings);
        if (isHidden(player)) return;
        BorderWall.show(player, zones);
        if (!rings.isEmpty()) BorderWall.showRings(player, rings);
    }

    private void forget(UUID player) {
        this.visits.forget(player);
        this.ringVisits.forget(player);
    }

    private void tell(Player player, List<ProtectedZone> zones, List<ProtectedZone> rings) {
        ZoneVisits.Step zoneStep = move(this.visits, player, zones);
        ZoneVisits.Step ringStep = move(this.ringVisits, player, rings);
        Location place = player.getLocation();
        boolean isInRing = contains(rings, place);
        switch (zoneStep) {
            case ENTERED -> say(player, "zone.entered");
            case LEFT -> say(player, isInRing ? "zone.ring" : "zone.left");
            case NONE -> {
                if (ringStep == ZoneVisits.Step.ENTERED && !contains(zones, place)) say(player, "zone.ring");
                if (ringStep == ZoneVisits.Step.LEFT) say(player, "zone.left");
            }
        }
    }

    private void say(Player player, String key) {
        player.sendActionBar(this.messages.text(key));
    }

    private static ZoneVisits.Step move(ZoneVisits visits, Player player, List<ProtectedZone> zones) {
        boolean inside = contains(zones, player.getLocation());
        boolean close = inside || isClose(zones, player.getLocation());
        return visits.move(player.getUniqueId(), player.getWorld().getUID(), inside, close);
    }

    private static boolean contains(List<ProtectedZone> zones, Location place) {
        return BorderWall.contains(zones, place.getBlockX(), place.getBlockY(), place.getBlockZ());
    }

    private static boolean isClose(List<ProtectedZone> zones, Location place) {
        for (int dx : AROUND) {
            for (int dy : AROUND) {
                for (int dz : AROUND) {
                    boolean near = BorderWall.contains(
                            zones, place.getBlockX() + dx, place.getBlockY() + dy, place.getBlockZ() + dz);
                    if (near) return true;
                }
            }
        }
        return false;
    }
}
