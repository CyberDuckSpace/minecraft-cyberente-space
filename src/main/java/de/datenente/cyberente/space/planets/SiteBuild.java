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
package de.datenente.cyberente.space.planets;

import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.moon.station.BlockPos;
import de.datenente.cyberente.space.moon.station.MoonStation;
import de.datenente.cyberente.space.moon.station.StationChunks;
import de.datenente.cyberente.space.moon.station.StationMarker;
import de.datenente.cyberente.space.moon.station.StationMarker.Entry;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.bukkit.Chunk;
import org.bukkit.World;
import org.bukkit.block.data.BlockData;
import org.jspecify.annotations.Nullable;

/**
 * Builds something once in a world. The order is that of {@link MoonStation}: look at the ground, mark the place, build, mark it as
 * finished. A restart in between goes on there.
 */
public final class SiteBuild {

    private final Logger logger;
    private final TaskScheduler scheduler;
    private final Site site;
    private final BooleanSupplier enabled;
    private final Progress progress;
    private final StationChunks chunks;

    /** Worlds in which it is being planned or built. */
    private final Set<UUID> working = ConcurrentHashMap.newKeySet();

    /**
     * What is built.
     *
     * @param name for the log
     * @param marker remembers the place on the world
     * @param siting finds the place and prepares the ground
     * @param blocks only asked if something is built
     */
    public record Site(String name, StationMarker marker, Siting siting, Supplier<Map<BlockPos, String>> blocks) {}

    /** Told on the global region. */
    public interface Progress {

        /** It stands since an earlier start. */
        void known(World world, Entry entry);

        /** The place is marked, and the first blocks follow or are there from an earlier start; also more than once. */
        default void begun(World world, Entry entry) {}

        /** The blocks of this chunk are placed. On the thread of its region. */
        default void placed(Chunk chunk, Entry entry) {}

        /** The last block is placed. */
        void finished(World world, Entry entry);
    }

    /** @param enabled whether something new is built at the moment */
    public SiteBuild(Logger logger, TaskScheduler scheduler, Site site, BooleanSupplier enabled, Progress progress) {
        this.logger = logger;
        this.scheduler = scheduler;
        this.site = site;
        this.enabled = enabled;
        this.progress = progress;
        this.chunks = new StationChunks(scheduler);
    }

    /** Builds what is missing in this world, or tells that all is there. On the global region. */
    public void start(World world) {
        Entry entry = this.site.marker().read(world).orElse(null);
        if (entry != null && entry.done()) {
            this.progress.known(world, entry);
            return;
        }
        if (entry != null) this.progress.begun(world, entry);
        if (!this.enabled.getAsBoolean() || !this.working.add(world.getUID())) return;
        place(world, entry)
                .thenCompose(place -> build(world, place))
                .whenComplete((ignored, error) -> this.scheduler.runGlobal(() -> {
                    this.working.remove(world.getUID());
                    if (error != null) failed(world, error);
                }));
    }

    /** The world is gone. */
    public void forget(World world) {
        this.working.remove(world.getUID());
    }

    private CompletableFuture<Siting.Place> place(World world, @Nullable Entry entry) {
        if (entry != null) {
            return CompletableFuture.completedFuture(new Siting.Place(entry.site(), entry.floor()));
        }
        return this.site
                .siting()
                .find(world)
                .thenApply(place -> place.orElseThrow(() -> new IllegalStateException("there is no place for it")));
    }

    private CompletableFuture<Void> build(World world, Siting.Place place) {
        Map<BlockPos, BlockData> blocks = MoonStation.parse(this.site.blocks().get());
        Entry entry = new Entry(place.site(), place.floor(), false);
        return this.site
                .siting()
                .plan(world, place, blocks)
                .thenCompose(placements -> onGlobal(() -> {
                            this.site.marker().write(world, entry);
                            this.progress.begun(world, entry);
                            this.logger.info(describe(world, entry) + " is being built");
                        })
                        .thenCompose(ignored ->
                                this.chunks.place(world, placements, chunk -> this.progress.placed(chunk, entry))))
                .thenCompose(ignored -> onGlobal(() -> finish(world, entry)));
    }

    private CompletableFuture<Void> onGlobal(Runnable task) {
        return CompletableFuture.runAsync(task, this.scheduler::runGlobal);
    }

    private void finish(World world, Entry entry) {
        this.site.marker().write(world, entry.finished());
        this.progress.finished(world, entry.finished());
        this.logger.info(describe(world, entry) + " is finished");
    }

    private String describe(World world, Entry entry) {
        return "The " + this.site.name() + " in world " + world.getName() + " at "
                + entry.site().x() + " " + (entry.floor() + 1) + " "
                + entry.site().z();
    }

    private void failed(World world, Throwable error) {
        this.logger.log(
                Level.WARNING,
                "The " + this.site.name() + " in world " + world.getName()
                        + " could not be built, next try on the next start",
                error);
    }
}
