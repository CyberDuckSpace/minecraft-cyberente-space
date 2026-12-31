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
package de.datenente.cyberente.space.town;

import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.moon.station.StationSite;
import de.datenente.cyberente.space.moon.station.StationSite.ChunkPos;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.stream.IntStream;
import org.bukkit.Location;
import org.bukkit.World;

/**
 * Sorts out the places where players have been for longer than it takes to walk by. The game counts for each chunk how long
 * somebody was near; that also tells of buildings that look like the landscape, like a hut of dirt.
 */
final class LonelyPlaces {

    /** All players together, since the chunk exists. */
    static final long MAX_VISITED_TICKS = 60 * 20L;

    private static final int SAMPLE = 11;

    private final TaskScheduler scheduler;

    LonelyPlaces(TaskScheduler scheduler) {
        this.scheduler = scheduler;
    }

    /** The first ones that are lonely, at most {@code wanted}. The future ends on any thread. */
    CompletableFuture<List<StationSite>> first(World world, List<StationSite> sites, int wanted) {
        return look(world, sites, 0, wanted, new ArrayList<>());
    }

    private CompletableFuture<List<StationSite>> look(
            World world, List<StationSite> sites, int index, int wanted, List<StationSite> found) {
        if (index >= sites.size() || found.size() >= wanted) return CompletableFuture.completedFuture(found);
        StationSite site = sites.get(index);
        return isLonely(world, site).thenCompose(lonely -> {
            if (lonely) found.add(site);
            return look(world, sites, index + 1, wanted, found);
        });
    }

    /** A few chunks first: in explored land most places are out after that. */
    private CompletableFuture<Boolean> isLonely(World world, StationSite site) {
        List<ChunkPos> chunks = site.chunks(TownGround.TERRAIN);
        List<ChunkPos> some = IntStream.range(0, chunks.size())
                .filter(i -> i % SAMPLE == 0)
                .mapToObj(chunks::get)
                .toList();
        return areLonely(world, some)
                .thenCompose(lonely -> lonely ? areLonely(world, chunks) : CompletableFuture.completedFuture(false));
    }

    private CompletableFuture<Boolean> areLonely(World world, List<ChunkPos> chunks) {
        List<CompletableFuture<Long>> visits =
                chunks.stream().map(chunk -> visitedTicks(world, chunk)).toList();
        return CompletableFuture.allOf(visits.toArray(CompletableFuture[]::new))
                .thenApplyAsync(
                        ignored -> visits.stream().allMatch(visit -> visit.join() <= MAX_VISITED_TICKS),
                        this.scheduler::runAsync);
    }

    /** On the region of the chunk; one that was never made is not made for this. */
    private CompletableFuture<Long> visitedTicks(World world, ChunkPos pos) {
        CompletableFuture<Long> ticks = new CompletableFuture<>();
        Location place = new Location(world, pos.x() << 4, 0, pos.z() << 4);
        this.scheduler.runAt(place, () -> {
            if (!world.isChunkGenerated(pos.x(), pos.z())) {
                ticks.complete(0L);
                return;
            }
            world.getChunkAtAsync(pos.x(), pos.z(), false).whenComplete((chunk, error) -> {
                if (error != null) ticks.completeExceptionally(error);
                else ticks.complete(chunk == null ? 0L : chunk.getInhabitedTime());
            });
        });
        return ticks;
    }
}
