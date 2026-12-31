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
import de.datenente.cyberente.space.battery.charging.ChargingPad;
import de.datenente.cyberente.space.moon.station.StationMarker.Entry;
import de.datenente.cyberente.space.moon.station.StationSite.ChunkPos;
import de.datenente.cyberente.space.planets.PlanetBase;
import de.datenente.cyberente.space.planets.PlanetStation;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.bukkit.Bukkit;
import org.bukkit.ChunkSnapshot;
import org.bukkit.Material;
import org.bukkit.World;

/**
 * Makes one block of the floor of each main station a {@link ChargingPad}, in new ones and in those from before: once per
 * world, and only where the floor is still as it was built. Nothing else about the station changes.
 */
public final class StationPads {

    private static final int ROOM = 2;
    private static final int ASIDE = 2;

    private final Logger logger;
    private final TaskScheduler scheduler;
    private final StationChunks chunks;
    private final MoonStation moon;
    private final LandingPads mars;
    private final List<PlanetStation> planets;
    private final BooleanSupplier enabled;
    private final StationMarker marker = new StationMarker("station_charging_pad");

    /** Worlds in which it is being built. */
    private final Set<UUID> working = ConcurrentHashMap.newKeySet();

    /** @param enabled while it is off nothing is built */
    public StationPads(
            Logger logger,
            TaskScheduler scheduler,
            MoonStation moon,
            LandingPads mars,
            List<PlanetStation> planets,
            BooleanSupplier enabled) {
        this.logger = logger;
        this.scheduler = scheduler;
        this.chunks = new StationChunks(scheduler);
        this.moon = moon;
        this.mars = mars;
        this.planets = planets;
        this.enabled = enabled;
        moon.onReady(this::start);
        mars.onReady(this::start);
        planets.forEach(planet -> planet.onReady(this::start));
    }

    /** It was switched on. On the global region. */
    public void buildMissing() {
        Bukkit.getWorlds().forEach(this::start);
    }

    /**
     * A station and where its pad can be.
     *
     * @param floors relative to its middle, the best first
     */
    private record Job(Entry building, Map<BlockPos, String> blocks, List<BlockPos> floors) {

        BlockPos inWorld(BlockPos pos) {
            StationSite site = this.building.site();
            return new BlockPos(site.x() + pos.x(), this.building.floor() + pos.y(), site.z() + pos.z());
        }
    }

    // region Places
    /** In front of the suit bench, clear of generator and ducts. */
    static List<BlockPos> onMoon(Map<BlockPos, String> blocks) {
        List<BlockPos> taken = taken(AirBlueprint.moonStation(), StationBench.MOON);
        return PadPlaces.near(blocks, StationBench.MOON.getFirst(), taken);
    }

    /** In the dome, near the bench. */
    static List<BlockPos> onMars(Map<BlockPos, String> blocks) {
        List<BlockPos> taken = taken(AirBlueprint.marsStation(), StationBench.MARS);
        taken.addAll(List.of(
                PadBlueprint.STATION_SPAWN,
                PadBlueprint.STATION_LEADER,
                PadBlueprint.STATION_SHOP,
                PadBlueprint.STATION_BUYER));
        return PadPlaces.near(blocks, StationBench.MARS.getFirst(), taken);
    }

    private static List<BlockPos> taken(AirBlueprint air, List<BlockPos> benches) {
        List<BlockPos> taken = new ArrayList<>(benches);
        taken.addAll(air.ducts());
        for (AirBlueprint.Spot spot : air.spots()) {
            taken.addAll(AirBlocks.base(spot.generator()));
            taken.addAll(spot.ducts());
        }
        return taken;
    }

    /** Near Nova, where everybody comes by, but not where her customers stand. */
    public static List<BlockPos> onPlanet(PlanetBase base) {
        List<BlockPos> taken = Stream.of(base.arrival(), base.portal(), base.leader(), base.shop(), base.buyer())
                .flatMap(Stream::ofNullable)
                .map(PlanetBase.Spot::feet)
                .toList();
        PlanetBase.Spot shop = base.shop();
        double yaw = Math.toRadians(shop.yaw());
        int x = (int) Math.round(-Math.sin(yaw));
        int z = (int) Math.round(Math.cos(yaw));
        // Ahead of her and to the side
        BlockPos beside = shop.feet().plus(new BlockPos((x - z) * ASIDE, 0, (z + x) * ASIDE));
        return PadPlaces.near(base.blocks(), beside, taken);
    }
    // endregion

