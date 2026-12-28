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
import de.datenente.cyberente.space.moon.air.AirBlock;
import de.datenente.cyberente.space.moon.station.BlockPos;
import de.datenente.cyberente.space.moon.station.MoonStation;
import de.datenente.cyberente.space.moon.station.StationChunks;
import de.datenente.cyberente.space.moon.station.StationChunks.Placement;
import de.datenente.cyberente.space.moon.station.StationSite;
import de.datenente.cyberente.space.moon.station.StationSite.ChunkPos;
import de.datenente.cyberente.space.moon.station.StationSurvey;
import de.datenente.cyberente.space.moon.station.Terrain;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.OptionalInt;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.logging.Logger;
import java.util.stream.Collectors;
import org.bukkit.Chunk;
import org.bukkit.World;

/**
 * Builds small bases, only on natural ground that is not too steep. A base is in the {@link BaseRegistry} before its first
 * block stands: so it is protected from the start, and goes on after a restart.
 */
final class BaseBuilder {

    /** Higher differences in the ground would need walls around the base. */
    static final int MAX_SLOPE = 10;

    private final Logger logger;
    private final TaskScheduler scheduler;
    private final BaseRegistry registry;
    private final BaseLoot loot;
    private final Consumer<World> added;
    private final Runnable airChanged;
    private final BooleanSupplier needsGenerators;
    private final StationChunks chunks;

    /**
     * @param added told on the global region about a new base, before anything is built
     * @param airChanged told when there are new rooms
     * @param needsGenerators whether rooms need an air generator: otherwise none is left in broken bases
     */
    BaseBuilder(
            Logger logger,
            TaskScheduler scheduler,
            BaseRegistry registry,
            BaseLoot loot,
            Consumer<World> added,
            Runnable airChanged,
            BooleanSupplier needsGenerators) {
        this.logger = logger;
        this.scheduler = scheduler;
        this.registry = registry;
        this.loot = loot;
        this.added = added;
        this.airChanged = airChanged;
        this.needsGenerators = needsGenerators;
        this.chunks = new StationChunks(scheduler);
    }

    /** What is built, relative to the middle and the floor. */
    private record Work(Map<BlockPos, String> blocks, List<BlockPos> chests, List<BlockPos> coins) {}

    // region Choosing
    /** The first good place of a spot; without one there is no base. The future ends when the base stands. */
    CompletableFuture<Void> build(World world, Planet planet, BaseGrid.Spot spot) {
        return build(world, planet, spot.alternatives(), 0);
    }

    private CompletableFuture<Void> build(World world, Planet planet, List<BaseGrid.Spot> spots, int index) {
        if (index >= spots.size()) return CompletableFuture.completedFuture(null);
        BaseGrid.Spot spot = spots.get(index);
        return survey(world, planet, new StationSite(spot.x(), spot.z(), false)).thenCompose(survey -> {
            OptionalInt floor = survey.slope() > MAX_SLOPE ? OptionalInt.empty() : survey.freeFloor();
            return floor.isEmpty()
                    ? build(world, planet, spots, index + 1)
                    : begin(world, planet, spot, survey, floor.getAsInt());
        });
    }

    /** Hands on the present blocks, on an async thread. */
    private CompletableFuture<StationSurvey> survey(World world, Planet planet, StationSite site) {
        Terrain terrain = BasePlan.terrain(planet);
        int minHeight = world.getMinHeight();
        int maxHeight = world.getMaxHeight();
        return this.chunks
                .snapshots(world, site.chunks(terrain))
                .thenApplyAsync(
                        snapshots -> new StationSurvey(site, terrain, snapshots, minHeight, maxHeight),
                        this.scheduler::runAsync);
    }

