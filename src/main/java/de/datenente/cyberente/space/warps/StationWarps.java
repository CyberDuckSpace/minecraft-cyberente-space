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
package de.datenente.cyberente.space.warps;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.features.Feature;
import de.datenente.cyberente.space.features.Features;
import de.datenente.cyberente.space.lobby.LobbyHome;
import de.datenente.cyberente.space.missions.Planet;
import de.datenente.cyberente.space.moon.MoonRules;
import de.datenente.cyberente.space.moon.station.LandingPads;
import de.datenente.cyberente.space.moon.station.MoonStation;
import de.datenente.cyberente.space.planets.PlanetStation;
import de.datenente.cyberente.warps.FixedWarp;
import de.datenente.cyberente.warps.WarpGroup;
import de.datenente.cyberente.warps.Warps;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.jetbrains.annotations.Nullable;

/**
 * The fixed warps to the lobby and the stations, as soon as they are finished: the other way to travel than by ship. With
 * several worlds of a kind they lead to the first one that is loaded.
 */
public final class StationWarps {

    /** Also the name of the world on a new server; {@code /warp lobby} from before still works, see {@code OldNames}. */
    public static final String SPACE_STATION = "space_station";

    public static final String MOON_STATION = "moon_station";
    static final String MOON_PAD = "moon_pad";
    public static final String MARS_STATION = "mars_station";

    private final Messages messages;
    private final Warps warps;
    private final Features features;

    /** By world: read from any thread, unlike the marks of the buildings on the world. */
    private final Map<UUID, Location> moonStations = new ConcurrentHashMap<>();

    private final Map<UUID, Location> moonPads = new ConcurrentHashMap<>();
    private final Map<UUID, Location> marsStations = new ConcurrentHashMap<>();

    /** Of all warps, empty while there is none. */
    private final List<Supplier<Optional<Location>>> places = new CopyOnWriteArrayList<>();

    public StationWarps(Messages messages, Warps warps, Features features) {
        this.messages = messages;
        this.warps = warps;
        this.features = features;
    }

    /** Whether there is a {@code /warp} is up to CyberEnte. */
    public void add(MoonStation station, LandingPads pads) {
        station.onReady(world -> station.center(world).ifPresent(place -> remember(this.moonStations, place)));
        pads.onReady(world -> {
            Map<UUID, Location> places = MoonRules.isMoon(world) ? this.moonPads : this.marsStations;
            pads.arrival(world).ifPresent(place -> remember(places, place));
        });
        add(
                SPACE_STATION,
                "warp.space-station",
                Material.NETHER_STAR,
                Feature.SPACE_STATION,
                null,
                () -> LobbyHome.lobby().map(LobbyHome::spawn));
        WarpGroup moon = WarpGroups.of(this.messages, Planet.MOON);
        add(MOON_STATION, "warp.moon-station", Material.END_STONE, Feature.MOON, moon, () -> first(this.moonStations));
        add(MOON_PAD, "warp.moon-pad", Material.YELLOW_CONCRETE, Feature.MOON, moon, () -> first(this.moonPads));
        add(
                MARS_STATION,
                "warp.mars-station",
                Material.RED_SANDSTONE,
                Feature.MARS,
                WarpGroups.of(this.messages, Planet.MARS),
                () -> first(this.marsStations));
    }

    /** The one of another planet, called like {@code earth_station}. */
    public void add(PlanetStation station) {
        Map<UUID, Location> places = new ConcurrentHashMap<>();
        station.onReady(world -> station.arrival(world).ifPresent(place -> remember(places, place)));
        Planet planet = station.planet();
        add(
                planet.id() + "_station",
                planet.stationKey(),
                station.icon(),
                station.feature(),
                WarpGroups.of(this.messages, planet),
                () -> first(places));
    }

    /** @param feature the warp is only there while it is on */
    private void add(
            String id,
            String nameKey,
            Material icon,
            Feature feature,
            @Nullable WarpGroup group,
            Supplier<Optional<Location>> place) {
        BooleanSupplier open = this.features.when(feature);
        Supplier<Optional<Location>> now = () -> open.getAsBoolean() ? place.get() : Optional.empty();
        this.places.add(now);
        this.warps.add(new FixedWarp(id, this.messages.text(nameKey), icon, now, group));
    }

    /** Whether one of them leads into this world now. From any thread. */
    public boolean leadInto(World world) {
        return this.places.stream()
                .flatMap(place -> place.get().stream())
                .anyMatch(place -> world.equals(place.getWorld()));
    }

    private static void remember(Map<UUID, Location> places, Location place) {
        places.put(place.getWorld().getUID(), place);
    }

    /** In the order of the worlds; a world that is gone is not among them. */
    private static Optional<Location> first(Map<UUID, Location> places) {
        return Bukkit.getWorlds().stream()
                .filter(world -> places.containsKey(world.getUID()))
                .findFirst()
                .map(world -> at(world, places.get(world.getUID())));
    }

    /** A world that was unloaded and loaded again is another object. */
    private static Location at(World world, Location place) {
        Location here = place.clone();
        here.setWorld(world);
        return here;
    }
}
