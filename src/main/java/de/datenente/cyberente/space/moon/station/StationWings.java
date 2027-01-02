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
import de.datenente.cyberente.space.moon.air.AirBlock;
import de.datenente.cyberente.space.moon.station.StationChunks.Placement;
import de.datenente.cyberente.space.moon.station.StationMarker.Entry;
import de.datenente.cyberente.space.moon.station.StationSite.ChunkPos;
import de.datenente.cyberente.space.moon.station.StationWing.Place;
import de.datenente.cyberente.space.moon.terrain.MoonGenerator;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Stream;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.BlockData;
import org.jspecify.annotations.Nullable;

/**
 * Adds the wings to finished main stations, once per world and also to stations from before. Only where players have built
 * nothing: otherwise the station stays as it is, and the next start looks again.
 */
public final class StationWings {

    private final Logger logger;
    private final TaskScheduler scheduler;
    private final MoonStation station;
    private final LandingPads pads;
    private final BooleanSupplier enabled;
    private final Runnable changed;
    private final StationChunks chunks;

    private final List<Consumer<World>> doneListeners = new CopyOnWriteArrayList<>();

    /** Worlds in which a wing is being planned or built. */
    private final Set<UUID> working = ConcurrentHashMap.newKeySet();

    /** Those of them that are looked at once more afterwards: it was switched on again meanwhile. */
    private final Set<UUID> again = ConcurrentHashMap.newKeySet();

    /**
     * @param enabled whether new wings are built at the moment
     * @param changed told when there are new rooms
     */
    public StationWings(
            Logger logger,
            TaskScheduler scheduler,
            MoonStation station,
            LandingPads pads,
            BooleanSupplier enabled,
            Runnable changed) {
        this.logger = logger;
        this.scheduler = scheduler;
        this.station = station;
        this.pads = pads;
        this.enabled = enabled;
        this.changed = changed;
        this.chunks = new StationChunks(scheduler);
        pads.onReady(this::start);
    }

    /**
     * A main station that gets its wings.
     *
     * @param pad the side of its landing pad: there it does not grow
     * @param terrain the ground that belongs to it
     * @param blocks what it is built of
     */
    private record Base(
            World world,
            Entry entry,
            Optional<BlockFace> pad,
            List<StationWing> wings,
            Terrain terrain,
            Map<BlockPos, Material> blocks) {}

    /** A wing at the place that was chosen for it. */
    private record Job(Base base, StationWing wing, Place place, List<Place> finished) {

        StationSite site() {
            StationSite station = this.base.entry().site();
            BlockPos middle = this.place.middle();
            return new StationSite(station.x() + middle.x(), station.z() + middle.z(), false);
        }

        int floor() {
            return this.base.entry().floor();
        }

        Terrain terrain() {
            Terrain ground = this.base.terrain();
            return new Terrain(
                    Area.circle(StationWing.RADIUS), StationWing.TRANSITION, ground.natural(), ground.fill());
        }

        /** Whether this column already belongs to the station. */
        boolean isKept(int dx, int dz) {
            int x = dx + this.place.middle().x();
            int z = dz + this.place.middle().z();
            return this.base.terrain().isFlat(x, z) || this.finished.stream().anyMatch(place -> place.isGround(x, z));
        }

        /** From the station to the middle of this wing. */
        BlockPos fromMiddle(BlockPos pos) {
            BlockPos middle = this.place.middle();
            return new BlockPos(pos.x() - middle.x(), pos.y(), pos.z() - middle.z());
        }

        /** A block that is in the way: built by players, or changed where the wing meets the station. */
        Optional<BlockPos> obstacle(StationSurvey survey) {
            return survey.firstBuilt(floor())
                    .or(() -> this.place.blocks().keySet().stream()
                            .filter(pos -> isChanged(pos, survey.at(fromMiddle(pos), floor())))
                            .map(this::fromMiddle)
                            .map(pos -> survey.world(pos.x(), floor() + pos.y(), pos.z()))
                            .findFirst());
        }

        private boolean isChanged(BlockPos pos, Material type) {
            return !this.base.terrain().natural().test(type)
                    && type != AirBlock.DUCT
                    && !isSame(this.base.blocks().get(pos), type)
                    && this.finished.stream().noneMatch(place -> place.solid().get(pos) == type);
        }

