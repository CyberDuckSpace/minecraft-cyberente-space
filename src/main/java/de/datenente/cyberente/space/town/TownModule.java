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

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.bases.BaseSight;
import de.datenente.cyberente.space.bases.TownBase;
import de.datenente.cyberente.space.features.Feature;
import de.datenente.cyberente.space.features.Features;
import de.datenente.cyberente.space.moon.station.BlockPos;
import de.datenente.cyberente.space.moon.station.StationMarker;
import de.datenente.cyberente.space.moon.station.StationMarker.Entry;
import de.datenente.cyberente.space.moon.station.StationSite;
import de.datenente.cyberente.space.moon.station.StationZone;
import de.datenente.cyberente.space.planets.PlanetStation;
import de.datenente.cyberente.space.planets.SiteBuild;
import de.datenente.cyberente.space.town.build.TownBlueprint;
import de.datenente.cyberente.space.town.road.TownRoad;
import de.datenente.cyberente.warps.Warps;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;
import java.util.logging.Logger;
import java.util.stream.Stream;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.world.WorldUnloadEvent;
import org.bukkit.generator.BiomeProvider;

/**
 * Builds the town once near the station of the earth and protects it. Like the stations it stays as it is when it is switched off;
 * where it was never switched on nothing changes.
 */
public final class TownModule implements Listener {

    /** Never change it: the worlds remember their town under this name. */
    private static final String MARK = "quakenburg_town";

    /** Any height at which the biome is the one of the surface. */
    private static final int BIOME_HEIGHT = 70;

    /** So far above or below the ground of the town somebody is still a visitor (blocks). */
    private static final int VISIT_HEIGHT = 24;

    /** The road ends this far outside of the ground of the town. */
    private static final int OUTSIDE = 1;

    private final TaskScheduler scheduler;
    private final PlanetStation station;
    private final StationZone zone;
    private final Towns towns;
    private final TownSigns signs;
    private final Features features;
    private final SiteBuild build;
    private final TownRoad road;
    private final TownWarp warp;

    /** Also the unfinished ones: nobody may build where the town is still growing. */
    private final Map<UUID, Entry> places = new ConcurrentHashMap<>();

    /** Drawing it takes a moment, and most servers never need it. */
    private final Drawing drawing = new Drawing();

    /** The blueprint with what is protected of it, each only made once. */
    private static final class Drawing {

        private record Made(TownBlueprint blueprint, Map<BlockPos, Material> solid) {}

        private volatile Made made;

        private synchronized Made get() {
            if (this.made == null) {
                TownBlueprint blueprint = TownBlueprint.create();
                this.made = new Made(blueprint, StationZone.solid(blueprint.blocks()));
            }
            return this.made;
        }

        TownBlueprint blueprint() {
            return get().blueprint();
        }

        Map<BlockPos, Material> solid() {
            return get().solid();
        }
    }

    /** @param station the one of the earth */
    public TownModule(
            Logger logger,
            TaskScheduler scheduler,
            Features features,
            PlanetStation station,
            StationZone zone,
            Towns towns,
            TownSigns signs) {
        this.scheduler = scheduler;
        this.features = features;
        this.station = station;
        this.zone = zone;
        this.towns = towns;
        this.signs = signs;
        this.warp = new TownWarp(towns, features.when(Feature.DUCK_TOWN));
        TownSiting siting = new TownSiting(scheduler, this::stationSite, zone::isNear, TownModule::biomes);
        this.build = new SiteBuild(
                logger,
                scheduler,
                new SiteBuild.Site(
                        "town Quakenburg",
                        new StationMarker(MARK),
                        siting,
                        () -> this.drawing.blueprint().blocks()),
                features.when(Feature.DUCK_TOWN),
                new Growing());
        this.road = new TownRoad(logger, scheduler, world -> new TownNature(biomes(world)));
    }

    private final class Growing implements SiteBuild.Progress {

        @Override
        public void known(World world, Entry entry) {
            begun(world, entry);
            ready(world, entry);
        }

