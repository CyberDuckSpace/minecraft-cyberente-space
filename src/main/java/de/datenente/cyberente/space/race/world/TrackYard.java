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
package de.datenente.cyberente.space.race.world;

import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.moon.station.BlockPos;
import de.datenente.cyberente.space.moon.station.StationCanvas;
import de.datenente.cyberente.space.moon.station.StationChunks;
import de.datenente.cyberente.space.moon.station.StationChunks.Placement;
import de.datenente.cyberente.space.moon.station.StationSite.ChunkPos;
import de.datenente.cyberente.space.race.track.Track;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.IntStream;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.World;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;

/**
 * Builds the tracks into the race world and takes them away, chunk by chunk. Several can be there at once, each on a
 * {@link TrackSite} of its own. From any thread.
 */
public final class TrackYard {

    /** So many races can run at once. */
    static final int SITES = 8;

    /** Chunks that are built at the same time: the longest track is there within ten seconds. */
    private static final int LANES = 6;

    private final Logger logger;
    private final StationChunks chunks;
    private final Supplier<Optional<World>> world;

    /** Sites with something on them; one that could not be cleared stays until the world is new. */
    private final BitSet taken = new BitSet(SITES);

    /** The world the sites are taken in. */
    private Optional<World> current = Optional.empty();

    public TrackYard(Logger logger, TaskScheduler scheduler, Supplier<Optional<World>> world) {
        this.logger = logger;
        this.chunks = new StationChunks(scheduler);
        this.world = world;
    }

    /** Takes a free site; empty if there is none, or no world. */
    public synchronized Optional<TrackSite> take() {
        Optional<World> now = this.world.get();
        if (now.isEmpty()) return Optional.empty();
        if (!now.equals(this.current)) {
            this.current = now;
            this.taken.clear();
        }
        int index = this.taken.nextClearBit(0);
        if (index >= SITES) return Optional.empty();
        this.taken.set(index);
        return Optional.of(new TrackSite(now.get(), index));
    }

    /** For a site on which nothing is or was. */
    public synchronized void giveBack(TrackSite site) {
        if (this.current.filter(site.world()::equals).isPresent()) this.taken.clear(site.index());
    }

    /** Ends when the whole track is there. */
    public CompletableFuture<Void> build(TrackSite site, Track track) {
        Map<String, BlockData> parsed = new HashMap<>();
        return place(site, track, block -> parsed.computeIfAbsent(block, Bukkit::createBlockData), chunk -> {});
    }

    /** Takes everything away, also what stands or lies there; then the site is free again. */
    public CompletableFuture<Void> remove(TrackSite site, Track track) {
        BlockData air = Bukkit.createBlockData(StationCanvas.AIR);
        return place(site, track, block -> air, TrackYard::sweep).whenComplete((ignored, error) -> {
            if (error == null) giveBack(site);
            else this.logger.log(Level.WARNING, "A race track is still there, until the next start", error);
        });
    }

    private static void sweep(Chunk chunk) {
        for (Entity entity : chunk.getEntities()) {
            if (!(entity instanceof Player)) entity.remove();
        }
    }

    @FunctionalInterface
    private interface Parser {
        BlockData parse(String block);
    }

    private CompletableFuture<Void> place(TrackSite site, Track track, Parser parser, Consumer<Chunk> finish) {
        List<Map<ChunkPos, List<Placement>>> lanes = lanes(site, track.blocks(), parser);
        return CompletableFuture.allOf(lanes.stream()
                .map(lane -> this.chunks.place(site.world(), lane, finish))
                .toArray(CompletableFuture<?>[]::new));
    }

    private static List<Map<ChunkPos, List<Placement>>> lanes(
            TrackSite site, Map<BlockPos, String> blocks, Parser parser) {
        Map<ChunkPos, List<Placement>> all = new HashMap<>();
        blocks.forEach((relative, block) -> {
            BlockPos pos = site.inWorld(relative);
            all.computeIfAbsent(ChunkPos.of(pos), chunk -> new ArrayList<>())
                    .add(new Placement(pos, parser.parse(block)));
        });
        List<Map<ChunkPos, List<Placement>>> lanes = IntStream.range(0, LANES)
                .<Map<ChunkPos, List<Placement>>>mapToObj(lane -> new HashMap<>())
                .toList();
        int next = 0;
        for (Map.Entry<ChunkPos, List<Placement>> chunk : all.entrySet()) {
            lanes.get(next++ % LANES).put(chunk.getKey(), chunk.getValue());
        }
        return lanes;
    }
}
