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

import de.datenente.cyberente.space.moon.station.BlockPos;
import de.datenente.cyberente.space.moon.station.StationChunks;
import de.datenente.cyberente.space.moon.station.StationChunks.Placement;
import de.datenente.cyberente.space.moon.station.StationSite;
import de.datenente.cyberente.space.moon.station.StationSite.ChunkPos;
import de.datenente.cyberente.space.moon.station.StationSurvey;
import de.datenente.cyberente.space.moon.station.Terrain;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;
import org.bukkit.World;
import org.bukkit.block.data.BlockData;
import org.jspecify.annotations.Nullable;

/** A station under the open sky, on ground that is levelled for it. */
public final class OpenSiting implements Siting {

    /** Higher differences in the ground look like a cut in a mountain. */
    public static final int MAX_SLOPE = 10;

    private final StationChunks chunks;
    private final Terrain terrain;
    private final Function<World, CompletableFuture<List<StationSite>>> candidates;

    /** @param candidates the best first */
    public OpenSiting(
            StationChunks chunks, Terrain terrain, Function<World, CompletableFuture<List<StationSite>>> candidates) {
        this.chunks = chunks;
        this.terrain = terrain;
        this.candidates = candidates;
    }

    /** One that would do. */
    private record Choice(Place place, int slope) {

        static Choice better(@Nullable Choice one, @Nullable Choice other) {
            if (one == null || other == null) return one == null ? other : one;
            return other.slope < one.slope ? other : one;
        }
    }

    @Override
    public CompletableFuture<Optional<Place>> find(World world) {
        return this.candidates.apply(world).thenCompose(sites -> look(world, sites, 0, null));
    }

    /** The first one that is flat; without any the flattest of all. */
    private CompletableFuture<Optional<Place>> look(
            World world, List<StationSite> sites, int index, @Nullable Choice best) {
        if (index >= sites.size()) {
            return CompletableFuture.completedFuture(Optional.ofNullable(best).map(Choice::place));
        }
        StationSite site = sites.get(index);
        return this.chunks.survey(world, site, this.terrain).thenCompose(survey -> {
            Choice choice = choice(site, survey);
            if (choice != null && choice.slope() <= MAX_SLOPE) {
                return CompletableFuture.completedFuture(Optional.of(choice.place()));
            }
            return look(world, sites, index + 1, Choice.better(best, choice));
        });
    }

    private static @Nullable Choice choice(StationSite site, StationSurvey survey) {
        OptionalInt floor = survey.commonFloor();
        return floor.isEmpty() ? null : new Choice(new Place(site, floor.getAsInt()), survey.slope());
    }

    @Override
    public CompletableFuture<Map<ChunkPos, List<Placement>>> plan(
            World world, Place place, Map<BlockPos, BlockData> station) {
        return this.chunks
                .survey(world, place.site(), this.terrain)
                .thenApply(survey -> survey.placements(place.floor(), station));
    }
}