        @Override
        public void begun(World world, Entry entry) {
            TownModule.this.places.put(world.getUID(), entry);
            TownModule.this.zone.refresh(world);
        }

        @Override
        public void placed(Chunk chunk, Entry entry) {
            TownModule.this.signs.write(
                    chunk, middle(entry), TownModule.this.drawing.blueprint().signs());
        }

        @Override
        public void finished(World world, Entry entry) {
            TownModule.this.places.put(world.getUID(), entry);
            ready(world, entry);
        }
    }

    /** Always the same one, drawn when it is first needed. */
    public TownBlueprint blueprint() {
        return this.drawing.blueprint();
    }

    /** Hidden while the feature is off. */
    public void addWarp(Warps warps, Messages messages, BaseSight sight) {
        this.warp.addTo(warps, messages, sight);
    }

    /** The town for {@code /bases}: empty while it is switched off or not finished. From any thread. */
    public TownBase base(Messages messages) {
        return new TownBase(() -> this.warp.base(messages), this::isVisited);
    }

    /** Whoever flies high above it has not been there. */
    private boolean isVisited(Location place) {
        return this.towns
                .in(place.getWorld())
                .filter(town -> town.isInside(place)
                        && Math.abs(place.getBlockY() - town.middle().y()) <= VISIT_HEIGHT)
                .isPresent();
    }

    /** From now on it follows the station and the switch. */
    public void start() {
        this.zone.add(world -> Stream.ofNullable(this.places.get(world.getUID()))
                .map(entry ->
                        new StationZone.Building(entry.site(), entry.floor(), this.drawing.solid(), Map.of(), false)));
        this.station.onReady(this.build::start);
        this.features.onChange(Feature.DUCK_TOWN, on -> {
            if (on) this.scheduler.runGlobal(() -> this.station.world().ifPresent(this.build::start));
        });
    }

    private static TownSearch.Biomes biomes(World world) {
        BiomeProvider biomes = world.vanillaBiomeProvider();
        return (x, z) -> biomes.getBiome(world, x, BIOME_HEIGHT, z).getKey().getKey();
    }

    private Optional<StationSite> stationSite(World world) {
        return this.station.arrival(world).map(place -> new StationSite(place.getBlockX(), place.getBlockZ(), false));
    }

    private static BlockPos middle(Entry entry) {
        return new BlockPos(entry.site().x(), entry.floor(), entry.site().z());
    }

    private void ready(World world, Entry entry) {
        TownPlace town = new TownPlace(
                world.getUID(), middle(entry), this.drawing.blueprint().layout());
        this.towns.ready(town);
        if (this.features.isOn(Feature.DUCK_TOWN)) layRoad(world, town);
    }

    private void layRoad(World world, TownPlace town) {
        BlockPos middle = town.middle();
        List<BlockPos> gates = TownBlueprint.GATES.stream()
                .flatMap(id -> town.layout().spot(id).stream())
                .map(spot -> outside(spot.feet()).plus(middle))
                .toList();
        Predicate<BlockPos> isClosed =
                pos -> TownBlueprint.GROUND.distance(pos.x() - middle.x(), pos.z() - middle.z()) <= 0
                        || this.station.isFloor(world, pos.x(), pos.z());
        this.station
                .outside(world, middle.x(), middle.z())
                .ifPresent(start -> this.road.lay(world, start, gates, isClosed));
    }

    /** The first column behind the edge of the town in the direction of a gate. */
    private static BlockPos outside(BlockPos gate) {
        double scale = (TownBlueprint.RADIUS + OUTSIDE) / Math.hypot(gate.x(), gate.z());
        return new BlockPos((int) Math.round(gate.x() * scale), 0, (int) Math.round(gate.z() * scale));
    }

    @EventHandler
    public void onWorldUnload(WorldUnloadEvent event) {
        World world = event.getWorld();
        this.places.remove(world.getUID());
        this.build.forget(world);
        this.towns.forget(world);
    }
}