        /** Grass under a wall and trampled fields become dirt by themselves. */
        private static boolean isSame(@Nullable Material built, Material present) {
            boolean isSoil = built == Material.GRASS_BLOCK || built == Material.FARMLAND;
            return built == present || isSoil && present == Material.DIRT;
        }
    }

    // region Asking
    /** Players must not take them apart, not even while they are being built. */
    public void protect(StationZone zone) {
        zone.add(world -> wingsOf(world).stream().flatMap(wing -> {
            Entry marked = marker(wing).read(world).orElse(null);
            Entry base = marked == null ? null : entry(world).orElse(null);
            if (base == null) return Stream.empty();
            return place(wing, base, marked).stream()
                    .map(place -> new StationZone.Building(base.site(), base.floor(), place.solid(), place.crops()));
        }));
    }

    private static List<StationWing> wingsOf(World world) {
        if (LandingPads.isMars(world)) return StationWing.MARS;
        return world.getGenerator() instanceof MoonGenerator ? StationWing.MOON : List.of();
    }

    private Optional<Entry> entry(World world) {
        return (LandingPads.isMars(world) ? this.pads.entry(world) : this.station.entry(world)).filter(Entry::done);
    }

    /** The mark holds the place of the door. */
    private static StationMarker marker(StationWing wing) {
        return new StationMarker(wing.id());
    }

    private static Optional<Place> place(StationWing wing, Entry base, Entry marked) {
        return wing.at(new BlockPos(
                marked.site().x() - base.site().x(),
                0,
                marked.site().z() - base.site().z()));
    }

    private Optional<Base> base(World world) {
        Entry entry = entry(world).orElse(null);
        List<StationWing> wings = wingsOf(world);
        if (entry == null || wings.isEmpty()) return Optional.empty();
        if (LandingPads.isMars(world)) {
            Map<BlockPos, Material> blocks = StationLayout.mars(entry).solid();
            return Optional.of(new Base(world, entry, Optional.empty(), wings, LandingPads.MARS_TERRAIN, blocks));
        }
        Optional<BlockFace> pad = this.pads
                .entry(world)
                .map(place -> TunnelBlueprint.direction(
                        place.site().x() - entry.site().x(),
                        place.site().z() - entry.site().z()));
        Map<BlockPos, Material> blocks = StationLayout.moon(entry).solid();
        return Optional.of(new Base(world, entry, pad, wings, MoonStation.TERRAIN, blocks));
    }
    // endregion

    // region Choosing
    /** It was switched on. On the global region. */
    public void buildMissing() {
        Bukkit.getWorlds().stream()
                .filter(world -> this.pads.entry(world).filter(Entry::done).isPresent())
                .forEach(this::start);
    }

    /** On the global region. */
    private void start(World world) {
        if (!this.enabled.getAsBoolean()) return;
        if (entry(world).filter(Entry::isLarge).isPresent()) {
            // It was built with all of them
            this.doneListeners.forEach(listener -> listener.accept(world));
            return;
        }
        if (!this.working.add(world.getUID())) {
            this.again.add(world.getUID());
            return;
        }
        base(world)
                .ifPresentOrElse(base -> next(base, 0, new ArrayList<>()), () -> this.working.remove(world.getUID()));
    }

    /** Runs {@code listener} on the global region once no more wings are built in a world, also after a restart. */
    void onDone(Consumer<World> listener) {
        this.doneListeners.add(listener);
    }

