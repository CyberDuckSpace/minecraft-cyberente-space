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
import de.datenente.cyberente.space.features.Feature;
import de.datenente.cyberente.space.missions.Planet;
import de.datenente.cyberente.space.moon.station.BlockPos;
import de.datenente.cyberente.space.moon.station.MoonStation;
import de.datenente.cyberente.space.moon.station.StationChunks;
import de.datenente.cyberente.space.moon.station.StationMarker;
import de.datenente.cyberente.space.moon.station.StationMarker.Entry;
import de.datenente.cyberente.space.moon.station.StationZone;
import de.datenente.cyberente.space.planets.PlanetBase.Spot;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Stream;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.data.BlockData;
import org.jspecify.annotations.Nullable;

/**
 * Builds the station of a {@link PlanetPlan} once in each of its worlds and knows its places. The order is that of
 * {@link MoonStation}: look at the ground, mark the place, build, mark it as finished. A restart in between goes on there.
 */
public final class PlanetStation {

    /** So far from the arrival on Verdania everything belongs to the station, with its landing pads and the run (blocks). */
    public static final int VERDANIA_RADIUS = VerdaniaBase.STATION_RADIUS;

    private final Logger logger;
    private final TaskScheduler scheduler;
    private final PlanetPlan plan;
    private final BooleanSupplier enabled;
    private final StationMarker marker;
    private final StationChunks chunks;

    /** Worlds whose station is being planned or built. */
    private final Set<UUID> working = ConcurrentHashMap.newKeySet();

    /** The finished ones, by world: unlike the marks they can be read from any thread. */
    private final Map<UUID, Entry> finished = new ConcurrentHashMap<>();

    private final List<Consumer<World>> readyListeners = new CopyOnWriteArrayList<>();

    /** @param enabled whether something new is built at the moment */
    PlanetStation(Logger logger, TaskScheduler scheduler, PlanetPlan plan, BooleanSupplier enabled) {
        this.logger = logger;
        this.scheduler = scheduler;
        this.plan = plan;
        this.enabled = enabled;
        this.marker = new StationMarker(plan.mark());
        this.chunks = new StationChunks(scheduler);
    }

    public Planet planet() {
        return this.plan.planet();
    }

    public Feature feature() {
        return this.plan.feature();
    }

    public Material icon() {
        return this.plan.icon();
    }

    PlanetPlan plan() {
        return this.plan;
    }

    // region Places, from any thread
    /** Where players appear; empty until the station is finished, like all the others. */
    public Optional<Location> arrival(World world) {
        return place(world, this.plan.base().arrival());
    }

    /** In front of its portal. */
    Optional<Location> portal(World world) {
        return place(world, this.plan.base().portal());
    }

    public Optional<Location> leaderPlace(World world) {
        return place(world, this.plan.base().leader());
    }

    public Optional<Location> shopPlace(World world) {
        return place(world, this.plan.base().shop());
    }

    public Optional<Location> buyerPlace(World world) {
        return place(world, this.plan.base().buyer());
    }

    /** Where ships come down, the best first. */
    public List<Location> landing(World world) {
        return this.plan.base().landing().stream()
                .flatMap(pad -> place(world, new Spot(pad, 0)).stream())
                .toList();
    }

    /** Whether a ship can land there at all. */
    public boolean hasPads() {
        return !this.plan.base().landing().isEmpty();
    }

    private Optional<Location> place(World world, @Nullable Spot spot) {
        Entry entry = this.finished.get(world.getUID());
        if (entry == null || spot == null) return Optional.empty();
        BlockPos feet = spot.feet();
        return Optional.of(new Location(
                world,
                entry.site().x() + feet.x() + 0.5,
                entry.floor() + feet.y(),
                entry.site().z() + feet.z() + 0.5,
                spot.yaw(),
                0));
    }

    /** The first loaded world with a finished station. */
    public Optional<World> world() {
        return Bukkit.getWorlds().stream()
                .filter(world -> this.finished.containsKey(world.getUID()))
                .findFirst();
    }

