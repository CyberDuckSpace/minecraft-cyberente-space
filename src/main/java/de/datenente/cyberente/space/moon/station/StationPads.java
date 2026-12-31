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

import de.datenente.cyberente.space.moon.station.StationMarker.Entry;
import de.datenente.cyberente.space.planets.PlanetBase;
import de.datenente.cyberente.space.planets.PlanetStation;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;
import java.util.stream.Stream;
import org.bukkit.Bukkit;
import org.bukkit.World;

/**
 * Gives each main station a charging pad with the {@link PadBuilder}, new ones and those from before: once per world.
 */
public final class StationPads {

    private static final int ASIDE = 2;

    private final PadBuilder builder;
    private final MoonStation moon;
    private final LandingPads mars;
    private final List<PlanetStation> planets;
    private final BooleanSupplier enabled;
    private final StationMarker marker = new StationMarker("station_charging_pad");

    /** Worlds in which it is being built. */
    private final Set<UUID> working = ConcurrentHashMap.newKeySet();

    /** @param enabled while it is off nothing is built */
    public StationPads(
            PadBuilder builder,
            MoonStation moon,
            LandingPads mars,
            List<PlanetStation> planets,
            BooleanSupplier enabled) {
        this.builder = builder;
        this.moon = moon;
        this.mars = mars;
        this.planets = planets;
        this.enabled = enabled;
        moon.onReady(this::start);
        mars.onReady(this::start);
        planets.forEach(planet -> planet.onReady(this::start));
    }

    /** It was switched on. On the global region. */
    public void buildMissing() {
        Bukkit.getWorlds().forEach(this::start);
    }

    /** A station and what is needed to build its pad. */
    private record Job(Entry entry, PadBuilder.Building building) {

        static Job of(Entry entry, Map<BlockPos, String> blocks, List<BlockPos> floors) {
            StationSite site = entry.site();
            BlockPos middle = new BlockPos(site.x(), entry.floor(), site.z());
            return new Job(entry, new PadBuilder.Building("the station", middle, blocks, floors));
        }
    }

    // region Places
    /** In front of the suit bench, clear of generator and ducts. */
    static List<BlockPos> onMoon(Map<BlockPos, String> blocks) {
        List<BlockPos> taken = taken(AirBlueprint.moonStation(), StationBench.MOON);
        return PadPlaces.near(blocks, StationBench.MOON.getFirst(), taken);
    }

    /** In the dome, near the bench. */
    static List<BlockPos> onMars(Map<BlockPos, String> blocks) {
        List<BlockPos> taken = taken(AirBlueprint.marsStation(), StationBench.MARS);
        taken.addAll(List.of(
                PadBlueprint.STATION_SPAWN,
                PadBlueprint.STATION_LEADER,
                PadBlueprint.STATION_SHOP,
                PadBlueprint.STATION_BUYER));
        return PadPlaces.near(blocks, StationBench.MARS.getFirst(), taken);
    }

    private static List<BlockPos> taken(AirBlueprint air, List<BlockPos> benches) {
        List<BlockPos> taken = new ArrayList<>(benches);
        taken.addAll(air.ducts());
        for (AirBlueprint.Spot spot : air.spots()) {
            taken.addAll(AirBlocks.base(spot.generator()));
            taken.addAll(spot.ducts());
        }
        return taken;
    }

    /** Near Nova, where everybody comes by, but not where her customers stand. */
    public static List<BlockPos> onPlanet(PlanetBase base) {
        List<BlockPos> taken = Stream.of(base.arrival(), base.portal(), base.leader(), base.shop(), base.buyer())
                .flatMap(Stream::ofNullable)
                .map(PlanetBase.Spot::feet)
                .toList();
        PlanetBase.Spot shop = base.shop();
        double yaw = Math.toRadians(shop.yaw());
        int x = (int) Math.round(-Math.sin(yaw));
        int z = (int) Math.round(Math.cos(yaw));
        // Ahead of her and to the side
        BlockPos beside = shop.feet().plus(new BlockPos((x - z) * ASIDE, 0, (z + x) * ASIDE));
        return PadPlaces.near(base.blocks(), beside, taken);
    }
    // endregion

    /** Empty without a finished main station. On the global region. */
    private Optional<Job> job(World world) {
        if (LandingPads.isMars(world)) {
            return this.mars.entry(world).filter(Entry::done).map(entry -> {
                Map<BlockPos, String> blocks =
                        PadBlueprint.station(entry.hasStorageRoom()).blocks();
                return Job.of(entry, blocks, onMars(blocks));
            });
        }
        Optional<Entry> moonStation = this.moon.entry(world).filter(Entry::done);
        if (moonStation.isPresent()) {
            return moonStation.map(entry -> {
                Map<BlockPos, String> blocks = StationBlueprint.create(entry.hasStorageRoom());
                return Job.of(entry, blocks, onMoon(blocks));
            });
        }
        return this.planets.stream()
                .flatMap(planet ->
                        planet
                                .building(world)
                                .map(entry -> Job.of(entry, planet.base().blocks(), onPlanet(planet.base())))
                                .stream())
                .findFirst();
    }

    /** On the global region. */
    private void start(World world) {
        if (!this.enabled.getAsBoolean() || this.marker.read(world).isPresent()) return;
        Job job = job(world).orElse(null);
        if (job == null || !this.working.add(world.getUID())) return;
        this.builder
                .build(world, job.building(), () -> this.marker.write(world, job.entry()))
                .thenRun(() -> this.working.remove(world.getUID()));
    }
}
