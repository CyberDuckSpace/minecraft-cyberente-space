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
package de.datenente.cyberente.space.lucky;

import de.datenente.cyberente.space.moon.station.BlockPos;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Random;

/**
 * Where the islands of a world are: on a grid, each a bit beside its point, so there is always a next one in reach of a
 * bridge. Around 0/0 is the {@link StartIsland} instead.
 */
record IslandPlan(long seed) {

    /** Blocks between two points of the grid. */
    static final int CELL = 20;

    private static final int JITTER = 3;
    private static final int MIN_RADIUS = 3;
    static final int MAX_RADIUS = 5;
    private static final int HEIGHT_RANGE = 6;

    /** One of so many points is empty, but never beside the start. */
    private static final int GAP_CHANCE = 7;

    private static final int CHUNK = 16;

    /** From the start to the island of a round, in points of the grid. */
    private static final int TARGET_CELLS = 5;

    /** The island at a point of the grid. */
    Optional<Island> at(int cellX, int cellZ) {
        if (cellX == 0 && cellZ == 0) return Optional.empty();
        Random random = new Random(this.seed ^ cellX * 341873128712L ^ cellZ * 132897987541L);
        boolean besideStart = Math.abs(cellX) <= 1 && Math.abs(cellZ) <= 1;
        if (random.nextInt(GAP_CHANCE) == 0 && !besideStart) return Optional.empty();
        BlockPos top = new BlockPos(
                cellX * CELL + around(random, JITTER),
                StartIsland.SURFACE_Y + around(random, HEIGHT_RANGE),
                cellZ * CELL + around(random, JITTER));
        int radius = MIN_RADIUS + random.nextInt(MAX_RADIUS - MIN_RADIUS + 1);
        IslandTheme[] themes = IslandTheme.values();
        return Optional.of(new Island(top, radius, themes[random.nextInt(themes.length)], random.nextLong()));
    }

    private static int around(Random random, int range) {
        return random.nextInt(2 * range + 1) - range;
    }

    /** One that is {@link #TARGET_CELLS} points away from the start, so every round is as long as the others. */
    Island target(Random random) {
        List<Island> ring = new ArrayList<>();
        for (int x = -TARGET_CELLS; x <= TARGET_CELLS; x++) {
            for (int z = -TARGET_CELLS; z <= TARGET_CELLS; z++) {
                if (Math.round(Math.hypot(x, z)) == TARGET_CELLS) at(x, z).ifPresent(ring::add);
            }
        }
        return ring.get(random.nextInt(ring.size()));
    }

    /** The islands that can have blocks in a chunk. */
    List<Island> in(int chunkX, int chunkZ) {
        List<Island> islands = new ArrayList<>();
        int reach = JITTER + MAX_RADIUS;
        for (int x = first(chunkX, reach); x <= last(chunkX, reach); x++) {
            for (int z = first(chunkZ, reach); z <= last(chunkZ, reach); z++) at(x, z).ifPresent(islands::add);
        }
        return islands;
    }

    private static int first(int chunk, int reach) {
        return Math.floorDiv(chunk * CHUNK - reach, CELL);
    }

    private static int last(int chunk, int reach) {
        return Math.floorDiv(chunk * CHUNK + CHUNK - 1 + reach, CELL);
    }
}
