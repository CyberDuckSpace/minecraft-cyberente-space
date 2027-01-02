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
import de.datenente.cyberente.space.moon.station.MainStations.Station;
import de.datenente.cyberente.space.moon.station.StationSite.ChunkPos;
import de.datenente.cyberente.space.trash.TrashCan;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.bukkit.Bukkit;
import org.bukkit.ChunkSnapshot;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;

/**
 * Puts a trash can into the main station of each world, new or finished long ago: once per world and only where nothing stands.
 * It takes a place that the {@link StationBench} does not need.
 */
public final class StationTrash {

    private final Logger logger;
    private final TaskScheduler scheduler;
    private final StationChunks chunks;
    private final MainStations stations;
    private final BooleanSupplier enabled;
    private final StationMarker marker = new StationMarker("station_trash_can");

    /** Worlds in which it is being built. */
    private final Set<UUID> working = ConcurrentHashMap.newKeySet();

    /** @param enabled while it is off nothing is built */
    public StationTrash(Logger logger, TaskScheduler scheduler, MainStations stations, BooleanSupplier enabled) {
        this.logger = logger;
        this.scheduler = scheduler;
        this.chunks = new StationChunks(scheduler);
        this.stations = stations;
        this.enabled = enabled;
        stations.onReady(this::start);
    }

    /** It was switched on. On the global region. */
    public void buildMissing() {
        Bukkit.getWorlds().forEach(this::start);
    }

    /** Where the one of a world can stand. On the global region. */
    public List<Block> blocks(World world) {
        return this.stations.in(world).map(StationTrash::places).orElse(List.of()).stream()
                .map(pos -> world.getBlockAt(pos.x(), pos.y(), pos.z()))
                .toList();
    }

    /** In the world, the best first: the bench takes the first of its places, so that one comes last. */
    private static List<BlockPos> places(Station station) {
        List<BlockPos> places = new ArrayList<>(StationBench.places(station.planet(), station.base()).stream()
                .map(place -> place.feet().plus(station.middle()))
                .toList());
        Collections.rotate(places, -1);
        return places;
    }

    /** On the global region. */
    private void start(World world) {
        if (!this.enabled.getAsBoolean() || this.marker.read(world).isPresent()) return;
        Station station = this.stations.in(world).orElse(null);
        if (station == null || !this.working.add(world.getUID())) return;
        List<BlockPos> places = places(station);
        this.chunks
                .snapshots(world, places.stream().map(ChunkPos::of).distinct().toList())
                .thenCompose(snapshots -> build(world, places, snapshots))
                .whenComplete((ignored, error) -> this.scheduler.runGlobal(() -> {
                    this.working.remove(world.getUID());
                    if (error == null) this.marker.write(world, station.entry());
                    else {
                        this.logger.log(
                                Level.WARNING,
                                "The trash can in world " + world.getName()
                                        + " could not be built, next try on the next start",
                                error);
                    }
                }));
    }

    private CompletableFuture<Void> build(World world, List<BlockPos> places, Map<ChunkPos, ChunkSnapshot> snapshots) {
        BlockPos place = places.stream()
                .filter(pos -> type(snapshots, pos).isAir()
                        && type(snapshots, pos.up(1)).isAir())
                .findFirst()
                .orElse(null);
        if (place == null) {
            this.logger.warning("No place for the trash can in the station in world " + world.getName()
                    + ": players have built there. An admin can put one there with /build and /give @s cyberente:"
                    + TrashCan.ID);
            return CompletableFuture.completedFuture(null);
        }
        this.logger.info("Adding a trash can to the station in world " + world.getName());
        return this.chunks.visit(
                world,
                List.of(ChunkPos.of(place)),
                chunk -> TrashCan.place(chunk.getBlock(place.x() & 15, place.y(), place.z() & 15)));
    }

    private static Material type(Map<ChunkPos, ChunkSnapshot> snapshots, BlockPos pos) {
        return snapshots.get(ChunkPos.of(pos)).getBlockType(pos.x() & 15, pos.y(), pos.z() & 15);
    }
}
