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
import de.datenente.cyberente.space.moon.MoonRules;
import de.datenente.cyberente.space.moon.air.AirBlock;
import de.datenente.cyberente.space.moon.station.AirBlueprint.Spot;
import de.datenente.cyberente.space.moon.station.StationChunks.Placement;
import de.datenente.cyberente.space.moon.station.StationMarker.Entry;
import de.datenente.cyberente.space.moon.station.StationSite.ChunkPos;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.ChunkSnapshot;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;

/**
 * Puts the {@link AirBlueprint} into finished stations, once per world and also in those from before. Only blocks of the
 * station are replaced; where players have changed something, it stays.
 */
public final class StationAir {

    private static final long PERIOD_TICKS = 20L;

    /** What the generator stands on. */
    private static final Material METAL = Material.IRON_BLOCK;

    private final Logger logger;
    private final TaskScheduler scheduler;
    private final MoonStation station;
    private final LandingPads pads;
    private final StationTunnel tunnel;
    private final BooleanSupplier enabled;
    private final Runnable changed;
    private final StationChunks chunks;

    private final StationMarker inStation = new StationMarker("station_air");
    private final StationMarker inTunnel = new StationMarker("station_tunnel_air");

    /** Worlds in which something is being built, or in which it failed until the next start. */
    private final Set<UUID> busy = ConcurrentHashMap.newKeySet();

    /** @param changed told when there is something new */
    public StationAir(
            Logger logger,
            TaskScheduler scheduler,
            MoonStation station,
            LandingPads pads,
            StationTunnel tunnel,
            BooleanSupplier enabled,
            Runnable changed) {
        this.logger = logger;
        this.scheduler = scheduler;
        this.station = station;
        this.pads = pads;
        this.tunnel = tunnel;
        this.enabled = enabled;
        this.changed = changed;
        this.chunks = new StationChunks(scheduler);
    }

    /**
     * One building that gets its devices.
     *
     * @param before what it was built of, without air
     */
    private record Job(
            World world, StationMarker marker, Entry building, Map<BlockPos, Material> before, AirBlueprint air) {

        BlockPos inWorld(BlockPos pos) {
            StationSite site = this.building.site();
            return new BlockPos(site.x() + pos.x(), this.building.floor() + pos.y(), site.z() + pos.z());
        }
    }

    /** Looks once per second: stations become finished, and the switch may be turned on at any time. */
    public void start() {
        this.scheduler.runGlobalTimer(
                task -> {
                    if (this.enabled.getAsBoolean()) Bukkit.getWorlds().forEach(this::equip);
                },
                PERIOD_TICKS,
                PERIOD_TICKS);
    }

    /** On the global region. */
    private void equip(World world) {
        if (this.busy.contains(world.getUID())) return;
        next(world).ifPresent(job -> {
            this.busy.add(world.getUID());
            prepare(job);
        });
    }

    private Optional<Job> next(World world) {
        if (LandingPads.isMars(world)) {
            return isDone(this.inStation, world)
                    ? Optional.empty()
                    : finished(this.pads.entry(world))
                            .map(entry -> new Job(
                                    world,
                                    this.inStation,
                                    entry,
                                    StationZone.solid(PadBlueprint.station().blocks()),
                                    AirBlueprint.marsStation()));
        }
        if (!MoonRules.isMoon(world)) return Optional.empty();
        if (!isDone(this.inStation, world)) {
            return finished(this.station.entry(world))
                    .map(entry -> new Job(
                            world,
                            this.inStation,
                            entry,
                            StationZone.solid(StationBlueprint.create()),
                            AirBlueprint.moonStation()));
        }
        return isDone(this.inTunnel, world) || !this.tunnel.isFinished(world) ? Optional.empty() : inTunnel(world);
    }

    private Optional<Job> inTunnel(World world) {
        Entry hub = finished(this.station.entry(world)).orElse(null);
        Entry pad = finished(this.pads.entry(world)).orElse(null);
        if (hub == null || pad == null) return Optional.empty();
        int x = pad.site().x() - hub.site().x();
        int z = pad.site().z() - hub.site().z();
        return TunnelBlueprint.create(x, z, pad.floor() - hub.floor()).map(blocks -> {
            Map<BlockPos, String> both = new HashMap<>(StationBlueprint.create());
            both.putAll(blocks);
            AirBlueprint air = AirBlueprint.tunnel(TunnelBlueprint.direction(x, z));
            return new Job(world, this.inTunnel, hub, StationZone.solid(both), air);
        });
    }

    private static Optional<Entry> finished(Optional<Entry> building) {
        return building.filter(Entry::done);
    }

    private static boolean isDone(StationMarker marker, World world) {
        return finished(marker.read(world)).isPresent();
    }

