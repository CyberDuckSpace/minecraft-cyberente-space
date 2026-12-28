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
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Stream;
import org.bukkit.Difficulty;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.world.WorldUnloadEvent;

/** Places for missions around the stations of moon and Mars. From any thread. */
public final class MissionPlaces implements Listener {

    /** @param middle of the finished station */
    private record Station(Planet planet, Location middle) {}

    private static final int NEAR_SIDE_BASES = 3;

    private final Predicate<Planet> enabled;

    /** Where somebody arrives in the side bases of a world. */
    private final Function<World, List<Location>> sideBases;

    /** By world, in the order they were found. */
    private final Map<UUID, Station> stations = Collections.synchronizedMap(new LinkedHashMap<>());

    /**
     * @param enabled whether a planet is switched on
     * @param sideBases asked from any thread, always in the same order
     */
    public MissionPlaces(Predicate<Planet> enabled, Function<World, List<Location>> sideBases) {
        this.enabled = enabled;
        this.sideBases = sideBases;
    }

    public void add(Planet planet, Location station) {
        this.stations.put(station.getWorld().getUID(), new Station(planet, station));
    }

    @EventHandler
    public void onWorldUnload(WorldUnloadEvent event) {
        this.stations.remove(event.getWorld().getUID());
    }

    /** Without a station there is nowhere to go. */
    public boolean areKnown(Planet planet) {
        return this.enabled.test(planet) && ofPlanet(planet).findFirst().isPresent();
    }

    /** Whether there can be enemies: a peaceful world has none. */
    public boolean areDangerous(Planet planet) {
        return this.enabled.test(planet)
                && ofPlanet(planet)
                        .findFirst()
                        .filter(world -> world.middle().getWorld().getDifficulty() != Difficulty.PEACEFUL)
                        .isPresent();
    }

    /** In {@code here} if it has a station on this planet, otherwise in the first world with one. Without a height. */
    public Optional<Location> find(Planet planet, World here, MissionArea area, String seed) {
        return station(planet, here).map(middle -> {
            MissionArea.Offset offset = area.offset(seed);
            return new Location(
                    middle.getWorld(), middle.getBlockX() + offset.x() + 0.5, 0, middle.getBlockZ() + offset.z() + 0.5);
        });
    }

    /**
     * Outside of a side base, in the same world as {@link #find}. Only the first ones count: later ones can be very far away,
     * and the target should not move when somebody discovers new land. Without a height.
     */
    public Optional<Location> besideSideBase(Planet planet, World here, String seed) {
        return station(planet, here).flatMap(station -> {
            List<Location> bases = this.sideBases.apply(station.getWorld());
            if (bases.isEmpty()) return Optional.empty();
            MissionArea.Offset offset = MissionArea.SIDE_BASE.offset(seed);
            Location base = bases.get(Math.floorMod(seed.hashCode(), Math.min(bases.size(), NEAR_SIDE_BASES)));
            return Optional.of(new Location(
                    base.getWorld(), base.getBlockX() + offset.x() + 0.5, 0, base.getBlockZ() + offset.z() + 0.5));
        });
    }

    /** Whether a mission can lead to a side base. */
    public boolean areSideBasesKnown(Planet planet) {
        return this.enabled.test(planet)
                && ofPlanet(planet)
                        .findFirst()
                        .filter(station -> !this.sideBases
                                .apply(station.middle().getWorld())
                                .isEmpty())
                        .isPresent();
    }

    /** The garage of the moon station. Without a height. */
    public Optional<Location> garage(World here) {
        return station(Planet.MOON, here)
                .map(middle ->
                        new Location(middle.getWorld(), middle.getX(), 0, middle.getZ() + MoonStation.GARAGE_DISTANCE));
    }

    /** The middle of the station, in the same world as {@link #find}. */
    public Optional<Location> station(Planet planet, World here) {
        Station station = this.stations.get(here.getUID());
        if (station != null && station.planet() == planet) {
            return Optional.of(station.middle().clone());
        }
        return ofPlanet(planet).findFirst().map(found -> found.middle().clone());
    }

    private Stream<Station> ofPlanet(Planet planet) {
        synchronized (this.stations) {
            return List.copyOf(this.stations.values()).stream().filter(station -> station.planet() == planet);
        }
    }
}
