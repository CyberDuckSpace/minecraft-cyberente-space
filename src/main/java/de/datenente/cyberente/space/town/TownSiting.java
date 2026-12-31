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
import de.datenente.cyberente.space.moon.station.BlockPos;
import de.datenente.cyberente.space.moon.station.StationChunks;
import de.datenente.cyberente.space.moon.station.StationChunks.Placement;
import de.datenente.cyberente.space.moon.station.StationSite;
import de.datenente.cyberente.space.moon.station.StationSite.ChunkPos;
import de.datenente.cyberente.space.planets.OpenSiting;
import de.datenente.cyberente.space.planets.Siting;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiPredicate;
import java.util.function.Function;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.data.BlockData;

/**
 * Finds the place of the town near the station: dry and flat land where nobody has lived and nothing is built. Rather no town than
 * one on top of what players have made.
 */
final class TownSiting implements Siting {

    /** So many are looked at more closely, their chunks are made for that. */
    private static final int LOOKED_AT = 10;

    private final TaskScheduler scheduler;
    private final StationChunks chunks;
    private final LonelyPlaces lonely;
    private final OpenSiting ground;
    private final Function<World, Optional<StationSite>> station;
    private final BiPredicate<Location, Integer> isTaken;
    private final Function<World, TownSearch.Biomes> biomes;

    /** Worlds whose place is new: nothing of the town stands there yet. */
    private final Set<UUID> untouched = ConcurrentHashMap.newKeySet();

    /**
     * @param station where the station of a world stands
     * @param isTaken whether something of the plugin is this close
     * @param biomes of a world, also where it has no chunks yet
     */
    TownSiting(
            TaskScheduler scheduler,
            Function<World, Optional<StationSite>> station,
            BiPredicate<Location, Integer> isTaken,
            Function<World, TownSearch.Biomes> biomes) {
        this.scheduler = scheduler;
        this.chunks = new StationChunks(scheduler);
        this.lonely = new LonelyPlaces(scheduler);
        this.ground = new OpenSiting(this.chunks, TownGround.TERRAIN, this::candidates);
        this.station = station;
        this.isTaken = isTaken;
        this.biomes = biomes;
    }

    @Override
    public CompletableFuture<Optional<Place>> find(World world) {
        return this.ground.find(world).thenApply(place -> {
            if (place.isPresent()) this.untouched.add(world.getUID());
            return place;
        });
    }

    /** On the global region. */
    private CompletableFuture<List<StationSite>> candidates(World world) {
        List<StationSite> free = this.station.apply(world).stream()
                .flatMap(site -> TownSearch.around(site).stream())
                .filter(site -> isFree(world, site))
                .toList();
        TownSearch.Biomes biomes = this.biomes.apply(world);
        return CompletableFuture.supplyAsync(() -> TownSearch.fitting(free, biomes), this.scheduler::runAsync)
                .thenCompose(sites -> this.lonely.first(world, sites, LOOKED_AT));
    }

    private boolean isFree(World world, StationSite site) {
        int reach = TownSearch.REACH;
        boolean isInWorld = world.getWorldBorder().isInside(new Location(world, site.x() - reach, 0, site.z() - reach))
                && world.getWorldBorder().isInside(new Location(world, site.x() + reach, 0, site.z() + reach));
        return isInWorld && !this.isTaken.test(new Location(world, site.x(), 0, site.z()), reach);
    }

    @Override
    public CompletableFuture<Map<ChunkPos, List<Placement>>> plan(
            World world, Place place, Map<BlockPos, BlockData> town) {
        boolean isNew = this.untouched.remove(world.getUID());
        return this.chunks.survey(world, place.site(), TownGround.TERRAIN).thenApply(survey -> {
            // Somebody may have come since the search
            if (isNew && survey.commonFloor().isEmpty()) {
                throw new IllegalStateException("somebody has just built at " + place.site());
            }
            return survey.placements(place.floor(), town);
        });
    }
}
