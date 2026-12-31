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
import de.datenente.cyberente.space.moon.station.StationMarker;
import de.datenente.cyberente.space.moon.station.StationMarker.Entry;
import de.datenente.cyberente.space.moon.station.StationZone;
import de.datenente.cyberente.space.planets.PlanetBase.Spot;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.logging.Logger;
import java.util.stream.Stream;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.jspecify.annotations.Nullable;

/**
 * Builds the station of a {@link PlanetPlan} once in each of its worlds, see {@link SiteBuild}, and knows its places.
 */
public final class PlanetStation {

    /** So far from the arrival on Verdania everything belongs to the station, with its landing pads and the run (blocks). */
    public static final int VERDANIA_RADIUS = VerdaniaBase.STATION_RADIUS;

    /** No station is wider. */
    private static final int MAX_EDGE = 128;

    private final PlanetPlan plan;
    private final SiteBuild build;

    /** The finished ones, by world: unlike the marks they can be read from any thread. */
    private final Map<UUID, Entry> finished = new ConcurrentHashMap<>();

    private final List<Consumer<World>> readyListeners = new CopyOnWriteArrayList<>();

    /** @param enabled whether something new is built at the moment */
    PlanetStation(Logger logger, TaskScheduler scheduler, PlanetPlan plan, BooleanSupplier enabled) {
        this.plan = plan;
        this.build = new SiteBuild(
                logger,
                scheduler,
                new SiteBuild.Site("station", new StationMarker(plan.mark()), plan.siting(), plan.base()::blocks),
                enabled,
                new SiteBuild.Progress() {
                    @Override
                    public void known(World world, Entry entry) {
                        ready(world, entry);
                    }

                    @Override
                    public void finished(World world, Entry entry) {
                        PlanetStation.this.finished(world, entry);
                    }
                });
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

    /** What it was built of, and where everybody has a place. */
    public PlanetBase base() {
        return this.plan.base();
    }

    /** Where it stands; empty until it is finished. From any thread. */
    public Optional<Entry> building(World world) {
        return Optional.ofNullable(this.finished.get(world.getUID()));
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

    /** On its floor, the first column outside of it in the direction of a place; empty until it is finished. */
    public Optional<BlockPos> outside(World world, int towardsX, int towardsZ) {
        Entry entry = this.finished.get(world.getUID());
        if (entry == null) return Optional.empty();
        double dx = towardsX - entry.site().x();
        double dz = towardsZ - entry.site().z();
        double length = Math.max(1, Math.hypot(dx, dz));
        BlockPos outside = new BlockPos(0, 0, 0);
        boolean wasBlock = true;
        for (int away = 1; away <= MAX_EDGE; away++) {
            BlockPos next = new BlockPos((int) Math.round(dx / length * away), 0, (int) Math.round(dz / length * away));
            boolean isBlock = this.plan.base().blocks().containsKey(next);
            if (wasBlock && !isBlock) outside = next;
            wasBlock = isBlock;
        }
        return Optional.of(outside.plus(
                new BlockPos(entry.site().x(), entry.floor(), entry.site().z())));
    }

    /** Whether its floor has a block in this column; not before it is finished. */
    public boolean isFloor(World world, int x, int z) {
        Entry entry = this.finished.get(world.getUID());
        return entry != null
                && this.plan
                        .base()
                        .blocks()
                        .containsKey(new BlockPos(
                                x - entry.site().x(), 0, z - entry.site().z()));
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
        this.build.forget(world);
    }

    /** Builds what is missing in this world, or tells that all is there. On the global region. */
    void start(World world) {
        // Unloaded or deleted in the meantime
        if (Bukkit.getWorld(world.getUID()) == null || !isIn(world)) return;
        this.build.start(world);
    }

    private void finished(World world, Entry entry) {
        ready(world, entry);
        arrival(world).ifPresent(world::setSpawnLocation);
    }
}