    // region Building
    private void prepare(Job job) {
        // After a restart in between some of the blocks there are already the devices
        boolean resumed = job.marker().read(job.world()).isPresent();
        Set<BlockPos> places = new HashSet<>(job.air().ducts());
        for (Spot spot : job.air().spots()) {
            places.addAll(AirBlocks.base(spot.generator()));
            places.add(spot.generator());
            places.addAll(spot.ducts());
        }
        Set<ChunkPos> needed = new HashSet<>();
        places.forEach(pos -> needed.add(ChunkPos.of(job.inWorld(pos))));
        this.chunks.snapshots(job.world(), List.copyOf(needed)).whenComplete((snapshots, error) -> {
            if (error != null) failed(job, error);
            else this.scheduler.runGlobal(() -> choose(job, new Present(job, snapshots, resumed)));
        });
    }

    /** What stands in the building now. */
    private record Present(Job job, Map<ChunkPos, ChunkSnapshot> chunks, boolean resumed) {

        private Material type(BlockPos relative) {
            BlockPos pos = this.job.inWorld(relative);
            return this.chunks.get(ChunkPos.of(pos)).getBlockType(pos.x() & 15, pos.y(), pos.z() & 15);
        }

        /** Whether this block is as it was built, so it can become {@code wanted}. */
        boolean isOurs(BlockPos pos, Material wanted) {
            Material type = type(pos);
            Material before = this.job.before().get(pos);
            return this.resumed && type == wanted || (before == null ? type.isAir() : type == before);
        }

        boolean isFree(Spot spot) {
            return isOurs(spot.generator(), AirBlock.GENERATOR)
                    && AirBlocks.base(spot.generator()).stream().allMatch(pos -> isOurs(pos, METAL))
                    && spot.ducts().stream().allMatch(pos -> isOurs(pos, AirBlock.DUCT));
        }
    }

    /** On the global region. */
    private void choose(Job job, Present present) {
        Optional<Spot> spot = job.air().spots().stream().filter(present::isFree).findFirst();
        if (spot.isEmpty() && !job.air().spots().isEmpty()) {
            this.logger.warning("No place for the air generator in the station in world "
                    + job.world().getName()
                    + ": players have changed all places for it. An admin can put one beside a duct with /build");
        }
        Map<BlockPos, Material> blocks = new HashMap<>();
        Set<BlockPos> ducts = new HashSet<>(job.air().ducts());
        spot.ifPresent(chosen -> {
            AirBlocks.base(chosen.generator()).forEach(pos -> blocks.put(pos, METAL));
            blocks.put(chosen.generator(), AirBlock.GENERATOR);
            ducts.addAll(chosen.ducts());
        });
        long kept = ducts.stream()
                .filter(pos -> !present.isOurs(pos, AirBlock.DUCT))
                .count();
        ducts.stream()
                .filter(pos -> present.isOurs(pos, AirBlock.DUCT))
                .forEach(pos -> blocks.putIfAbsent(pos, AirBlock.DUCT));
        job.marker()
                .write(
                        job.world(),
                        new Entry(job.building().site(), job.building().floor(), false));
        build(job, blocks, kept);
    }

    private void build(Job job, Map<BlockPos, Material> blocks, long kept) {
        Map<ChunkPos, List<Placement>> placements = new HashMap<>();
        blocks.forEach((relative, type) -> {
            BlockPos pos = job.inWorld(relative);
            placements
                    .computeIfAbsent(ChunkPos.of(pos), chunk -> new ArrayList<>())
                    .add(new Placement(pos, type.createBlockData()));
        });
        this.chunks
                .place(
                        job.world(),
                        placements,
                        chunk -> placements
                                .get(new ChunkPos(chunk.getX(), chunk.getZ()))
                                .forEach(placement -> mark(chunk, placement)))
                .whenComplete((ignored, error) -> {
                    if (error != null) failed(job, error);
                    else this.scheduler.runGlobal(() -> finish(job, kept));
                });
    }

    /** On the region of the chunk. */
    private static void mark(Chunk chunk, Placement placement) {
        BlockPos pos = placement.pos();
        Block block = chunk.getBlock(pos.x() & 15, pos.y(), pos.z() & 15);
        Material type = placement.data().getMaterial();
        if (type == AirBlock.GENERATOR) AirBlock.markGenerator(block);
        else if (type == AirBlock.DUCT) AirBlock.markDuct(block);
    }

    /** On the global region. */
    private void finish(Job job, long kept) {
        job.marker().write(job.world(), job.building().finished());
        this.busy.remove(job.world().getUID());
        this.changed.run();
        String place = job.air().spots().isEmpty() ? "The tunnel" : "The station";
        this.logger.info(place + " in world " + job.world().getName() + " is connected to its air generator"
                + (kept == 0 ? "" : ", without " + kept + " ducts: players have changed something there"));
    }

    private void failed(Job job, Throwable error) {
        this.logger.log(
                Level.WARNING,
                "The air ducts in world " + job.world().getName() + " could not be built, next try on the next start",
                error);
    }
    // endregion
}