    /** One wing after the other. On the global region. */
    private void next(Base base, int index, List<Place> finished) {
        World world = base.world();
        if (index >= base.wings().size() || Bukkit.getWorld(world.getUID()) == null) {
            this.working.remove(world.getUID());
            if (this.again.remove(world.getUID()) && this.enabled.getAsBoolean()) {
                start(world);
                return;
            }
            this.doneListeners.forEach(listener -> listener.accept(world));
            return;
        }
        StationWing wing = base.wings().get(index);
        Entry marked = marker(wing).read(world).orElse(null);
        Optional<Place> known = marked == null ? Optional.empty() : place(wing, base.entry(), marked);
        if (marked != null && (marked.done() || known.isEmpty())) {
            known.ifPresent(finished::add);
            next(base, index + 1, finished);
            return;
        }
        if (known.isPresent()) {
            // After a restart; the blocks there are the unfinished wing, so they are not checked
            Job job = new Job(base, wing, known.get(), List.copyOf(finished));
            survey(job, survey -> build(job, survey, index));
            return;
        }
        boolean isPossible = !wing.isExtension() || !finished.isEmpty();
        List<Job> jobs = wing.places().stream()
                .filter(place -> isPossible && isFree(base, place, finished))
                .map(place -> new Job(base, wing, place, List.copyOf(finished)))
                .toList();
        choose(base, jobs, index, finished);
    }

    private static boolean isFree(Base base, Place place, Collection<Place> finished) {
        return base.pad().filter(pad -> pad == place.direction()).isEmpty()
                && finished.stream().noneMatch(other -> other.gate().equals(place.gate()));
    }

    /** Takes the first place where nothing is built. */
    private void choose(Base base, List<Job> jobs, int index, List<Place> finished) {
        if (jobs.isEmpty()) {
            this.logger.info("The station in world " + base.world().getName() + " stays without "
                    + base.wings().get(index).id() + ": something is built on all places for it");
            this.scheduler.runGlobal(() -> next(base, index + 1, finished));
            return;
        }
        Job job = jobs.getFirst();
        survey(job, survey -> {
            BlockPos obstacle = job.obstacle(survey).orElse(null);
            if (obstacle == null) {
                build(job, survey, index);
                return;
            }
            this.logger.info("No room for " + job.wing().id() + " in the "
                    + job.place().direction().name().toLowerCase(Locale.ROOT) + " of the station in world "
                    + base.world().getName() + ": " + survey.describe(obstacle));
            choose(base, jobs.subList(1, jobs.size()), index, finished);
        });
    }

    /** Hands the present blocks to {@code next} on an async thread. */
    private void survey(Job job, Consumer<StationSurvey> next) {
        World world = job.base().world();
        this.chunks
                .survey(world, job.site(), job.terrain(), job::isKept)
                .thenAccept(next)
                .exceptionally(error -> failed(world, error));
    }
    // endregion

    // region Building
    private void build(Job job, StationSurvey survey, int index) {
        Map<BlockPos, BlockData> blocks = new HashMap<>();
        MoonStation.parse(job.place().blocks()).forEach((pos, data) -> blocks.put(job.fromMiddle(pos), data));
        Map<ChunkPos, List<Placement>> placements = survey.placements(job.floor(), blocks);
        World world = job.base().world();
        StationSite station = job.base().entry().site();
        BlockPos gate = job.place().gate();
        Entry entry =
                new Entry(new StationSite(station.x() + gate.x(), station.z() + gate.z(), false), job.floor(), false);
        this.scheduler.runGlobal(() -> {
            marker(job.wing()).write(world, entry);
            this.logger.info("Building " + job.wing().id() + " of the station in world " + world.getName());
            this.chunks
                    .place(
                            world,
                            placements,
                            chunk ->
                                    AirBlock.markBuilt(chunk, placements.get(new ChunkPos(chunk.getX(), chunk.getZ()))))
                    .thenRun(() -> this.scheduler.runGlobal(() -> finish(job, entry, index)))
                    .exceptionally(error -> failed(world, error));
        });
    }

    /** On the global region. */
    private void finish(Job job, Entry entry, int index) {
        World world = job.base().world();
        marker(job.wing()).write(world, entry.finished());
        this.changed.run();
        this.logger.info(
                "The station in world " + world.getName() + " has " + job.wing().id());
        List<Place> finished = new ArrayList<>(job.finished());
        finished.add(job.place());
        next(job.base(), index + 1, finished);
    }

    private Void failed(World world, Throwable error) {
        this.working.remove(world.getUID());
        this.again.remove(world.getUID());
        this.logger.log(
                Level.WARNING,
                "The station in world " + world.getName() + " could not be made larger, next try on the next start",
                error);
        return null;
    }
    // endregion
}
