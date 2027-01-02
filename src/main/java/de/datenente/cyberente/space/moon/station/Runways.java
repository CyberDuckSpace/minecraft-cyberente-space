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
import de.datenente.cyberente.space.missions.Planet;
import de.datenente.cyberente.space.moon.station.StationMarker.Entry;
import de.datenente.cyberente.space.moon.station.StationSite.ChunkPos;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.block.BlockFace;

/**
 * Builds a runway beside the landing pad of a main station, once per world, after its wings have chosen their places. Only
 * where players have built nothing: otherwise there is none, and the next start looks again.
 */
public final class Runways {

    private final Logger logger;
    private final TaskScheduler scheduler;
    private final MoonStation station;
    private final LandingPads pads;
    private final StationChunks chunks;

    /** Holds the middle of the runway. */
    private final StationMarker marker = new StationMarker("runway");

    /** Worlds whose runway is being planned or built. */
    private final Set<UUID> working = ConcurrentHashMap.newKeySet();

    /** The finished ones by world. */
    private final Map<UUID, Runway> finished = new ConcurrentHashMap<>();

    public Runways(Logger logger, TaskScheduler scheduler, MoonStation station, LandingPads pads, StationWings wings) {
        this.logger = logger;
        this.scheduler = scheduler;
        this.station = station;
        this.pads = pads;
        this.chunks = new StationChunks(scheduler);
        pads.onReady(this::remember);
        wings.onDone(this::start);
    }

    /** A place for a runway in its world. */
    private record Job(World world, Entry pad, BlockPos padMiddle, RunwayPlace place) {

        StationSite site() {
            BlockPos middle = this.padMiddle.plus(this.place.middle());
            return new StationSite(middle.x(), middle.z(), false);
        }

        Entry entry() {
            return new Entry(site(), this.pad.floor(), false);
        }

        Terrain terrain() {
            Area ground = this.place.ground();
            return LandingPads.isMars(this.world)
                    ? Terrain.mars(ground, RunwayPlace.TRANSITION)
                    : Terrain.moon(ground, RunwayPlace.TRANSITION);
        }

        /** Whether this column belongs to the pad or to the ground of the station beside the runway. */
        boolean isKept(StationSite station, Terrain stationGround, int dx, int dz) {
            StationSite site = site();
            int toPadX = site.x() + dx - this.padMiddle.x();
            int toPadZ = site.z() + dz - this.padMiddle.z();
            if (Area.circle(PadBlueprint.PAD_RADIUS).distance(toPadX, toPadZ) <= 0) return true;
            return this.place.ground().distance(dx, dz) > 0
                    && stationGround.isFlat(site.x() + dx - station.x(), site.z() + dz - station.z());
        }
    }

    // region Asking
    /** From any thread; empty until it is finished. */
    public Optional<Runway> runway(World world) {
        return Optional.ofNullable(this.finished.get(world.getUID()));
    }

    /** Players must not take it apart, not even while it is being built. */
    public void protect(StationZone zone) {
        zone.add(world -> known(world).stream()
                .flatMap(entry ->
                        place(world, entry).stream().map(place -> new StationZone.Building(entry, place.solid()))));
    }

    private Optional<Entry> known(World world) {
        return this.marker.read(world);
    }

    /** The moon as well if the server gives a world no generator any more: what stands there stays protected. */
    private static Planet planet(World world) {
        return Planet.of(world).orElse(Planet.MOON);
    }

    private Optional<RunwayPlace> place(World world, Entry entry) {
        return pad(world).flatMap(pad -> {
            BlockPos padMiddle = LandingPads.padMiddle(world, pad);
            StationSite site = entry.site();
            BlockPos middle = new BlockPos(site.x() - padMiddle.x(), 0, site.z() - padMiddle.z());
            return RunwayPlace.at(planet(world), middle);
        });
    }

    private Optional<Entry> pad(World world) {
        return this.pads.entry(world).filter(Entry::done);
    }

    /** Also while no new ones are built. On the global region. */
    private void remember(World world) {
        Entry entry = known(world).filter(Entry::done).orElse(null);
        if (entry == null) return;
        place(world, entry)
                .ifPresent(place -> this.finished.put(
                        world.getUID(),
                        new Runway(
                                MoonStation.location(world, entry, place.end(true)),
                                MoonStation.location(world, entry, place.end(false)),
                                2 * RunwayBlueprint.HALF_WIDTH + 1)));
    }
    // endregion

