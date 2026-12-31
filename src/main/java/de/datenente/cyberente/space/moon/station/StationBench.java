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
import de.datenente.cyberente.space.moon.station.StationSite.ChunkPos;
import de.datenente.cyberente.space.planets.PlanetBase;
import de.datenente.cyberente.space.planets.PlanetBase.Spot;
import de.datenente.cyberente.space.suit.bench.BenchBlock;
import de.datenente.cyberente.space.suit.bench.BenchLook;
import de.datenente.cyberente.space.suit.bench.BenchPack;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import java.util.logging.Level;
import java.util.logging.Logger;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.ChunkSnapshot;
import org.bukkit.Material;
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
    private final StationChunks chunks;
    private final MainStations stations;
    private final BenchPack pack;
    private final BooleanSupplier enabled;
    private final Supplier<List<Component>> text;
    private final StationMarker marker = new StationMarker("station_bench");
    /** Whether the sign has the present name of the bench. */
    private final StationMarker signMarker = new StationMarker("station_bench_sign");

    /** Worlds in which it is being built. */
    private final Set<UUID> working = ConcurrentHashMap.newKeySet();

    /**
     * @param pack once it is known, {@link #buildMissing} has to be called again
     * @param enabled while it is off nothing is built
     * @param text for the sign
     */
    public StationBench(
            Logger logger,
            TaskScheduler scheduler,
            MainStations stations,
            BenchPack pack,
            BooleanSupplier enabled,
            Supplier<List<Component>> text) {
        this.logger = logger;
        this.scheduler = scheduler;
        this.chunks = new StationChunks(scheduler);
        this.stations = stations;
        this.pack = pack;
        this.enabled = enabled;
        this.text = text;
        stations.onReady(this::start);
    }

    /** It was switched on. On the global region. */
    public void buildMissing() {
        Bukkit.getWorlds().forEach(this::start);
    }

    /**
     * What to do in a world.
     *
     * @param places in the world, the best first
     */
    private record Job(World world, Station station, List<Spot> places, BenchLook look) {

        List<ChunkPos> chunks() {
            return this.places.stream()
                    .map(place -> ChunkPos.of(place.feet()))
                    .distinct()
                    .toList();
        }
    }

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
        boolean isCurrent = isBuilt && this.signMarker.read(world).isPresent() && wanted == shown;
        if (isCurrent || !this.working.add(world.getUID())) return;
        List<Spot> places = places(station.planet(), station.base()).stream()
                .map(place -> new Spot(place.feet().plus(station.middle()), place.yaw()))
                .toList();
        Job job = new Job(world, station, places, wanted);
        this.chunks
                .snapshots(world, job.chunks())
                .thenCompose(snapshots -> isBuilt ? renew(job) : build(job, snapshots))
                .whenComplete((ignored, error) -> this.scheduler.runGlobal(() -> end(job, error)));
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
        this.signMarker.write(world, job.station().entry());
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

    private CompletableFuture<Void> build(Job job, Map<ChunkPos, ChunkSnapshot> snapshots) {
        String world = job.world().getName();
        Spot place = job.places().stream()
                .filter(spot -> BenchBlock.fits(
                        type(snapshots, spot.feet()),
                        type(snapshots, spot.feet().up(1))))
                .findFirst()
                .orElse(null);
        if (place == null) {
            this.logger.warning("No place for the suit bench in the station in world " + world
                    + ": players have built there. An admin can put one there with /build and"
                    + " /give @s cyberente:suit_bench");
            return CompletableFuture.completedFuture(null);
        }
        this.logger.info("Adding a suit bench to the station in world " + world);
        return this.chunks.visit(
                job.world(),
                List.of(ChunkPos.of(place.feet())),
                chunk -> BenchBlock.place(block(chunk, place), place.look(), job.look(), this.text.get()));
    }

    /** Gives a bench its present look; those from before Space 2.4.0 also have their old name on the sign. */
    private CompletableFuture<Void> renew(Job job) {
        return this.chunks.visit(
                job.world(),
                job.chunks(),
                chunk -> job.places().stream()
                        .filter(place -> ChunkPos.of(place.feet()).equals(new ChunkPos(chunk.getX(), chunk.getZ())))
                        .map(place -> block(chunk, place))
                        .forEach(bench -> {
                            BenchBlock.restyle(bench, job.look());
                            BenchBlock.renameSign(bench, this.text.get());
                        }));
    }

    private static Block block(Chunk chunk, Spot place) {
        BlockPos pos = place.feet();
        return chunk.getBlock(pos.x() & 15, pos.y(), pos.z() & 15);
    }

    private static Material type(Map<ChunkPos, ChunkSnapshot> snapshots, BlockPos pos) {
        return snapshots.get(ChunkPos.of(pos)).getBlockType(pos.x() & 15, pos.y(), pos.z() & 15);
    }
}
