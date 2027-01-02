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

import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.SpaceKeys;
import de.datenente.cyberente.space.missions.Planet;
import de.datenente.cyberente.space.moon.station.MainStations.Station;
import de.datenente.cyberente.space.planets.PlanetBase;
import de.datenente.cyberente.space.planets.PlanetBase.Spot;
import de.datenente.cyberente.space.suit.bench.BenchLook;
import de.datenente.cyberente.space.suit.bench.BenchPack;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.persistence.PersistentDataType;
import org.jspecify.annotations.Nullable;

/**
 * Puts a suit bench into the main station of each world, new or finished long ago: once per world and only where nothing
 * stands. It gets the look of its station as soon as the resource pack has it, see {@link BenchPack}.
 */
public final class StationBench {

    /** On the free south wall of the lab, relative to the middle and floor of the station. The best place comes first. */
    static final List<BlockPos> MOON = List.of(
            new BlockPos(StationBlueprint.ROOM_DISTANCE, 1, 7),
            new BlockPos(StationBlueprint.ROOM_DISTANCE - 2, 1, 7),
            new BlockPos(StationBlueprint.ROOM_DISTANCE + 2, 1, 7));

    /** In the dome, beside the bookshelves. */
    static final List<BlockPos> MARS = List.of(
            new BlockPos(-3, 1, PadBlueprint.DOME_Z + 6),
            new BlockPos(3, 1, PadBlueprint.DOME_Z + 6),
            new BlockPos(-4, 1, PadBlueprint.DOME_Z + 5));

    /** Of these on moon and Mars. */
    private static final float NORTH = 180;

    /** The look a bench in a world has, by its name; missing for the normal one. */
    private static final NamespacedKey LOOK = SpaceKeys.of("station_bench_look");

    private final Logger logger;
    private final TaskScheduler scheduler;
    private final BenchBuilder builder;
    private final MainStations stations;
    private final BenchPack pack;
    private final BooleanSupplier enabled;
    private final StationMarker marker = new StationMarker("station_bench");

    /** Worlds in which it is being built. */
    private final Set<UUID> working = ConcurrentHashMap.newKeySet();

    /**
     * @param pack once it is known, {@link #buildMissing} has to be called again
     * @param enabled while it is off nothing is built
     */
    public StationBench(
            Logger logger, TaskScheduler scheduler, MainStations stations, BenchPack pack, BooleanSupplier enabled) {
        this.logger = logger;
        this.scheduler = scheduler;
        this.builder = new BenchBuilder(logger, scheduler);
        this.stations = stations;
        this.pack = pack;
        this.enabled = enabled;
        stations.onReady(this::start);
    }

    /** It was switched on. On the global region. */
    public void buildMissing() {
        Bukkit.getWorlds().forEach(this::start);
    }

    /** What is being done in a world. */
    private record Job(World world, Station station, BenchLook look) {}

    /** Where it can stand, relative to the middle and floor of the station. */
    static List<Spot> places(Planet planet, @Nullable PlanetBase base) {
        if (base != null) return base.benches();
        return (planet == Planet.MARS ? MARS : MOON)
                .stream().map(feet -> new Spot(feet, NORTH)).toList();
    }

    /** On the global region. */
    private void start(World world) {
        if (!this.enabled.getAsBoolean()) return;
        Station station = this.stations.in(world).orElse(null);
        if (station == null) return;
        boolean isBuilt = this.marker.read(world).isPresent();
        BenchLook shown = shown(world);
        BenchLook wanted = this.pack.look(station.planet()).orElse(shown);
        boolean isCurrent = isBuilt && wanted == shown;
        if (isCurrent || !this.working.add(world.getUID())) return;
        List<Spot> places = spots(station);
        Job job = new Job(world, station, wanted);
        (isBuilt
                        ? this.builder.renew(world, places, wanted)
                        : this.builder.build(world, new BenchBuilder.Building("the station", places), wanted))
                .whenComplete((ignored, error) -> this.scheduler.runGlobal(() -> end(job, error)));
    }

    private static List<Spot> spots(Station station) {
        return places(station.planet(), station.base()).stream()
                .map(place -> new Spot(place.feet().plus(station.middle()), place.yaw()))
                .toList();
    }

    /** Where the bench of a world can stand. On the global region. */
    public List<Block> blocks(World world) {
        return this.stations.in(world).map(StationBench::spots).orElse(List.of()).stream()
                .map(Spot::feet)
                .map(feet -> world.getBlockAt(feet.x(), feet.y(), feet.z()))
                .toList();
    }

    private void end(Job job, @Nullable Throwable error) {
        World world = job.world();
        this.working.remove(world.getUID());
        if (error != null) {
            this.logger.log(
                    Level.WARNING,
                    "The suit bench in world " + world.getName() + " could not be built, next try on the next start",
                    error);
            return;
        }
        this.marker.write(world, job.station().entry());
        world.getPersistentDataContainer()
                .set(LOOK, PersistentDataType.STRING, job.look().name());
        // The pack may be known by now
        start(world);
    }

    private static BenchLook shown(World world) {
        String name = world.getPersistentDataContainer().get(LOOK, PersistentDataType.STRING);
        return Arrays.stream(BenchLook.values())
                .filter(look -> look.name().equals(name))
                .findFirst()
                .orElse(BenchLook.NORMAL);
    }
}
