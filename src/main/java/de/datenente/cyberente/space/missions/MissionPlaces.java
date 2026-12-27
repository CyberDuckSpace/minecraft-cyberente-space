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
package de.datenente.cyberente.space.missions;

import de.datenente.cyberente.space.moon.station.MoonStation;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.world.WorldUnloadEvent;

/** Places for missions around the stations of the moon worlds. From any thread. */
public final class MissionPlaces implements Listener {

    /** The middle of the finished stations by world, in the order they were found. */
    private final Map<UUID, Location> stations = Collections.synchronizedMap(new LinkedHashMap<>());

    public void add(Location station) {
        this.stations.put(station.getWorld().getUID(), station);
    }

    @EventHandler
    public void onWorldUnload(WorldUnloadEvent event) {
        this.stations.remove(event.getWorld().getUID());
    }

    /** Without a station there is nowhere to go. */
    public boolean areKnown() {
        return !this.stations.isEmpty();
    }

    /** In {@code here} if it has a station, otherwise in the first world with one. Without a height. */
    public Optional<Location> find(World here, MissionArea area, String seed) {
        return station(here).map(station -> {
            MissionArea.Offset offset = area.offset(seed);
            return new Location(
                    station.getWorld(),
                    station.getBlockX() + offset.x() + 0.5,
                    0,
                    station.getBlockZ() + offset.z() + 0.5);
        });
    }

    /** The garage of the same station. Without a height. */
    public Optional<Location> garage(World here) {
        return station(here)
                .map(station -> new Location(
                        station.getWorld(), station.getX(), 0, station.getZ() + MoonStation.GARAGE_DISTANCE));
    }

    private Optional<Location> station(World here) {
        Location station = this.stations.get(here.getUID());
        if (station != null) return Optional.of(station);
        synchronized (this.stations) {
            return List.copyOf(this.stations.values()).stream().findFirst();
        }
    }
}
