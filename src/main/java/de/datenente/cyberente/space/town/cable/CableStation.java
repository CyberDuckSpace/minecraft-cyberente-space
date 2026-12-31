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
package de.datenente.cyberente.space.town.cable;

import de.datenente.cyberente.space.moon.station.BlockPos;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/** The two ends of the cable car, relative to the middle of the town and its ground. */
public enum CableStation {
    WEST(-20, 1),
    EAST(19, -1);

    /** Blocks of this row are in the middle of the platform. */
    public static final int MIDDLE = 4;

    /** Its floor, people stand one block higher. */
    public static final int PLATFORM = 8;

    /** The signs hang at this height. */
    public static final int SIGN = 3;

    /** From the middle of the platform to that of the gondola: behind the fence, but in reach. */
    private static final double TO_DOCK = 3.5;

    private final int tower;
    private final int toPond;

    /**
     * @param tower the west column of its two pairs of legs
     * @param toPond the direction of the pond along x
     */
    CableStation(int tower, int toPond) {
        this.tower = tower;
        this.toPond = toPond;
    }

    public int tower() {
        return this.tower;
    }

    public CableStation other() {
        return this == WEST ? EAST : WEST;
    }

    /** Where the middle of the gondola hangs while it waits here, along x. */
    double dock() {
        return this.tower + 1 + this.toPond * TO_DOCK;
    }

    /** On the platform, calls the gondola. */
    public BlockPos bell() {
        return new BlockPos(this.tower + 1, PLATFORM + 1, MIDDLE);
    }

    /** On both sides at the bottom, they call the gondola as well. */
    public List<BlockPos> signs() {
        return List.of(new BlockPos(this.tower, SIGN, MIDDLE - 2), new BlockPos(this.tower, SIGN, MIDDLE + 2));
    }

    /** Where people stand after they got out, one place for each seat. */
    List<BlockPos> exits() {
        return List.of(
                new BlockPos(this.tower, PLATFORM + 1, MIDDLE - 1),
                new BlockPos(this.tower, PLATFORM + 1, MIDDLE + 1),
                new BlockPos(this.tower + 1, PLATFORM + 1, MIDDLE - 1),
                new BlockPos(this.tower + 1, PLATFORM + 1, MIDDLE + 1));
    }

    /** The station one calls the gondola to with this block. */
    static Optional<CableStation> withCallAt(BlockPos pos) {
        return Arrays.stream(values())
                .filter(station -> station.bell().equals(pos) || station.signs().contains(pos))
                .findFirst();
    }

    /** The one that is closer to a place on the line. */
    static CableStation nearest(double x) {
        return Math.abs(x - WEST.dock()) <= Math.abs(x - EAST.dock()) ? WEST : EAST;
    }
}
