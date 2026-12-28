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

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Looks from one block where its air can go. A room is tight if every way ends at a wall, and it needs a door: caves
 * and closed holes are no rooms. Doors keep the air in, open or not.
 */
final class AirScan {

    /** The station with all its rooms has about 9000 blocks of air. */
    static final int MAX_BLOCKS = 20_000;

    /** What a block is for the air. */
    enum Kind {
        OPEN,
        WALL,
        DOOR,
        /** Not loaded, or in another region (Folia). */
        UNKNOWN
    }

    enum Result {
        /** A room with a door and without a hole. */
        TIGHT,
        /** Outside, or a room with a hole. */
        OPEN,
        /** Too big for a room, a cave for example. */
        TOO_BIG,
        UNKNOWN
    }

    /** The blocks of a world. */
    interface Blocks {

        Kind kind(BlockPos pos);

        /** Whether there is only the sky above. */
        boolean isUnderSky(BlockPos pos);
    }

    /**
     * What was found.
     *
     * @param inside the blocks of air, complete only for a tight room
     * @param walls the blocks around them, each with the block of air beside it
     */
    record Found(Result result, Set<BlockPos> inside, Map<BlockPos, BlockPos> walls) {}

    private AirScan() {}

    static Found from(BlockPos start, Blocks blocks) {
        return from(start, blocks, MAX_BLOCKS);
    }

    /** @param maxBlocks from this size on it is too big */
    static Found from(BlockPos start, Blocks blocks, int maxBlocks) {
        Set<BlockPos> inside = new HashSet<>(Set.of(start));
        Map<BlockPos, BlockPos> walls = new HashMap<>();
        Deque<BlockPos> open = new ArrayDeque<>(inside);
        boolean door = false;
        while (!open.isEmpty()) {
            BlockPos pos = open.remove();
            if (blocks.isUnderSky(pos)) return new Found(Result.OPEN, inside, walls);
            for (BlockPos next : neighbours(pos)) {
                if (inside.contains(next) || walls.containsKey(next)) continue;
                Kind kind = blocks.kind(next);
                if (kind == Kind.UNKNOWN) return new Found(Result.UNKNOWN, inside, walls);
                if (kind == Kind.OPEN) {
                    if (inside.size() >= maxBlocks) return new Found(Result.TOO_BIG, inside, walls);
                    inside.add(next);
                    open.add(next);
                    continue;
                }
                door |= kind == Kind.DOOR;
                walls.put(next, pos);
            }
        }
        return new Found(door ? Result.TIGHT : Result.OPEN, inside, walls);
    }

    static List<BlockPos> neighbours(BlockPos pos) {
        return List.of(
                new BlockPos(pos.x() + 1, pos.y(), pos.z()),
                new BlockPos(pos.x() - 1, pos.y(), pos.z()),
                new BlockPos(pos.x(), pos.y() + 1, pos.z()),
                new BlockPos(pos.x(), pos.y() - 1, pos.z()),
                new BlockPos(pos.x(), pos.y(), pos.z() + 1),
                new BlockPos(pos.x(), pos.y(), pos.z() - 1));
    }
}
