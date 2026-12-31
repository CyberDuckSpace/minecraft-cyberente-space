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
package de.datenente.cyberente.space.town.road;

import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.SpaceKeys;
import de.datenente.cyberente.space.moon.station.BlockPos;
import de.datenente.cyberente.space.moon.station.MoonStation;
import de.datenente.cyberente.space.moon.station.StationChunks;
import de.datenente.cyberente.space.moon.station.StationChunks.Placement;
import de.datenente.cyberente.space.moon.station.StationSite.ChunkPos;
import de.datenente.cyberente.space.town.road.RoadSearch.Column;
import de.datenente.cyberente.space.town.road.RoadSearch.Place;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Collectors;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.persistence.PersistentDataType;

/** Lays the road from the station to the town, once. It is no part of the town: players may change it. */
public final class TownRoad {

    private static final NamespacedKey LAID = SpaceKeys.of("quakenburg_road");

    /** So far beside the straight line the road may go around something. */
    private static final int ASIDE = 56;

    /** So many blocks the road is cut into a slope or raised over a hole. */
    private static final int MOST_WORK = 12;

    private static final int CHUNK = 16;

    private final Logger logger;
    private final TaskScheduler scheduler;
    private final StationChunks chunks;
    private final Function<World, Nature> natures;

    private final Set<UUID> working = ConcurrentHashMap.newKeySet();

    /** What lies and grows in a landscape by itself; everything else somebody has built. */
    @FunctionalInterface
    public interface Nature {
        boolean has(int x, int z, Material type);
    }

    /** @param natures of a world, one for each road and then only for one thread */
    public TownRoad(Logger logger, TaskScheduler scheduler, Function<World, Nature> natures) {
        this.logger = logger;
        this.scheduler = scheduler;
        this.chunks = new StationChunks(scheduler);
        this.natures = natures;
    }

    /**
     * If there is none yet. On the global region.
     *
     * @param start just outside of the station
     * @param ends just outside of the gates of the town
     * @param isClosed the ground of the station and the town, at any height: the road changes nothing there
     */
    public void lay(World world, BlockPos start, List<BlockPos> ends, Predicate<BlockPos> isClosed) {
        if (world.getPersistentDataContainer().has(LAID) || !this.working.add(world.getUID())) return;
        Set<Column> gates = ends.stream().map(TownRoad::column).collect(Collectors.toUnmodifiableSet());
        Nature nature = this.natures.apply(world);
        int minHeight = world.getMinHeight();
        int maxHeight = world.getMaxHeight();
        this.chunks
                .snapshots(world, chunks(start, ends))
                .thenApplyAsync(
                        snapshots -> {
                            RoadLand land = new RoadLand(
                                    snapshots,
                                    nature,
                                    at -> isClosed.test(new BlockPos(at.x(), start.y(), at.z())),
                                    minHeight,
                                    maxHeight);
                            return RoadPlan.of(find(column(start), gates, land), land);
                        },
                        this.scheduler::runAsync)
                .thenCompose(plan -> place(world, plan))
                .whenComplete((ignored, error) -> {
                    this.working.remove(world.getUID());
                    if (error == null) return;
                    this.logger.log(Level.WARNING, "The road to the town could not be laid", error);
                });
    }

    /** Over the ground as it is; only if there is no such way with cuts, ramps and bridges. */
    static List<Place> find(Column start, Set<Column> gates, RoadSearch.Land land) {
        List<Place> road = RoadSearch.find(start, gates, land, 0);
        return road.isEmpty() ? RoadSearch.find(start, gates, land, MOST_WORK) : road;
    }

    /** The lamps come last: what stands beside a road that is half done would be in the way of its other half. */
    private CompletableFuture<Void> place(World world, RoadPlan plan) {
        if (plan.way().isEmpty()) {
            this.logger.info("There is no way for a road to the town in world " + world.getName() + ", only the warp");
            return CompletableFuture.completedFuture(null);
        }
        return onGlobal(() -> sort(plan.way()))
                .thenCompose(way -> this.chunks.place(world, way, chunk -> {}))
                .thenCompose(ignored -> onGlobal(() -> {
                    world.getPersistentDataContainer().set(LAID, PersistentDataType.BOOLEAN, true);
                    this.logger.info("The road to the town in world " + world.getName() + " is finished");
                    return sort(plan.lamps());
                }))
                .thenCompose(lamps -> this.chunks.place(world, lamps, chunk -> {}));
    }

    private <T> CompletableFuture<T> onGlobal(Supplier<T> task) {
        return CompletableFuture.supplyAsync(task, this.scheduler::runGlobal);
    }

    private static Map<ChunkPos, List<Placement>> sort(Map<BlockPos, String> blocks) {
        Map<ChunkPos, List<Placement>> sorted = new HashMap<>();
        MoonStation.parse(blocks)
                .forEach((pos, data) -> sorted.computeIfAbsent(ChunkPos.of(pos), chunk -> new ArrayList<>())
                        .add(new Placement(pos, data)));
        return sorted;
    }

    private static Column column(BlockPos pos) {
        return new Column(pos.x(), pos.z());
    }

    /** Around the straight line to the farthest gate. */
    static List<ChunkPos> chunks(BlockPos start, Collection<BlockPos> ends) {
        List<BlockPos> all = new ArrayList<>(ends);
        all.add(start);
        int west = all.stream().mapToInt(BlockPos::x).min().orElseThrow() - ASIDE;
        int east = all.stream().mapToInt(BlockPos::x).max().orElseThrow() + ASIDE;
        int north = all.stream().mapToInt(BlockPos::z).min().orElseThrow() - ASIDE;
        int south = all.stream().mapToInt(BlockPos::z).max().orElseThrow() + ASIDE;
        List<ChunkPos> chunks = new ArrayList<>();
        for (int x = west >> 4; x <= east >> 4; x++) {
            for (int z = north >> 4; z <= south >> 4; z++) {
                int middleX = x * CHUNK + CHUNK / 2;
                int middleZ = z * CHUNK + CHUNK / 2;
                boolean isNear = ends.stream().anyMatch(end -> distance(start, end, middleX, middleZ) <= ASIDE);
                if (isNear) chunks.add(new ChunkPos(x, z));
            }
        }
        return chunks;
    }

    private static double distance(BlockPos from, BlockPos to, int x, int z) {
        double dx = to.x() - from.x();
        double dz = to.z() - from.z();
        double length = Math.max(1, dx * dx + dz * dz);
        double along = Math.clamp(((x - from.x()) * dx + (z - from.z()) * dz) / length, 0, 1);
        return Math.hypot(from.x() + along * dx - x, from.z() + along * dz - z);
    }
}
