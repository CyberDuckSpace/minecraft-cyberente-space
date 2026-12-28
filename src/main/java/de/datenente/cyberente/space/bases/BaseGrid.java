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
package de.datenente.cyberente.space.bases;

import de.datenente.cyberente.space.moon.station.Turn;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.SplittableRandom;

/**
 * Where small bases belong in a world. It follows from the seed alone, so nobody has to save the places that nobody has
 * seen yet. The world is divided into cells with at most one base each; of four cells one has a side base.
 */
public final class BaseGrid {

    /** Blocks to each side of a cell. */
    static final int CELL = 384;

    /** From the border of the cell to a base. */
    static final int MARGIN = 64;

    /** So far a base may move to better ground; two of them are always at least 80 blocks from each other. */
    static final int SHIFT = 24;

    /** So close to the spawn there are none: there is the main station, up to 256 blocks away to each side. */
    static final int SPAWN_DISTANCE = 512;

    /** The same for a main station, seen from its middle: with wings and landing pad it needs up to 150 blocks. */
    static final int STATION_DISTANCE = 300;

    /** Cells to each side of a group with one side base. */
    private static final int GROUP = 2;

    private static final double BROKEN_CHANCE = 0.75;

    /** Keep the numbers of two random decisions apart. */
    private static final long GROUP_SALT = 0x5b_a5_e5L;

    private static final long CELL_SALT = 0xce_11L;

    private final long seed;
    private final int spawnX;
    private final int spawnZ;

    public BaseGrid(long seed, int spawnX, int spawnZ) {
        this.seed = seed;
        this.spawnX = spawnX;
        this.spawnZ = spawnZ;
    }

    /**
     * A place for a base.
     *
     * @param x of its middle
     * @param look decides about the damage of a broken base
     */
    public record Spot(BaseKind kind, BaseLayout layout, Turn turn, int x, int z, long look) {

        /** The place itself first, then those around it. */
        List<Spot> alternatives() {
            List<Spot> all = new ArrayList<>();
            all.add(this);
            for (int dx = -SHIFT; dx <= SHIFT; dx += SHIFT) {
                for (int dz = -SHIFT; dz <= SHIFT; dz += SHIFT) {
                    if (dx != 0 || dz != 0) {
                        all.add(new Spot(this.kind, this.layout, this.turn, this.x + dx, this.z + dz, this.look));
                    }
                }
            }
            return all;
        }

        double distance(int toX, int toZ) {
            return Math.hypot(this.x - toX, this.z - toZ);
        }
    }

    /** The base whose middle lies in this chunk. */
    Optional<Spot> inChunk(int chunkX, int chunkZ) {
        return inCell(Math.floorDiv(chunkX << 4, CELL), Math.floorDiv(chunkZ << 4, CELL))
                .filter(spot -> spot.x() >> 4 == chunkX && spot.z() >> 4 == chunkZ);
    }

    public Optional<Spot> inCell(int cellX, int cellZ) {
        SplittableRandom random = random(CELL_SALT, cellX, cellZ);
        int x = cellX * CELL + random.nextInt(MARGIN, CELL - MARGIN);
        int z = cellZ * CELL + random.nextInt(MARGIN, CELL - MARGIN);
        BaseLayout layout = BaseLayout.values()[random.nextInt(BaseLayout.values().length)];
        Turn turn = Turn.ALL.get(random.nextInt(Turn.ALL.size()));
        boolean hasBroken = random.nextDouble() < BROKEN_CHANCE;
        BaseKind kind = isSide(cellX, cellZ) ? BaseKind.SIDE : BaseKind.BROKEN;
        if (kind == BaseKind.BROKEN && !hasBroken) return Optional.empty();
        Spot spot = new Spot(kind, layout, turn, x, z, random.nextLong());
        return Optional.of(spot).filter(found -> found.distance(this.spawnX, this.spawnZ) >= SPAWN_DISTANCE);
    }

    private boolean isSide(int cellX, int cellZ) {
        int groupX = Math.floorDiv(cellX, GROUP);
        int groupZ = Math.floorDiv(cellZ, GROUP);
        int chosen = random(GROUP_SALT, groupX, groupZ).nextInt(GROUP * GROUP);
        return chosen == Math.floorMod(cellX, GROUP) + GROUP * Math.floorMod(cellZ, GROUP);
    }

    private SplittableRandom random(long salt, int x, int z) {
        long place = ((long) x << 32) ^ (z & 0xffffffffL);
        // Twice: the numbers of neighbours have nothing to do with each other then
        return new SplittableRandom(
                new SplittableRandom(this.seed ^ salt).nextLong() ^ new SplittableRandom(place).nextLong());
    }

    /** The side bases closest to the spawn, the nearest first. */
    List<Spot> sideBasesAround(int cells) {
        List<Spot> spots = new ArrayList<>();
        int middleX = Math.floorDiv(this.spawnX, CELL);
        int middleZ = Math.floorDiv(this.spawnZ, CELL);
        for (int x = -cells; x <= cells; x++) {
            for (int z = -cells; z <= cells; z++) {
                inCell(middleX + x, middleZ + z)
                        .filter(spot -> spot.kind() == BaseKind.SIDE)
                        .ifPresent(spots::add);
            }
        }
        spots.sort(Comparator.comparingDouble(spot -> spot.distance(this.spawnX, this.spawnZ)));
        return List.copyOf(spots);
    }
}