    /** Empty without a finished main station. On the global region. */
    private Optional<Job> job(World world) {
        if (LandingPads.isMars(world)) {
            return this.mars.entry(world).filter(Entry::done).map(entry -> {
                Map<BlockPos, String> blocks =
                        PadBlueprint.station(entry.hasStorageRoom()).blocks();
                return new Job(entry, blocks, onMars(blocks));
            });
        }
        Optional<Entry> moonStation = this.moon.entry(world).filter(Entry::done);
        if (moonStation.isPresent()) {
            return moonStation.map(entry -> {
                Map<BlockPos, String> blocks = StationBlueprint.create(entry.hasStorageRoom());
                return new Job(entry, blocks, onMoon(blocks));
            });
        }
        return this.planets.stream()
                .flatMap(planet ->
                        planet
                                .building(world)
                                .map(entry -> new Job(entry, planet.base().blocks(), onPlanet(planet.base())))
                                .stream())
                .findFirst();
    }

    /** On the global region. */
    private void start(World world) {
        if (!this.enabled.getAsBoolean() || this.marker.read(world).isPresent()) return;
        Job job = job(world).orElse(null);
        if (job == null || !this.working.add(world.getUID())) return;
        List<ChunkPos> around = job.floors().stream()
                .map(job::inWorld)
                .map(ChunkPos::of)
                .distinct()
                .toList();
        this.chunks
                .snapshots(world, around)
                .thenCompose(snapshots -> build(world, job, snapshots))
                .whenComplete((ignored, error) -> {
                    this.working.remove(world.getUID());
                    if (error == null) {
                        this.scheduler.runGlobal(() -> this.marker.write(world, job.building()));
                    } else {
                        this.logger.log(
                                Level.WARNING,
                                "The charging pad in the station in world " + world.getName()
                                        + " could not be built, next try on the next start",
                                error);
                    }
                });
    }

    private CompletableFuture<Void> build(World world, Job job, Map<ChunkPos, ChunkSnapshot> snapshots) {
        BlockPos place = job.floors().stream()
                // The server stopped before the mark was written
                .filter(floor -> type(snapshots, job.inWorld(floor)) == ChargingPad.MATERIAL)
                .findFirst()
                .or(() -> job.floors().stream()
                        .filter(floor -> isAsBuilt(job, floor, snapshots))
                        .findFirst())
                .map(job::inWorld)
                .orElse(null);
        if (place == null) {
            this.logger.warning("No place for a charging pad in the station in world " + world.getName()
                    + ": players have changed the floor. An admin can put one there with /build and"
                    + " /give @s cyberente:charging_pad");
            return CompletableFuture.completedFuture(null);
        }
        this.logger.info("Adding a charging pad to the station in world " + world.getName());
        return this.chunks.visit(
                world,
                List.of(ChunkPos.of(place)),
                chunk -> ChargingPad.place(chunk.getBlock(place.x() & 15, place.y(), place.z() & 15)));
    }

    private static boolean isAsBuilt(Job job, BlockPos floor, Map<ChunkPos, ChunkSnapshot> snapshots) {
        BlockPos pos = job.inWorld(floor);
        String built = job.blocks().get(floor).replaceFirst("\\[.*", "");
        return type(snapshots, pos) == Material.matchMaterial(built)
                && IntStream.rangeClosed(1, ROOM)
                        .allMatch(above -> type(snapshots, pos.up(above)).isAir());
    }

    private static Material type(Map<ChunkPos, ChunkSnapshot> snapshots, BlockPos pos) {
        return snapshots.get(ChunkPos.of(pos)).getBlockType(pos.x() & 15, pos.y(), pos.z() & 15);
    }
}