    // region Choosing
    /** On the global region. */
    private void start(World world) {
        // Unloaded or deleted in the meantime
        if (Bukkit.getWorld(world.getUID()) == null) return;
        Entry known = known(world).orElse(null);
        Entry pad = pad(world).orElse(null);
        if (pad == null || known != null && known.done() || !this.working.add(world.getUID())) return;
        BlockPos padMiddle = LandingPads.padMiddle(world, pad);
        if (known == null) {
            List<Job> jobs = RunwayPlace.besides(planet(world), stationSide(world, pad)).stream()
                    .map(place -> new Job(world, pad, padMiddle, place))
                    .toList();
            choose(world, jobs);
            return;
        }
        // After a restart; the blocks there are the unfinished runway, so they are not checked
        place(world, known)
                .map(place -> new Job(world, pad, padMiddle, place))
                .ifPresentOrElse(
                        job -> survey(job, survey -> build(job, survey)), () -> this.working.remove(world.getUID()));
    }

    /** The side of the pad on which the station stands. */
    private BlockFace stationSide(World world, Entry pad) {
        if (LandingPads.isMars(world)) return BlockFace.SOUTH;
        StationSite station = stationSite(world, pad);
        return TunnelBlueprint.direction(
                station.x() - pad.site().x(), station.z() - pad.site().z());
    }

    /** On Mars station and pad are one building. */
    private StationSite stationSite(World world, Entry pad) {
        return LandingPads.isMars(world)
                ? pad.site()
                : this.station.site(world).orElseThrow(() -> new IllegalStateException("a pad without a station"));
    }

    /** Takes the first place where nothing is built. */
    private void choose(World world, List<Job> jobs) {
        if (jobs.isEmpty()) {
            this.working.remove(world.getUID());
            this.logger.info("The station in world " + world.getName()
                    + " stays without a runway: something is built on all places for it");
            return;
        }
        Job job = jobs.getFirst();
        survey(job, survey -> {
            if (survey.isNatural(job.pad().floor())) build(job, survey);
            else this.scheduler.runGlobal(() -> choose(world, jobs.subList(1, jobs.size())));
        });
    }

    /** Hands the present blocks to {@code next} on an async thread. On the global region. */
    private void survey(Job job, Consumer<StationSurvey> next) {
        World world = job.world();
        StationSite station = stationSite(world, job.pad());
        Terrain stationGround = LandingPads.isMars(world)
                ? StationLayout.mars(job.pad()).terrain()
                : this.station
                        .entry(world)
                        .map(entry -> StationLayout.moon(entry).terrain())
                        .orElse(MoonStation.TERRAIN);
        this.chunks
                .survey(world, job.site(), job.terrain(), (dx, dz) -> job.isKept(station, stationGround, dx, dz))
                .thenAccept(next)
                .exceptionally(error -> failed(world, error));
    }
    // endregion

    // region Building
    private void build(Job job, StationSurvey survey) {
        World world = job.world();
        Entry entry = job.entry();
        Map<ChunkPos, List<StationChunks.Placement>> placements =
                survey.placements(entry.floor(), MoonStation.parse(job.place().blocks()));
        this.scheduler.runGlobal(() -> {
            this.marker.write(world, entry);
            this.chunks
                    .place(world, placements, chunk -> {})
                    .thenRun(() -> this.scheduler.runGlobal(() -> finish(world, entry)))
                    .exceptionally(error -> failed(world, error));
        });
    }

    /** On the global region. */
    private void finish(World world, Entry entry) {
        this.marker.write(world, entry.finished());
        this.working.remove(world.getUID());
        remember(world);
        this.logger.info("The runway in world " + world.getName() + " is finished at "
                + entry.site().x() + " " + (entry.floor() + 1) + " "
                + entry.site().z());
    }

    private Void failed(World world, Throwable error) {
        this.working.remove(world.getUID());
        this.logger.log(
                Level.WARNING,
                "The runway in world " + world.getName() + " could not be built, next try on the next start",
                error);
        return null;
    }
    // endregion
}
