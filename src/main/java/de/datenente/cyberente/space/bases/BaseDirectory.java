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
package de.datenente.cyberente.space.bases;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.bases.own.OwnBase;
import de.datenente.cyberente.space.bases.own.OwnBases;
import de.datenente.cyberente.space.build.PlacedThings;
import de.datenente.cyberente.space.lobby.LobbyGenerator;
import de.datenente.cyberente.space.missions.Planet;
import de.datenente.cyberente.space.moon.station.LandingPads;
import de.datenente.cyberente.space.moon.station.MoonStation;
import de.datenente.cyberente.space.moon.station.Runway;
import de.datenente.cyberente.space.moon.station.Runways;
import de.datenente.cyberente.space.moon.station.StationZone;
import de.datenente.cyberente.space.planets.PlanetStation;
import de.datenente.cyberente.space.warps.StationWarps;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Stream;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;

/** All protected bases of the loaded worlds: the main stations and the side bases. From any thread. */
public final class BaseDirectory {

    private static final String WARP_PREFIX = "base_";

    /** So far from the middle a block can belong to a side base. */
    private static final int REACH = BasePlan.RADIUS;

    /** So far above or below the floor of a side base somebody is still a visitor (blocks). */
    private static final int VISIT_HEIGHT = 12;

    private final Messages messages;
    private final BaseRegistry registry;

    /** Where the main station of a world is; it is only known on the global region. */
    private final Map<UUID, OfficialBase> stations = new ConcurrentHashMap<>();

    /** The places for ships at the main station of a world. */
    private final Map<UUID, List<Location>> pads = new ConcurrentHashMap<>();

    private final Runways runways;
    private final OwnBases own;
    private final StationZone zone;
    private final PlacedThings things;

    BaseDirectory(
            Messages messages,
            BaseRegistry registry,
            MoonStation station,
            LandingPads pads,
            List<PlanetStation> planets,
            Runways runways,
            OwnBases own,
            StationZone zone,
            PlacedThings things) {
        this.messages = messages;
        this.registry = registry;
        this.runways = runways;
        this.own = own;
        this.zone = zone;
        this.things = things;
        station.onReady(world -> station.center(world)
                .ifPresent(place -> remember(StationWarps.MOON_STATION, "warp.moon-station", place)));
        pads.onReady(world ->
                pads.center(world).ifPresent(place -> remember(StationWarps.MARS_STATION, "warp.mars-station", place)));
        pads.onReady(world -> this.pads.put(world.getUID(), pads.landing(world)));
        planets.forEach(planet -> planet.onReady(world -> {
            String id = planet.planet().id() + "_station";
            planet.arrival(world)
                    .ifPresent(place -> remember(id, planet.planet().stationKey(), place));
            this.pads.put(world.getUID(), planet.landing(world));
        }));
    }

    private void remember(String id, String nameKey, Location place) {
        this.stations.put(
                place.getWorld().getUID(),
                new OfficialBase(id, this.messages.text(nameKey), OfficialBase.Kind.MAIN, place, true));
    }

    /** World by world, the main station first. */
    public List<OfficialBase> all() {
        List<OfficialBase> all = new ArrayList<>();
        for (World world : Bukkit.getWorlds()) {
            Optional.ofNullable(this.stations.get(world.getUID())).ifPresent(all::add);
            all.addAll(sideBases(world));
            all.addAll(ownBases(world));
        }
        return List.copyOf(all);
    }

    /** By one of the names players type, also one nobody has found yet. If several worlds have it, the one in this world. */
    public Optional<OfficialBase> find(String typed, World here) {
        String wanted = typed.toLowerCase(Locale.ROOT);
        return all().stream()
                .filter(base -> KnownBases.names(base).contains(wanted))
                .min(Comparator.comparing(base -> !base.place().getWorld().equals(here)));
    }

    /** What players type for each of them. */
    public List<String> names() {
        return all().stream().map(KnownBases::word).distinct().toList();
    }

    /** Where the main station of this world is. */
    public Optional<Location> mainStation(World world) {
        return Optional.ofNullable(this.stations.get(world.getUID())).map(OfficialBase::place);
    }

    /** The finished side bases of a world, in the order they were built. */
    public List<OfficialBase> sideBases(World world) {
        Planet planet = Planet.of(world).orElse(null);
        if (planet == null) return List.of();
        return this.registry
                .sideBases(world)
                .filter(SmallBase::isDone)
                .map(base -> official(world, planet, base))
                .toList();
    }

    /** Those that admins have made. */
    public List<OfficialBase> ownBases(World world) {
        if (Planet.of(world).isEmpty()) return List.of();
        return this.own.of(world).stream().map(base -> official(world, base)).toList();
    }

    public static OfficialBase official(World world, OwnBase base) {
        return new OfficialBase(base.id(), Component.text(base.name()), OfficialBase.Kind.OWN, base.place(world), true);
    }