    boolean isIn(World world) {
        return PlanetGenerator.isOf(world, planet().name());
    }

    /** Whether a place is in one of its rooms. */
    boolean isInside(Location place) {
        Entry entry = this.finished.get(place.getWorld().getUID());
        return entry != null
                && this.plan
                        .base()
                        .isInside(new BlockPos(
                                place.getBlockX() - entry.site().x(),
                                place.getBlockY() - entry.floor(),
                                place.getBlockZ() - entry.site().z()));
    }
    // endregion

    /** The station with its surroundings is a protected zone. */
    void protect(StationZone zone) {
        Map<BlockPos, Material> blocks = StationZone.solid(this.plan.base().blocks());
        zone.add(world -> Stream.ofNullable(this.finished.get(world.getUID()))
                .map(entry -> new StationZone.Building(entry.site(), entry.floor(), blocks, Map.of(), true)));
        onReady(zone::refresh);
    }

    /** Runs {@code listener} on the global region for each world whose station is finished, also after a restart. */
    public void onReady(Consumer<World> listener) {
        this.readyListeners.add(listener);
    }

    private void ready(World world, Entry entry) {
        this.finished.put(world.getUID(), entry);
        this.readyListeners.forEach(listener -> listener.accept(world));
    }

    void forget(World world) {
        this.finished.remove(world.getUID());
        this.working.remove(world.getUID());
    }

    // region Building
    /** Builds what is missing in this world, or tells that all is there. On the global region. */
    void start(World world) {
        // Unloaded or deleted in the meantime
        if (Bukkit.getWorld(world.getUID()) == null || !isIn(world)) return;
        Entry entry = this.marker.read(world).orElse(null);
        if (entry != null && entry.done()) {
            ready(world, entry);
            return;
        }
        if (!this.enabled.getAsBoolean() || !this.working.add(world.getUID())) return;
        place(world, entry)
                .thenCompose(place -> build(world, place))
                .whenComplete((ignored, error) -> this.scheduler.runGlobal(() -> {
                    this.working.remove(world.getUID());
                    if (error != null) failed(world, error);
                }));
    }

    private CompletableFuture<Siting.Place> place(World world, @Nullable Entry entry) {
        if (entry != null) {
            return CompletableFuture.completedFuture(new Siting.Place(entry.site(), entry.floor()));
        }
        return this.plan
                .siting()
                .find(world)
                .thenApply(place -> place.orElseThrow(() -> new IllegalStateException("there is no place for it")));
    }

    private CompletableFuture<Void> build(World world, Siting.Place place) {
        Map<BlockPos, BlockData> station = MoonStation.parse(this.plan.base().blocks());
        Entry entry = new Entry(place.site(), place.floor(), false);
        return this.plan
                .siting()
                .plan(world, place, station)
                .thenCompose(placements -> onGlobal(() -> {
                            this.marker.write(world, entry);
                            this.logger.info(describe(world, entry) + " is being built");
                        })
                        .thenCompose(ignored -> this.chunks.place(world, placements, chunk -> {})))
                .thenCompose(ignored -> onGlobal(() -> finish(world, entry)));
    }

    private CompletableFuture<Void> onGlobal(Runnable task) {
        return CompletableFuture.runAsync(task, this.scheduler::runGlobal);
    }

    private void finish(World world, Entry entry) {
        this.marker.write(world, entry.finished());
        ready(world, entry.finished());
        arrival(world).ifPresent(world::setSpawnLocation);
        this.logger.info(describe(world, entry) + " is finished");
    }

    private String describe(World world, Entry entry) {
        return "The station in world " + world.getName() + " at " + entry.site().x() + " " + (entry.floor() + 1) + " "
                + entry.site().z();
    }

    private void failed(World world, Throwable error) {
        this.logger.log(
                Level.WARNING,
                "The station in world " + world.getName() + " could not be built, next try on the next start",
                error);
    }
    // endregion
}