    private CompletableFuture<Void> begin(
            World world, Planet planet, BaseGrid.Spot spot, StationSurvey survey, int floor) {
        CompletableFuture<Void> done = new CompletableFuture<>();
        this.scheduler.runGlobal(() -> {
            SmallBase base = new SmallBase(
                    spot.kind(),
                    spot.kind() == BaseKind.SIDE ? BaseNames.next(planet, usedNames(world)) : "",
                    spot.layout(),
                    spot.turn(),
                    spot.x(),
                    floor,
                    spot.z(),
                    spot.look(),
                    false,
                    false);
            this.registry.save(world, base);
            this.added.accept(world);
            forward(place(world, planet, base, survey), done);
        });
        return done;
    }

    private Set<String> usedNames(World world) {
        return this.registry.load(world).stream().map(SmallBase::name).collect(Collectors.toSet());
    }

    /** After a restart; the blocks there are the unfinished base, so they are not checked. */
    CompletableFuture<Void> resume(World world, Planet planet, SmallBase base) {
        return survey(world, planet, base.site()).thenCompose(survey -> place(world, planet, base, survey));
    }
    // endregion

    // region Building
    private CompletableFuture<Void> place(World world, Planet planet, SmallBase base, StationSurvey survey) {
        Work work = work(planet, base);
        Map<ChunkPos, List<Placement>> placements = survey.placements(base.floor(), MoonStation.parse(work.blocks()));
        CompletableFuture<Void> done = new CompletableFuture<>();
        this.chunks
                .place(world, placements, chunk -> {
                    AirBlock.markBuilt(chunk, placements.get(new ChunkPos(chunk.getX(), chunk.getZ())));
                    fill(chunk, base, work);
                })
                .whenComplete((ignored, error) -> {
                    if (error != null) done.completeExceptionally(error);
                    else this.scheduler.runGlobal(() -> finish(world, base, done));
                });
        return done;
    }

    private Work work(Planet planet, SmallBase base) {
        BasePlan plan = BasePlan.of(planet, base.layout(), base.turn());
        if (base.isSide()) {
            List<BlockPos> loot = plan.blocks().entrySet().stream()
                    .filter(block -> block.getValue().equals(BaseLayout.LOOT))
                    .map(Map.Entry::getKey)
                    .toList();
            return new Work(plan.blocks(), loot, List.of());
        }
        Ruin ruin = Ruin.of(plan.blocks(), base.look());
        Map<BlockPos, String> blocks = new HashMap<>(ruin.blocks());
        if (!this.needsGenerators.getAsBoolean()) {
            ruin.generator().ifPresent(generator -> blocks.put(generator, "air"));
        }
        return new Work(blocks, ruin.chests(), List.of(ruin.coins()));
    }

    /** On the region of the chunk. */
    private void fill(Chunk chunk, SmallBase base, Work work) {
        for (BlockPos chest : work.chests()) {
            BlockPos pos = base.inWorld(chest);
            if (!ChunkPos.of(pos).equals(new ChunkPos(chunk.getX(), chunk.getZ()))) continue;
            this.loot.put(
                    chunk.getBlock(pos.x() & 15, pos.y(), pos.z() & 15),
                    base.kind(),
                    base.look() + chest.x() * 31L + chest.z(),
                    work.coins().contains(chest));
        }
    }

    /** On the global region. */
    private void finish(World world, SmallBase base, CompletableFuture<Void> done) {
        // Nobody needs to know where a broken one stands
        if (base.isSide()) this.registry.save(world, base.done());
        else this.registry.remove(world, base);
        String kind = base.isSide() ? "Side base " + base.name() : "A broken base";
        this.logger.info(kind + " (" + base.layout().name().toLowerCase(Locale.ROOT) + ") stands in world "
                + world.getName() + " at " + base.x() + " " + (base.floor() + 1) + " " + base.z());
        this.airChanged.run();
        done.complete(null);
    }

    private static void forward(CompletableFuture<Void> from, CompletableFuture<Void> to) {
        from.whenComplete((ignored, error) -> {
            if (error == null) to.complete(null);
            else to.completeExceptionally(error);
        });
    }
    // endregion
}
