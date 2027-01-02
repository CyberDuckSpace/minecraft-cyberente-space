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
import de.datenente.cyberente.space.moon.terrain.MoonGround;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Stream;
import org.bukkit.ChunkSnapshot;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.data.BlockData;

/**
 * Builds the {@link TunnelBlueprint} once per moon world, as soon as station and landing pad are finished, also in
 * worlds from before. Only where players have built nothing.
 */
public final class StationTunnel {

    private static final int MAX_FILL = 64;

    private final Logger logger;
    private final TaskScheduler scheduler;
    private final MoonStation station;
    private final LandingPads pads;
    private final StationChunks chunks;
    private final StationMarker marker = new StationMarker("station_tunnel");

    /** The roof over the stairs is high enough, see {@link TunnelBlueprint#createWithLowRoof}. */
    private final StationMarker highRoof = new StationMarker("station_tunnel_high_roof");

    /** Worlds whose tunnel is being planned or built. */
    private final Set<UUID> working = ConcurrentHashMap.newKeySet();

    /** The finished tunnels; they never change. */
    private final Map<UUID, StationZone.Building> finished = new ConcurrentHashMap<>();

    public StationTunnel(Logger logger, TaskScheduler scheduler, MoonStation station, LandingPads pads) {
        this.logger = logger;
        this.scheduler = scheduler;
        this.station = station;
        this.pads = pads;
        this.chunks = new StationChunks(scheduler);
        pads.onReady(this::start);
    }

    /** Station, pad and the way between them. */
    private record Plan(Entry station, Entry pad, Map<BlockPos, String> blocks) {}

    /** On the global region. */
    private Optional<Plan> plan(World world) {
        if (LandingPads.isMars(world)) return Optional.empty();
        Entry hub = this.station.entry(world).filter(Entry::done).orElse(null);
        Entry pad = this.pads.entry(world).filter(Entry::done).orElse(null);
        if (hub == null || pad == null) return Optional.empty();
        return TunnelBlueprint.create(
                        pad.site().x() - hub.site().x(),
                        pad.site().z() - hub.site().z(),
                        pad.floor() - hub.floor())
                .map(blocks -> new Plan(hub, pad, blocks));
    }

    /** On the global region. */
    boolean isFinished(World world) {
        return this.marker.read(world).filter(Entry::done).isPresent();
    }

    /** Players must not take it apart. */
    public void protect(StationZone zone) {
        zone.add(world -> {
            StationZone.Building known = this.finished.get(world.getUID());
            if (known != null) return Stream.of(known);
            if (!isFinished(world)) return Stream.empty();
            return plan(world).stream()
                    .map(plan -> new StationZone.Building(plan.station(), StationZone.solid(plan.blocks())))
                    .peek(building -> this.finished.put(world.getUID(), building));
        });
    }

    /** On the global region. */
    private void start(World world) {
        Entry entry = this.marker.read(world).orElse(null);
        if (entry != null && entry.done()) {
            raiseRoof(world, entry);
            return;
        }
        Plan plan = plan(world).orElse(null);
        if (plan == null || !this.working.add(world.getUID())) return;
        Map<BlockPos, BlockData> blocks = MoonStation.parse(plan.blocks());
        Set<ChunkPos> places = ConcurrentHashMap.newKeySet();
        blocks.keySet().forEach(pos -> places.add(ChunkPos.of(inWorld(plan, pos))));
        this.chunks
                .snapshots(world, List.copyOf(places))
                .thenAccept(snapshots -> {
                    // After a restart the blocks there are the unfinished tunnel
                    if (entry == null && !isFree(plan, snapshots)) {
                        this.working.remove(world.getUID());
                        this.logger.info("No tunnel to the landing pad in world " + world.getName()
                                + ": there are player-built blocks on the way");
                        return;
                    }
                    build(world, plan, placements(world, plan, blocks, snapshots));
                })
                .exceptionally(error -> failed(world, error));
    }

    /** Changes what is different in a tunnel from before; blocks of players stay. On the global region. */
    private void raiseRoof(World world, Entry entry) {
        if (this.highRoof.read(world).isPresent()) return;
        Plan plan = plan(world).orElse(null);
        if (plan == null || !this.working.add(world.getUID())) return;
        Map<BlockPos, String> before = lowRoof(plan);
        Map<BlockPos, String> changed = new HashMap<>(plan.blocks());
        changed.entrySet().removeAll(before.entrySet());
        StationZone.Building old = new StationZone.Building(plan.station(), StationZone.solid(before));
        Map<BlockPos, BlockData> blocks = MoonStation.parse(changed);
        Set<ChunkPos> places = new HashSet<>();
        blocks.keySet().forEach(pos -> places.add(ChunkPos.of(inWorld(plan, pos))));
        this.chunks
                .snapshots(world, List.copyOf(places))
                .thenCompose(snapshots -> {
                    Map<ChunkPos, List<Placement>> placements = new HashMap<>();
                    blocks.forEach((relative, data) -> {
                        BlockPos pos = inWorld(plan, relative);
                        Material type = type(snapshots, pos);
                        boolean ours = MoonGround.isNatural(type) || old.has(pos.x(), pos.y(), pos.z(), type);
                        if (ours) add(placements, pos, data);
                    });
                    return this.chunks.place(world, placements, chunk -> {});
                })
                .whenComplete((ignored, error) -> {
                    if (error != null) failed(world, error);
                    else this.scheduler.runGlobal(() -> raised(world, entry));
                });
    }

