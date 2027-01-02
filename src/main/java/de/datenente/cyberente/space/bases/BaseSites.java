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

import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.missions.Planet;
import de.datenente.cyberente.space.moon.station.StationChunks;
import de.datenente.cyberente.space.moon.station.StationSite.ChunkPos;
import de.datenente.cyberente.space.moon.station.StationZone;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Queue;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.world.ChunkLoadEvent;

/**
 * Finds the places for small bases: in chunks that have just come into being, so nobody can have built there. The first side
 * bases are looked for as soon as a world is there; otherwise there would be no target for missions. One base after the other
 * is built, on the global region.
 */
final class BaseSites implements Listener {

    private static final long PERIOD_TICKS = 40L;

    /** So many side bases a world gets without anybody going there. */
    static final int FIRST_SIDE_BASES = 3;

    /** Places that are looked at for them: in old worlds most are explored. */
    private static final int MAX_TRIES = 12;

    /** Cells around the spawn in which these places lie. */
    private static final int SEARCH_CELLS = 5;

    /** From the middle of a new base to an area of an admin: their zones must not touch. */
    private static final int OWN_BASE_DISTANCE = 80;

    private final Logger logger;
    private final TaskScheduler scheduler;
    private final BaseRegistry registry;
    private final BaseBuilder builder;
    private final StationZone zone;

    /** Whether a planet gets new bases now. */
    private final Predicate<Planet> enabled;

    private final StationChunks chunks;

    /** Something to do in a world. */
    private record Job(World world, Supplier<CompletableFuture<Void>> work) {}

    private final Queue<Job> queue = new ArrayDeque<>();
    private boolean working;

    /** How many places have been looked at, by world. */
    private final Map<UUID, Integer> tries = new ConcurrentHashMap<>();

    /** Unfinished bases are tried again once. */
    private final Set<SmallBase> resumed = new HashSet<>();

    BaseSites(
            Logger logger,
            TaskScheduler scheduler,
            BaseRegistry registry,
            BaseBuilder builder,
            StationZone zone,
            Predicate<Planet> enabled) {
        this.logger = logger;
        this.scheduler = scheduler;
        this.registry = registry;
        this.builder = builder;
        this.zone = zone;
        this.enabled = enabled;
        this.chunks = new StationChunks(scheduler);
    }

    void start() {
        this.scheduler.runGlobalTimer(task -> look(), PERIOD_TICKS, PERIOD_TICKS);
    }

    private static BaseGrid grid(World world) {
        Location spawn = world.getSpawnLocation();
        return new BaseGrid(world.getSeed(), spawn.getBlockX(), spawn.getBlockZ());
    }

    private Optional<Planet> planet(World world) {
        return Planet.of(world).filter(Planet::isAirless).filter(this.enabled);
    }

    /** On the region of the chunk. */
    @EventHandler
    public void onChunkLoad(ChunkLoadEvent event) {
        if (!event.isNewChunk()) return;
        World world = event.getWorld();
        Planet planet = planet(world).orElse(null);
        if (planet == null) return;
        grid(world)
                .inChunk(event.getChunk().getX(), event.getChunk().getZ())
                .ifPresent(spot -> this.scheduler.runGlobal(() -> {
                    if (this.zone.isNearMainStation(world, spot.x(), spot.z(), BaseGrid.STATION_DISTANCE)) return;
                    if (this.zone.isNearArea(world, spot.x(), spot.z(), OWN_BASE_DISTANCE)) return;
                    this.queue.add(new Job(world, () -> this.builder.build(world, planet, spot)));
                    next();
                }));
    }

    // region First bases
    /** Goes on where a restart has interrupted it, then the first side bases. On the global region. */
    private void look() {
        if (this.working) return;
        for (World world : Bukkit.getWorlds()) {
            Planet planet = planet(world).orElse(null);
            if (planet == null) continue;
            List<SmallBase> bases = this.registry.load(world);
            bases.stream()
                    .filter(base -> !base.isDone() && this.resumed.add(base))
                    .forEach(base -> this.queue.add(new Job(world, () -> this.builder.resume(world, planet, base))));
            boolean needsMore = bases.stream().filter(SmallBase::isSide).count() < FIRST_SIDE_BASES;
            if (needsMore && this.queue.isEmpty()) explore(world);
            if (this.working || !this.queue.isEmpty()) break;
        }
        next();
    }

    /** Loads the next place; {@link #onChunkLoad} does the rest if nobody has been there. */
    private void explore(World world) {
        int tried = this.tries.merge(world.getUID(), 1, Integer::sum) - 1;
        if (tried >= MAX_TRIES) return;
        grid(world).sideBasesAround(SEARCH_CELLS).stream()
                .skip(tried)
                .findFirst()
                .map(spot -> List.of(new ChunkPos(spot.x() >> 4, spot.z() >> 4)))
                .ifPresent(
                        chunk -> this.queue.add(new Job(world, () -> this.chunks.visit(world, chunk, loaded -> {}))));
    }
    // endregion

    // region Queue
    /** On the global region. */
    private void next() {
        if (this.working) return;
        Job job = this.queue.poll();
        if (job == null) return;
        // Unloaded or deleted in the meantime
        if (Bukkit.getWorld(job.world().getUID()) == null) {
            next();
            return;
        }
        this.working = true;
        job.work().get().whenComplete((ignored, error) -> {
            if (error != null) {
                this.logger.log(Level.WARNING, "A small base could not be built, next try after a restart", error);
            }
            this.scheduler.runGlobal(() -> {
                this.working = false;
                next();
            });
        });
    }
    // endregion
}