    /** The one at the main station of this world. From any thread. */
    public Optional<Runway> runway(World world) {
        return this.runways.runway(world);
    }

    /** Every finished landing pad of a world, also those of side bases and the Space Station. From any thread. */
    public List<Location> pads(World world) {
        if (LobbyGenerator.isLobby(world)) return LobbyGenerator.docks(world);
        List<Location> all = new ArrayList<>(this.pads.getOrDefault(world.getUID(), List.of()));
        this.registry
                .sideBases(world)
                .filter(SmallBase::isDone)
                .flatMap(base -> base.pad(world).stream())
                .forEach(all::add);
        placedPads(world).forEach(all::add);
        return all;
    }

    private Stream<Location> placedPads(World world) {
        return this.things.in(world, PlacedThings.Kind.LANDING_PAD).stream()
                .map(middle -> middle.getLocation().add(0.5, 1, 0.5));
    }

    /** The landing pads and the runway of a base, with those admins have added. */
    public Airfield airfield(OfficialBase base) {
        Airfield built = builtAirfield(base);
        Optional<StationZone.Station> station = this.zone.stationAt(base.place().getBlock());
        List<Location> pads = Stream.concat(
                        built.pads().stream(),
                        placedPads(base.place().getWorld())
                                .filter(pad -> station.isPresent()
                                        && this.zone.stationAt(pad.getBlock()).equals(station)))
                .toList();
        return new Airfield(pads, built.runway());
    }

    private Airfield builtAirfield(OfficialBase base) {
        World world = base.place().getWorld();
        if (base.kind() == OfficialBase.Kind.MAIN) {
            return new Airfield(this.pads.getOrDefault(world.getUID(), List.of()), this.runways.runway(world));
        }
        return this.registry
                .sideBases(world)
                .filter(side -> warpId(side).equals(base.id()))
                .findFirst()
                .flatMap(side -> side.pad(world))
                .map(pad -> new Airfield(List.of(pad), Optional.empty()))
                .orElse(Airfield.NONE);
    }

    /** The side base this block is a part of. */
    public Optional<OfficialBase> sideBaseAt(Block block) {
        World world = block.getWorld();
        return Planet.of(world)
                .flatMap(planet -> this.registry
                        .sideBaseAt(world, block.getX(), block.getZ(), REACH)
                        .map(base -> official(world, planet, base)));
    }

    /** The base somebody at this place has come to: inside of it, and not far above or below. */
    Optional<OfficialBase> visitedAt(Location place) {
        World world = place.getWorld();
        Optional<OfficialBase> made = this.own.at(place.getBlock()).map(base -> official(world, base));
        return made.or(() -> Planet.of(world)
                .flatMap(planet -> this.registry
                        .sideBaseAt(world, place.getBlockX(), place.getBlockZ(), REACH)
                        .filter(base -> base.isDone() && Math.abs(place.getBlockY() - base.floor()) <= VISIT_HEIGHT)
                        .map(base -> official(world, planet, base))));
    }

    /** A side base or one that an admin has made. */
    public Optional<OfficialBase> baseAt(Block block) {
        return this.own.at(block).map(base -> official(block.getWorld(), base)).or(() -> sideBaseAt(block));
    }

    OfficialBase official(World world, Planet planet, SmallBase base) {
        return new OfficialBase(
                warpId(base), name(base.name()), OfficialBase.Kind.SIDE, base.arrival(world, planet), base.isFound());
    }

    static String warpId(SmallBase base) {
        return warpId(base.id());
    }

    // region Short ids
    /** Of a side base without the part all have in common: {@code aurora}. It is made of the name and stays the same in a new world. */
    public static String baseId(OfficialBase sideBase) {
        return sideBase.id().substring(WARP_PREFIX.length());
    }

    /** The {@link OfficialBase#id} for {@link #baseId}. */
    public static String warpId(String baseId) {
        return WARP_PREFIX + baseId;
    }

    /** The {@link #baseId} for a name somebody has typed. */
    public static String idOf(String name) {
        return BaseNames.id(name);
    }

    /** The name alone for a {@link #baseId}. */
    public static String shortName(String baseId) {
        return BaseNames.name(baseId);
    }

    /** The planet of a {@link #baseId}, also if there is no such base at the moment; empty if none can be called like that. */
    public static Optional<Planet> planetOf(String baseId) {
        return BaseNames.planetOf(baseId);
    }
    // endregion

    /** What players call the side or own base with this {@link OfficialBase#id}, also if it is not there any more. */
    public Component nameOf(String id) {
        if (OwnBase.isOne(id)) return Component.text(OwnBase.oldName(id));
        return name(BaseNames.name(id.substring(WARP_PREFIX.length())));
    }

    public static boolean isSideBase(String id) {
        return id.startsWith(WARP_PREFIX);
    }

    Component name(String base) {
        return this.messages.text("base.side", base);
    }
}
