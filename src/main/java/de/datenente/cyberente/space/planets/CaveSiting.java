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

import de.datenente.cyberente.space.moon.station.Area;
import de.datenente.cyberente.space.moon.station.BlockPos;
import de.datenente.cyberente.space.moon.station.StationChunks;
import de.datenente.cyberente.space.moon.station.StationChunks.Placement;
import de.datenente.cyberente.space.moon.station.StationSite;
import de.datenente.cyberente.space.moon.station.StationSite.ChunkPos;
import de.datenente.cyberente.space.moon.station.StationSurvey;
import de.datenente.cyberente.space.moon.station.Terrain;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.data.BlockData;
import org.jspecify.annotations.Nullable;

/**
 * A closed station below a ceiling, where there is as much room as possible. Nothing around it is levelled; it stands on pillars
 * that go down through air and lava.
 */
final class CaveSiting implements Siting {

    /** Above the sea of lava and below the ceiling. */
    private static final int LOWEST = 36;

    private static final int HIGHEST = 96;
    private static final int STEP = 3;

    /** More than half of the room is free: good enough to look no further. */
    private static final double ROOMY = 0.5;

    /** A block of a fortress or a bastion counts like so many of rock. */
    private static final int BUILT = 40;

    private static final int[][] CANDIDATES = {{0, 0}, {80, 0}, {0, 80}, {-80, 0}, {0, -80}};

    /** Every this many blocks two rows of a pillar. */
    private static final int PILLAR_SPACING = 7;

    private static final int PILLAR_WIDTH = 2;

    private final StationChunks chunks;

    /** Only to know the chunks and what is solid. */
    private final Terrain terrain;

    private final int half;
    private final int top;
    private final Material pillar;

    /**
     * @param half of the width of the station
     * @param top its height above the floor
     */
    CaveSiting(StationChunks chunks, int half, int top, Material pillar) {
        this.chunks = chunks;
        this.half = half;
        this.top = top;
        this.pillar = pillar;
        Area area = Area.rectangle(new BlockPos(-half, 0, -half), new BlockPos(half, 0, half));
        this.terrain = new Terrain(area, 0, PlanetGround::isWild, pillar, PlanetGround::isOpen);
    }

    /** @param full how much of it is rock: 0 is nothing */
    private record Choice(Place place, double full) {}

    @Override
    public CompletableFuture<Optional<Place>> find(World world) {
        return look(world, 0, null).thenApply(Optional::of);
    }

    private CompletableFuture<Place> look(World world, int index, @Nullable Choice best) {
        if (index >= CANDIDATES.length) return CompletableFuture.completedFuture(best.place());
        StationSite site = new StationSite(CANDIDATES[index][0], CANDIDATES[index][1], index == 0);
        return this.chunks.survey(world, site, this.terrain).thenCompose(survey -> {
            Choice choice = roomiest(site, survey);
            Choice better = best == null || choice.full() < best.full() ? choice : best;
            return better.full() <= ROOMY
                    ? CompletableFuture.completedFuture(better.place())
                    : look(world, index + 1, better);
        });
    }

    private Choice roomiest(StationSite site, StationSurvey survey) {
        Choice best = null;
        for (int floor = LOWEST; floor <= HIGHEST; floor += STEP) {
            double full = full(survey, floor);
            if (best == null || full < best.full()) best = new Choice(new Place(site, floor), full);
        }
        return best;
    }

    private double full(StationSurvey survey, int floor) {
        int blocks = 0;
        double full = 0;
        for (int x = -this.half; x <= this.half; x += 2) {
            for (int z = -this.half; z <= this.half; z += 2) {
                for (int y = 0; y <= this.top; y += 2) {
                    Material type = survey.type(x, floor + y, z);
                    blocks++;
                    if (Terrain.isAir(type)) continue;
                    full += PlanetGround.isWild(type) ? 1 : BUILT;
                }
            }
        }
        return full / blocks;
    }

    @Override
    public CompletableFuture<Map<ChunkPos, List<Placement>>> plan(
            World world, Place place, Map<BlockPos, BlockData> station) {
        return this.chunks
                .survey(world, place.site(), this.terrain)
                .thenApply(survey -> survey.placements(
                        place.floor(), pillars(survey, place.floor(), world.getMinHeight()), station));
    }

    /** From below the floor to the first solid ground. */
    Map<BlockPos, Material> pillars(StationSurvey survey, int floor, int minHeight) {
        Map<BlockPos, Material> pillars = new HashMap<>();
        for (int x = -this.half; x <= this.half; x++) {
            for (int z = -this.half; z <= this.half; z++) {
                if (!isPillar(x) || !isPillar(z)) continue;
                for (int y = floor - 1; y > minHeight && PlanetGround.isOpen(survey.type(x, y, z)); y--) {
                    pillars.put(survey.world(x, y, z), this.pillar);
                }
            }
        }
        return pillars;
    }

    private boolean isPillar(int along) {
        return Math.floorMod(along + this.half, PILLAR_SPACING) < PILLAR_WIDTH;
    }
}
