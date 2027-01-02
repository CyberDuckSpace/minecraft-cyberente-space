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
import de.datenente.cyberente.space.moon.station.StationChunks.Placement;
import de.datenente.cyberente.space.moon.station.StationMarker.Entry;
import de.datenente.cyberente.space.moon.station.StationSite.ChunkPos;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;
import java.util.function.Function;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.bukkit.Bukkit;
import org.bukkit.ChunkSnapshot;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;

/**
 * Puts the {@link StorageCorner} into finished stations from before, once per world and only where nothing stands. Those with
 * a {@link StorageRoom} have everything.
 */
public final class StationStorage {

    private static final Set<Material> FREE = EnumSet.of(Material.AIR, Material.CAVE_AIR, Material.VOID_AIR);

    private final Logger logger;
    private final StationChunks chunks;
    private final TaskScheduler scheduler;
    private final MoonStation station;
    private final LandingPads pads;
    private final BooleanSupplier enabled;
    private final StationMarker marker = new StationMarker("station_storage");

    /** Worlds in which it is being built. */
    private final Set<UUID> working = ConcurrentHashMap.newKeySet();

    /** @param enabled while it is off nothing is built */
    public StationStorage(
            Logger logger, TaskScheduler scheduler, MoonStation station, LandingPads pads, BooleanSupplier enabled) {
        this.logger = logger;
        this.scheduler = scheduler;
        this.chunks = new StationChunks(scheduler);
        this.station = station;
        this.pads = pads;
        this.enabled = enabled;
        station.onReady(this::start);
        pads.onReady(this::start);
    }

    private record Job(World world, Entry building, StorageCorner corner) {

        BlockPos inWorld(BlockPos pos) {
            StationSite site = this.building.site();
            return new BlockPos(site.x() + pos.x(), this.building.floor() + pos.y(), site.z() + pos.z());
        }
    }

    /** It was switched on. On the global region. */
    public void buildMissing() {
        Bukkit.getWorlds().forEach(this::start);
    }

    /** On the global region. */
    private void start(World world) {
        if (!this.enabled.getAsBoolean() || this.marker.read(world).isPresent()) return;
        Job job = job(world).orElse(null);
        if (job == null || !this.working.add(world.getUID())) return;
        Set<ChunkPos> places = new HashSet<>();
        job.corner().chests().keySet().forEach(pos -> places.add(ChunkPos.of(job.inWorld(pos))));
        job.corner().enderChests().forEach(pos -> places.add(ChunkPos.of(job.inWorld(pos))));
        this.chunks
                .snapshots(world, List.copyOf(places))
                .thenCompose(snapshots -> build(job, snapshots))
                .whenComplete((ignored, error) -> {
                    this.working.remove(world.getUID());
                    if (error == null) this.scheduler.runGlobal(() -> this.marker.write(world, job.building()));
                    else {
                        this.logger.log(
                                Level.WARNING,
                                "The storage chests in world " + world.getName()
                                        + " could not be built, next try on the next start",
                                error);
                    }
                });
    }

    /** Where the ender chest of a station from before can stand, whatever is there now. On the global region. */
    public List<Block> enderChests(World world) {
        return job(world).stream()
                .flatMap(job -> job.corner().enderChests().stream().map(job::inWorld))
                .map(pos -> world.getBlockAt(pos.x(), pos.y(), pos.z()))
                .toList();
    }

    private Optional<Job> job(World world) {
        if (LandingPads.isMars(world)) {
            return old(this.pads.entry(world)).map(entry -> new Job(world, entry, StorageCorner.MARS));
        }
        return old(this.station.entry(world)).map(entry -> new Job(world, entry, StorageCorner.MOON));
    }

    private static Optional<Entry> old(Optional<Entry> station) {
        return station.filter(entry -> entry.done() && !entry.hasStorageRoom());
    }

    private CompletableFuture<Void> build(Job job, Map<ChunkPos, ChunkSnapshot> snapshots) {
        Map<ChunkPos, List<Placement>> placements = new HashMap<>();
        Map<BlockPos, String> missing = missing(job.corner(), pos -> type(snapshots, job.inWorld(pos)));
        missing.forEach((relative, block) -> {
            BlockPos pos = job.inWorld(relative);
            placements
                    .computeIfAbsent(ChunkPos.of(pos), chunk -> new ArrayList<>())
                    .add(new Placement(pos, Bukkit.createBlockData(block)));
        });
        boolean hasEnderChest = job.corner().enderChests().stream()
                .anyMatch(pos -> missing.containsKey(pos) || type(snapshots, job.inWorld(pos)) == Material.ENDER_CHEST);
        if (!hasEnderChest) {
            this.logger.warning(
                    "No place for the ender chest in the station in world "
                            + job.world().getName()
                            + ": players have built there. An admin can put one there with /build and assign it with /bases admin chest");
        }
        if (placements.isEmpty()) return CompletableFuture.completedFuture(null);
        this.logger.info("Adding the storage chests to the station in world "
                + job.world().getName());
        return this.chunks.place(job.world(), placements, chunk -> {});
    }

    /** What is missing and has a free place. */
    static Map<BlockPos, String> missing(StorageCorner corner, Function<BlockPos, Material> present) {
        Map<BlockPos, String> missing = new HashMap<>();
        corner.chests().forEach((pos, chest) -> {
            if (FREE.contains(present.apply(pos))) missing.put(pos, chest);
        });
        boolean hasEnderChest =
                corner.enderChests().stream().anyMatch(pos -> present.apply(pos) == Material.ENDER_CHEST);
        if (hasEnderChest) return missing;
        corner.enderChests().stream()
                .filter(pos -> FREE.contains(present.apply(pos)))
                .findFirst()
                .ifPresent(pos -> missing.put(pos, corner.enderChest()));
        return missing;
    }

    private static Material type(Map<ChunkPos, ChunkSnapshot> snapshots, BlockPos pos) {
        return snapshots.get(ChunkPos.of(pos)).getBlockType(pos.x() & 15, pos.y(), pos.z() & 15);
    }
}