    private void raised(World world, Entry entry) {
        this.highRoof.write(world, entry);
        this.working.remove(world.getUID());
        this.logger.info("The tunnel in world " + world.getName() + " has a higher roof over its stairs");
    }

    private static Map<BlockPos, String> lowRoof(Plan plan) {
        StationSite pad = plan.pad().site();
        StationSite hub = plan.station().site();
        return TunnelBlueprint.createWithLowRoof(
                        pad.x() - hub.x(),
                        pad.z() - hub.z(),
                        plan.pad().floor() - plan.station().floor())
                .orElseThrow();
    }

    private static BlockPos inWorld(Plan plan, BlockPos pos) {
        StationSite site = plan.station().site();
        return new BlockPos(site.x() + pos.x(), plan.station().floor() + pos.y(), site.z() + pos.z());
    }

    private static Material type(Map<ChunkPos, ChunkSnapshot> snapshots, BlockPos pos) {
        return snapshots.get(ChunkPos.of(pos)).getBlockType(pos.x() & 15, pos.y(), pos.z() & 15);
    }

    /** Whether there is only moon and what belongs to station and pad. */
    private static boolean isFree(Plan plan, Map<ChunkPos, ChunkSnapshot> snapshots) {
        StationZone.Building hub = new StationZone.Building(
                plan.station(),
                StationZone.solid(
                        plan.station().isLarge()
                                ? StationLayout.moon(plan.station()).blocks()
                                : StationBlueprint.createWithOldLab(
                                        plan.station().hasStorageRoom())));
        StationZone.Building pad = new StationZone.Building(
                plan.pad(), StationZone.solid(PadBlueprint.pad().blocks()));
        return plan.blocks().keySet().stream()
                .filter(pos -> !pos.equals(TunnelBlueprint.STONECUTTER))
                .map(pos -> inWorld(plan, pos))
                .allMatch(pos -> {
                    Material type = type(snapshots, pos);
                    return MoonGround.isNatural(type)
                            || hub.has(pos.x(), pos.y(), pos.z(), type)
                            || pad.has(pos.x(), pos.y(), pos.z(), type);
                });
    }

    /** The tunnel and pillars below it where there is no ground. */
    private static Map<ChunkPos, List<Placement>> placements(
            World world, Plan plan, Map<BlockPos, BlockData> blocks, Map<ChunkPos, ChunkSnapshot> snapshots) {
        Map<BlockPos, Integer> lowest = new HashMap<>();
        Map<ChunkPos, List<Placement>> placements = new HashMap<>();
        blocks.forEach((relative, data) -> {
            BlockPos pos = inWorld(plan, relative);
            // Players may have put something there
            if (relative.equals(TunnelBlueprint.STONECUTTER)
                    && !type(snapshots, pos).isAir()) return;
            lowest.merge(new BlockPos(pos.x(), 0, pos.z()), pos.y(), Math::min);
            add(placements, pos, data);
        });
        BlockData ground = Material.END_STONE.createBlockData();
        lowest.forEach((column, bottom) -> {
            int end = Math.max(world.getMinHeight(), bottom - MAX_FILL);
            for (int y = bottom - 1; y >= end; y--) {
                BlockPos pos = new BlockPos(column.x(), y, column.z());
                Material type = type(snapshots, pos);
                if (!type.isAir() && type != Material.SNOW) break;
                add(placements, pos, ground);
            }
        });
        return placements;
    }

    private static void add(Map<ChunkPos, List<Placement>> placements, BlockPos pos, BlockData data) {
        placements.computeIfAbsent(ChunkPos.of(pos), chunk -> new ArrayList<>()).add(new Placement(pos, data));
    }

    private void build(World world, Plan plan, Map<ChunkPos, List<Placement>> placements) {
        this.scheduler.runGlobal(() -> {
            Entry entry = new Entry(plan.station().site(), plan.station().floor(), false);
            this.marker.write(world, entry);
            this.chunks.place(world, placements, chunk -> {}).whenComplete((ignored, error) -> {
                if (error != null) {
                    failed(world, error);
                    return;
                }
                this.scheduler.runGlobal(() -> {
                    this.marker.write(world, entry.finished());
                    this.highRoof.write(world, entry.finished());
                    this.working.remove(world.getUID());
                    this.logger.info("The tunnel to the landing pad in world " + world.getName() + " is finished");
                });
            });
        });
    }

    private Void failed(World world, Throwable error) {
        this.working.remove(world.getUID());
        this.logger.log(
                Level.WARNING,
                "The tunnel in world " + world.getName() + " could not be built, next try on the next start",
                error);
        return null;
    }
}
